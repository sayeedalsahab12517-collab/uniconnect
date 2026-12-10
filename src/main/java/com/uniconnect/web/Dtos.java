package com.uniconnect.web;

import com.uniconnect.model.Announcement;
import com.uniconnect.model.Appointment;
import com.uniconnect.model.Course;
import com.uniconnect.model.Department;
import com.uniconnect.model.Message;
import com.uniconnect.model.MessageThread;
import com.uniconnect.model.Notification;
import com.uniconnect.model.Schedule;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeSlot;
import com.uniconnect.model.User;
import com.uniconnect.service.AnnouncementService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongFunction;

/**
 * Turns domain objects into the JSON shapes documented in docs/API.md. Keeping the conversion in
 * one place means the domain classes know nothing about JSON.
 */
public final class Dtos {
    private Dtos() {
    }

    /**
     * Converts a user. Fields that do not apply to the role are null.
     *
     * @param user the user
     * @return the JSON map
     */
    public static Map<String, Object> user(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("name", user.getName());
        map.put("email", user.getEmail());
        map.put("role", user.getRole().name());
        map.put("roleLabel", user.getRoleLabel());
        map.put("active", user.isActive());
        map.put("studentId", null);
        map.put("department", null);
        map.put("semester", null);
        map.put("employeeId", null);
        map.put("designation", null);
        map.put("office", null);
        map.put("bio", null);
        map.put("headOfDepartment", user.isHeadOfDepartment());
        if (user instanceof Student student) {
            map.put("studentId", student.getStudentId());
            map.put("department", student.getDepartmentCode());
            map.put("semester", student.getSemester());
        } else if (user instanceof Teacher teacher) {
            map.put("employeeId", teacher.getEmployeeId());
            map.put("department", teacher.getDepartmentCode());
            map.put("designation", teacher.getDesignation());
            map.put("office", teacher.getOffice());
            map.put("bio", teacher.getBio());
        }
        return map;
    }

    /**
     * Converts a teacher for the directory list.
     *
     * @param teacher   the teacher
     * @param openSlots the number of open consultation slots
     * @return the JSON map
     */
    public static Map<String, Object> teacherSummary(Teacher teacher, long openSlots) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", teacher.getId());
        map.put("name", teacher.getName());
        map.put("designation", teacher.getDesignation());
        map.put("department", teacher.getDepartmentCode());
        map.put("office", teacher.getOffice());
        map.put("headOfDepartment", teacher.isHeadOfDepartment());
        map.put("openSlots", openSlots);
        return map;
    }

    /**
     * Converts a consultation slot.
     *
     * @param slot the slot (may be null)
     * @return the JSON map, or null
     */
    public static Map<String, Object> slot(TimeSlot slot) {
        if (slot == null) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", slot.getId());
        map.put("teacherId", slot.getTeacherId());
        map.put("date", slot.getDate().toString());
        map.put("start", slot.getStart().toString());
        map.put("end", slot.getEnd().toString());
        map.put("status", slot.getStatus().name());
        return map;
    }

    /**
     * Converts a class schedule entry.
     *
     * @param entry the entry
     * @return the JSON map
     */
    public static Map<String, Object> schedule(Schedule entry) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entry.getId());
        map.put("dayOfWeek", entry.getDayOfWeek().name());
        map.put("start", entry.getTimeRange().getStart().toString());
        map.put("end", entry.getTimeRange().getEnd().toString());
        map.put("courseCode", entry.getCourseCode());
        map.put("room", entry.getRoom());
        return map;
    }

    /**
     * Converts an appointment.
     *
     * @param appointment the appointment
     * @return the JSON map
     */
    public static Map<String, Object> appointment(Appointment appointment) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", appointment.getId());
        map.put("studentId", appointment.getStudent().getId());
        map.put("studentName", appointment.getStudent().getName());
        map.put("teacherId", appointment.getTeacher().getId());
        map.put("teacherName", appointment.getTeacher().getName());
        map.put("slot", slot(appointment.getSlot()));
        map.put("proposedSlot", slot(appointment.getProposedSlot()));
        map.put("purpose", appointment.getPurpose());
        map.put("status", appointment.getStatus().name());
        map.put("statusLabel", appointment.getStatus().getLabel());
        map.put("teacherNote", appointment.getTeacherNote());
        map.put("createdAt", appointment.getCreatedAt().toString());
        map.put("updatedAt", appointment.getUpdatedAt().toString());
        return map;
    }

    /**
     * Converts a department with its courses.
     *
     * @param department the department
     * @return the JSON map
     */
    public static Map<String, Object> department(Department department) {
        List<Map<String, Object>> courses = new ArrayList<>();
        for (Course course : department.getCourses()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", course.getId());
            item.put("code", course.getCode());
            item.put("title", course.getTitle());
            item.put("creditHours", course.getCreditHours());
            courses.add(item);
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", department.getId());
        map.put("code", department.getCode());
        map.put("name", department.getName());
        map.put("teacherCount", department.teacherCount());
        map.put("courses", courses);
        return map;
    }

    /**
     * Converts a message thread.
     *
     * @param thread   the thread
     * @param viewerId the id of the user looking at it (decides the unread flag)
     * @param names    looks up a user's display name by id
     * @param lastOnly true to include only the latest message (list view)
     * @return the JSON map
     */
    public static Map<String, Object> thread(MessageThread thread, long viewerId, LongFunction<String> names,
                                             boolean lastOnly) {
        List<Map<String, Object>> messages = new ArrayList<>();
        List<Message> source = thread.getMessages();
        List<Message> shown = lastOnly && !source.isEmpty() ? List.of(source.get(source.size() - 1)) : source;
        for (Message message : shown) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", message.getId());
            item.put("senderId", message.getSenderId());
            item.put("senderName", names.apply(message.getSenderId()));
            item.put("body", message.getBody());
            item.put("sentAt", message.getSentAt().toString());
            messages.add(item);
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", thread.getId());
        map.put("studentId", thread.getStudentId());
        map.put("studentName", names.apply(thread.getStudentId()));
        map.put("teacherId", thread.getTeacherId());
        map.put("teacherName", names.apply(thread.getTeacherId()));
        map.put("subject", thread.getSubject());
        map.put("unread", thread.isUnreadFor(viewerId));
        map.put("updatedAt", thread.latest().map(m -> m.getSentAt().toString()).orElse(null));
        map.put("messages", messages);
        return map;
    }

    /**
     * Converts an announcement together with the viewer's read flag.
     *
     * @param entry the announcement and read flag
     * @return the JSON map
     */
    public static Map<String, Object> announcement(AnnouncementService.Entry entry) {
        Map<String, Object> map = announcement(entry.announcement());
        map.put("read", entry.read());
        return map;
    }

    /**
     * Converts an announcement.
     *
     * @param announcement the announcement
     * @return the JSON map
     */
    public static Map<String, Object> announcement(Announcement announcement) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", announcement.getId());
        map.put("title", announcement.getTitle());
        map.put("body", announcement.getBody());
        map.put("authorId", announcement.getAuthorId());
        map.put("authorName", announcement.getAuthorName());
        map.put("audience", announcement.getAudience().name());
        map.put("departmentCode", announcement.getDepartmentCode());
        map.put("pinned", announcement.isPinned());
        map.put("createdAt", announcement.getCreatedAt().toString());
        map.put("updatedAt", announcement.getUpdatedAt().toString());
        return map;
    }

    /**
     * Converts a notification (the subclass decides how {@code render()} looks).
     *
     * @param notification the notification
     * @return the JSON map
     */
    public static Map<String, Object> notification(Notification notification) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", notification.getId());
        map.put("kind", notification.getKind().name());
        map.put("title", notification.getTitle());
        map.put("body", notification.getBody());
        map.put("read", notification.isRead());
        map.put("createdAt", notification.getCreatedAt().toString());
        map.put("rendered", notification.render());
        return map;
    }
}
