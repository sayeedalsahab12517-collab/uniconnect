package com.uniconnect.model;

import com.uniconnect.exception.ValidationException;
import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.util.Constants;
import com.uniconnect.util.Validator;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

/**
 * A notice posted by a teacher or an administrator. Natural order is: pinned first, then newest first.
 */
public class Announcement implements Identifiable, Comparable<Announcement> {

    private long id;
    private String title;
    private String body;
    private final long authorId;
    private final String authorName;
    private Audience audience;
    private String departmentCode;
    private boolean pinned;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Creates an announcement.
     *
     * @param id             id, 0 when not saved yet
     * @param title          the title
     * @param body           the text
     * @param authorId       id of the author
     * @param authorName     name of the author
     * @param audience       who should see it
     * @param departmentCode department code, required for the DEPARTMENT audience, otherwise null
     * @param pinned         whether it is pinned to the top
     * @param createdAt      creation time
     * @param updatedAt      time of the last change
     */
    public Announcement(long id, String title, String body, long authorId, String authorName,
                        Audience audience, String departmentCode, boolean pinned,
                        LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.authorId = authorId;
        this.authorName = Validator.requireText("author", authorName, Constants.MAX_NAME_LENGTH);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
        this.pinned = pinned;
        setContent(title, body, audience, departmentCode);
    }

    /**
     * Replaces title, text and audience together, so the audience rules are always checked.
     *
     * @param title          the title
     * @param body           the text
     * @param audience       who should see it
     * @param departmentCode department code, required for the DEPARTMENT audience
     */
    public final void setContent(String title, String body, Audience audience, String departmentCode) {
        Objects.requireNonNull(audience, "audience");
        if (audience == Audience.DEPARTMENT && (departmentCode == null || departmentCode.isBlank())) {
            throw ValidationException.forField("departmentId", "Choose a department for this announcement.");
        }
        this.title = Validator.requireText("title", title, Constants.MAX_NAME_LENGTH);
        this.body = Validator.requireText("body", body, Constants.MAX_LONG_TEXT_LENGTH);
        this.audience = audience;
        this.departmentCode = audience == Audience.DEPARTMENT ? departmentCode.trim() : null;
    }

    @Override
    public long getId() {
        return id;
    }

    /**
     * Sets the id after saving.
     *
     * @param id the new id
     */
    public void setId(long id) {
        this.id = id;
    }

    /**
     * Returns the title.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Returns the text.
     *
     * @return the body
     */
    public String getBody() {
        return body;
    }

    /**
     * Returns the author id.
     *
     * @return the author
     */
    public long getAuthorId() {
        return authorId;
    }

    /**
     * Returns the author name.
     *
     * @return the name
     */
    public String getAuthorName() {
        return authorName;
    }

    /**
     * Returns the audience.
     *
     * @return the audience
     */
    public Audience getAudience() {
        return audience;
    }

    /**
     * Returns the department code.
     *
     * @return the code, null unless the audience is DEPARTMENT
     */
    public String getDepartmentCode() {
        return departmentCode;
    }

    /**
     * Tells whether the announcement is pinned.
     *
     * @return {@code true} when pinned
     */
    public boolean isPinned() {
        return pinned;
    }

    /**
     * Pins or unpins the announcement.
     *
     * @param pinned the new value
     */
    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    /**
     * Returns the creation time.
     *
     * @return the time
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns the time of the last change.
     *
     * @return the time
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Stamps the time of the last change.
     *
     * @param now the current time
     */
    public void touch(LocalDateTime now) {
        this.updatedAt = Objects.requireNonNull(now, "now");
    }

    /**
     * Tells whether a viewer is part of the audience.
     *
     * @param role              the viewer's role
     * @param viewerDepartments the viewer's department codes
     * @return {@code true} when visible
     */
    public boolean isVisibleTo(Role role, String... viewerDepartments) {
        return audience.appliesTo(role, departmentCode, viewerDepartments);
    }

    /**
     * Tells whether the title or text contains a search text (case-insensitive).
     *
     * @param query the search text, blank matches everything
     * @return {@code true} on a match
     */
    public boolean matches(String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        return title.toLowerCase(Locale.ROOT).contains(needle) || body.toLowerCase(Locale.ROOT).contains(needle);
    }

    @Override
    public int compareTo(Announcement other) {
        if (pinned != other.pinned) {
            return pinned ? -1 : 1;
        }
        int byDate = other.createdAt.compareTo(createdAt);
        return byDate != 0 ? byDate : Long.compare(other.id, id);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Announcement other && id == other.id && authorId == other.authorId
                && createdAt.equals(other.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, authorId, createdAt);
    }

    @Override
    public String toString() {
        return (pinned ? "[PINNED] " : "") + title + " (" + audience.getLabel() + ")";
    }
}
