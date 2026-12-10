package com.uniconnect.service;

import java.time.Clock;

/**
 * Start-up settings of the application.
 *
 * @param dbPath              path of the SQLite file
 * @param clock               the time source (tests use a fixed clock)
 * @param showDemoCredentials whether the login page may show the demo accounts
 */
// OOP[Nested Classes]: a record is a compact immutable class - fields, constructor and getters are generated
public record AppConfig(String dbPath, Clock clock, boolean showDemoCredentials) {
    /** Default database location, relative to the folder the program is started in. */
    public static final String DEFAULT_DB_PATH = "./data/uniconnect.db";

    /**
     * Reads the settings from environment variables: {@code UNICONNECT_DB} and {@code SHOW_DEMO_CREDENTIALS}.
     *
     * @return the settings with defaults applied
     */
    public static AppConfig fromEnvironment() {
        String path = System.getenv("UNICONNECT_DB");
        String show = System.getenv("SHOW_DEMO_CREDENTIALS");
        return new AppConfig(path == null || path.isBlank() ? DEFAULT_DB_PATH : path, Clock.systemDefaultZone(),
                show == null || Boolean.parseBoolean(show.trim()));
    }

    /**
     * Creates settings for tests: a given database file and clock, demo credentials hidden.
     *
     * @param dbPath the SQLite file
     * @param clock  the clock
     * @return the settings
     */
    public static AppConfig forTests(String dbPath, Clock clock) {
        return new AppConfig(dbPath, clock, false);
    }
}
