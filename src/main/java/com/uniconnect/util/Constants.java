package com.uniconnect.util;

import java.time.Duration;

/**
 * Application-wide constants. This class cannot be extended or instantiated.
 */
// OOP[Final Keyword]: final class, it can never be subclassed
public final class Constants {

    /** Maximum pending-or-approved appointments one student may hold on a single day. */
    // OOP[Static Members]: static final constants shared by the whole application
    public static final int MAX_ACTIVE_APPOINTMENTS_PER_DAY = 3;

    /** Name of the session cookie. */
    public static final String SESSION_COOKIE_NAME = "UC_SESSION";

    /** How long a session stays valid. */
    public static final Duration SESSION_LIFETIME = Duration.ofHours(8);

    /** Failed logins allowed inside one window. */
    public static final int LOGIN_MAX_FAILURES = 5;

    /** Length of the failed-login window. */
    public static final Duration LOGIN_WINDOW = Duration.ofMinutes(10);

    /** Minimum password length. */
    public static final int MIN_PASSWORD_LENGTH = 8;

    /** Maximum length of names and titles. */
    public static final int MAX_NAME_LENGTH = 100;

    /** Maximum length of an e-mail address. */
    public static final int MAX_EMAIL_LENGTH = 120;

    /** Maximum length of short texts such as a purpose or subject. */
    public static final int MAX_SHORT_TEXT_LENGTH = 300;

    /** Maximum length of long texts such as a message body or biography. */
    public static final int MAX_LONG_TEXT_LENGTH = 4000;

    /** Slots further than this many days ahead are not shown. */
    public static final int SLOT_HORIZON_DAYS = 30;

    // OOP[Access Modifiers]: private constructor prevents creating objects of a constants class
    private Constants() {
    }
}
