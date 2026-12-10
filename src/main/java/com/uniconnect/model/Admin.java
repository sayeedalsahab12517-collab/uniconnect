package com.uniconnect.model;

/**
 * An administrator account.
 */
public class Admin extends User {

    /**
     * Creates an administrator.
     *
     * @param id           id, 0 when not saved yet
     * @param name         full name
     * @param email        e-mail address
     * @param passwordHash stored password hash
     */
    public Admin(long id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash, Role.ADMIN);
    }

    // OOP[Polymorphism-Overriding]: Admin gives its own answer to the abstract getRoleLabel() and getDashboardSummary()
    @Override
    public String getRoleLabel() {
        return Role.ADMIN.getLabel();
    }

    @Override
    public String getDashboardSummary() {
        return greeting() + ". You manage users, departments and announcements.";
    }
}
