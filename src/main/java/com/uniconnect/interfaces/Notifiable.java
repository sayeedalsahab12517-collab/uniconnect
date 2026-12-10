package com.uniconnect.interfaces;

/**
 * Something that can be delivered to one user as a notification.
 */
public interface Notifiable {

    /**
     * Returns the id of the user who receives this notification.
     *
     * @return the recipient user id
     */
    long getRecipientId();

    /**
     * Produces the display text of this notification.
     *
     * @return the text
     */
    String render();

    /**
     * Tells whether the notification should be highlighted.
     *
     * @return {@code false} unless overridden
     */
    // OOP[Interfaces]: default method with a ready-made behaviour
    default boolean isUrgent() {
        return false;
    }

    /**
     * Formats one display line in the common "[Tag] title - body" style.
     *
     * @param tag   short category tag
     * @param title the title
     * @param body  the body text
     * @return the formatted line
     */
    // OOP[Interfaces]: static interface method used as a shared helper
    static String formatLine(String tag, String title, String body) {
        return "[" + tag + "] " + title + " - " + body;
    }
}
