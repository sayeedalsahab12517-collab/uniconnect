package com.uniconnect.service;

import com.uniconnect.exception.NotFoundException;
import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.exception.ValidationException;
import com.uniconnect.model.Announcement;
import com.uniconnect.model.Audience;
import com.uniconnect.model.Role;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.User;
import com.uniconnect.repository.AnnouncementRepository;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.UserRepository;
import com.uniconnect.util.DateTimeUtil;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Academic notices: posting, editing, pinning, searching and read tracking.
 */
public class AnnouncementService {
    private final AnnouncementRepository announcements;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final NotificationService notificationService;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param announcements       announcement storage
     * @param users               user storage
     * @param departments         department storage
     * @param notificationService creates the notifications for new announcements
     * @param clock               the time source
     */
    public AnnouncementService(AnnouncementRepository announcements, UserRepository users,
                               DepartmentRepository departments, NotificationService notificationService,
                               Clock clock) {
        this.announcements = announcements;
        this.users = users;
        this.departments = departments;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /**
     * An announcement together with the reader's read state.
     *
     * @param announcement the announcement
     * @param read         {@code true} when the reader already opened it
     */
    // OOP[Nested Classes]: static nested record pairs an announcement with a per-reader flag
    public record Entry(Announcement announcement, boolean read) {
    }

    /**
     * Lists the announcements a user may see: pinned first, then newest.
     *
     * @param actor      the signed-in user
     * @param query      optional search text for title and body
     * @param unreadOnly {@code true} to hide announcements the user has already read
     * @return the visible announcements
     */
    public List<Entry> list(User actor, String query, boolean unreadOnly) {
        Set<Long> readIds = announcements.readIdsOf(actor.getId());
        // OOP[Lambdas and Streams]: filter, sort (Comparable on Announcement) and map in one pipeline
        return announcements.findAll().stream()
                .filter(a -> a.isVisibleTo(actor.getRole(), Guard.departmentsOf(actor)))
                .filter(a -> a.matches(query))
                .map(a -> new Entry(a, readIds.contains(a.getId())))
                .filter(entry -> !unreadOnly || !entry.read())
                .sorted((first, second) -> first.announcement().compareTo(second.announcement()))
                .collect(Collectors.toList());
    }

    /**
     * Counts the announcements a user has not read yet.
     *
     * @param actor the signed-in user
     * @return the unread count
     */
    public long unreadCount(User actor) {
        return list(actor, null, true).size();
    }

    /**
     * Posts an announcement. Administrators may use any audience; teachers only STUDENTS or their own DEPARTMENT.
     *
     * @param actor          the signed-in teacher or administrator
     * @param title          headline
     * @param body           text
     * @param audience       who should see it
     * @param departmentCode department code for the DEPARTMENT audience
     * @param pinned         pin to the top (administrators only)
     * @return the saved announcement
     */
    public Announcement post(User actor, String title, String body, Audience audience, String departmentCode,
                             boolean pinned) {
        requireAuthor(actor);
        String department = resolveDepartment(actor, audience, departmentCode);
        if (pinned && actor.getRole() != Role.ADMIN) {
            throw new UnauthorizedActionException("Only administrators can pin announcements.");
        }
        LocalDateTime now = DateTimeUtil.now(clock);
        Announcement announcement = new Announcement(0L, title, body, actor.getId(), actor.getName(), audience,
                department, pinned, now, now);
        announcements.save(announcement);
        notificationService.notifyAnnouncement(announcement, recipientsOf(announcement));
        return announcement;
    }

    /**
     * Edits an announcement. Administrators may edit any, teachers only their own.
     *
     * @param actor          the signed-in user
     * @param id             the announcement
     * @param title          new headline
     * @param body           new text
     * @param audience       new audience
     * @param departmentCode new department code
     * @return the saved announcement
     */
    public Announcement update(User actor, long id, String title, String body, Audience audience,
                               String departmentCode) {
        Announcement announcement = ownedOrAdmin(actor, id);
        announcement.setContent(title, body, audience, resolveDepartment(actor, audience, departmentCode));
        announcement.touch(DateTimeUtil.now(clock));
        return announcements.save(announcement);
    }

    /**
     * Deletes an announcement. Administrators may delete any, teachers only their own.
     *
     * @param actor the signed-in user
     * @param id    the announcement
     */
    public void delete(User actor, long id) {
        ownedOrAdmin(actor, id);
        announcements.deleteById(id);
    }

    /**
     * Pins or unpins an announcement (administrators only).
     *
     * @param actor  the signed-in administrator
     * @param id     the announcement
     * @param pinned the wanted state
     * @return the saved announcement
     */
    public Announcement pin(User actor, long id, boolean pinned) {
        Guard.admin(actor);
        Announcement announcement = require(id);
        announcement.setPinned(pinned);
        return announcements.save(announcement);
    }

    /**
     * Marks an announcement as read by the user.
     *
     * @param actor the signed-in user
     * @param id    the announcement
     */
    public void markRead(User actor, long id) {
        Announcement announcement = require(id);
        if (announcement.isVisibleTo(actor.getRole(), Guard.departmentsOf(actor))) {
            announcements.markRead(id, actor.getId());
        }
    }

    private List<User> recipientsOf(Announcement announcement) {
        return users.findAll().stream().filter(User::isActive)
                .filter(user -> announcement.isVisibleTo(user.getRole(), Guard.departmentsOf(user)))
                .collect(Collectors.toList());
    }

    private String resolveDepartment(User actor, Audience audience, String departmentCode) {
        if (actor instanceof Teacher teacher) {
            return resolveForTeacher(teacher, audience);
        }
        if (audience == Audience.DEPARTMENT) {
            String code = departmentCode == null ? "" : departmentCode.trim();
            if (departments.findByCode(code).isEmpty()) {
                throw ValidationException.forField("departmentId", "Choose an existing department.");
            }
            return code.toUpperCase();
        }
        return null;
    }

    private static String resolveForTeacher(Teacher teacher, Audience audience) {
        if (audience == Audience.DEPARTMENT) {
            return teacher.getDepartmentCode();
        }
        if (audience == Audience.STUDENTS) {
            return null;
        }
        throw new UnauthorizedActionException("Teachers can post to students or to their own department.");
    }

    private static void requireAuthor(User actor) {
        if (actor.getRole() == Role.STUDENT) {
            throw new UnauthorizedActionException("Students cannot post announcements.");
        }
    }

    private Announcement ownedOrAdmin(User actor, long id) {
        Announcement announcement = require(id);
        boolean owner = announcement.getAuthorId() == actor.getId();
        if (!owner && actor.getRole() != Role.ADMIN) {
            throw new UnauthorizedActionException("You can only change your own announcements.");
        }
        return announcement;
    }

    private Announcement require(long id) {
        return announcements.findById(id).orElseThrow(() -> NotFoundException.of("Announcement", id));
    }

    /**
     * Counts all announcements (used by the administrator overview).
     *
     * @return the total number
     */
    public long countAll() {
        return announcements.count();
    }
}
