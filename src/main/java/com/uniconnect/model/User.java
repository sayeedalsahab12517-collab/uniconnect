package com.uniconnect.model;

import com.uniconnect.exception.ValidationException;
import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.util.PasswordHasher;
import com.uniconnect.util.Validator;
import java.util.Objects;

/**
 * Base class of all accounts. Holds the identity data and operations every role shares.
 */
// OOP[Abstraction]: abstract class mixing abstract methods (dashboard, role label) and concrete shared methods
public abstract class User implements Identifiable {

    // OOP[Encapsulation]: private fields, only reachable through getters and validated setters
    private long id;
    private String name;
    private String email;
    private String passwordHash;
    private final Role role;
    private boolean active;

    /**
     * Creates an active account.
     *
     * @param id           id, 0 when not saved yet
     * @param name         full name
     * @param email        e-mail address
     * @param passwordHash stored password hash
     * @param role         the role
     */
    protected User(long id, String name, String email, String passwordHash, Role role) {
        // OOP[Constructors]: this(...) chaining to the constructor that also takes the active flag
        this(id, name, email, passwordHash, role, true);
    }

    /**
     * Creates an account with an explicit active flag.
     *
     * @param id           id, 0 when not saved yet
     * @param name         full name
     * @param email        e-mail address
     * @param passwordHash stored password hash
     * @param role         the role
     * @param active       whether the account may log in
     */
    protected User(long id, String name, String email, String passwordHash, Role role, boolean active) {
        setId(id);
        setName(name);
        setEmail(email);
        setPasswordHash(passwordHash);
        this.role = Objects.requireNonNull(role, "role");
        this.active = active;
    }

    /**
     * Copy constructor: creates an independent account with the same data.
     *
     * @param other the account to copy
     */
    // OOP[Constructors]: copy constructor
    // OOP[Access Modifiers]: protected - only subclasses may call it
    protected User(User other) {
        this(other.id, other.name, other.email, other.passwordHash, other.role, other.active);
    }

    /**
     * Returns the short text shown at the top of the dashboard.
     *
     * @return the summary
     */
    public abstract String getDashboardSummary();

    /**
     * Returns the role text shown to users, for example "Student".
     *
     * @return the role label
     */
    public abstract String getRoleLabel();

    /**
     * Returns a friendly greeting. Subclasses reuse it in their dashboard text.
     *
     * @return "Welcome, name"
     */
    // OOP[Access Modifiers]: protected helper method shared with subclasses
    protected String greeting() {
        return "Welcome, " + name;
    }

    @Override
    // OOP[Final Keyword]: final method, subclasses may not change how ids are read
    public final long getId() {
        return id;
    }

    /**
     * Sets the id (after the account was saved).
     *
     * @param id a non-negative id
     */
    public final void setId(long id) {
        if (id < 0) {
            throw ValidationException.forField("id", "Id must not be negative.");
        }
        this.id = id;
    }

    /**
     * Returns the full name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the name after validating it.
     *
     * @param name the new name
     */
    // OOP[Encapsulation]: setter validates its input before storing it
    public final void setName(String name) {
        this.name = Validator.name(name);
    }

    /**
     * Returns the e-mail address.
     *
     * @return the e-mail
     */
    public String getEmail() {
        return email;
    }

    /**
     * Sets the e-mail after validating it.
     *
     * @param email the new e-mail
     */
    public final void setEmail(String email) {
        this.email = Validator.email(email);
    }

    /**
     * Returns the stored password hash.
     *
     * @return the hash
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Stores a new password hash.
     *
     * @param passwordHash an already hashed password
     */
    public final void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) {
            throw ValidationException.forField("password", "Password hash is missing.");
        }
        this.passwordHash = passwordHash;
    }

    /**
     * Returns the role.
     *
     * @return the role
     */
    public Role getRole() {
        return role;
    }

    /**
     * Tells whether the account may log in.
     *
     * @return {@code true} when active
     */
    public boolean isActive() {
        return active;
    }

    /** Blocks the account from logging in. */
    public void deactivate() {
        active = false;
    }

    /** Allows the account to log in again. */
    public void activate() {
        active = true;
    }

    /**
     * Tells whether this account is a head of department.
     *
     * @return {@code false}, overridden by {@link HeadOfDepartment}
     */
    public boolean isHeadOfDepartment() {
        return false;
    }

    /**
     * Checks a clear-text password against the stored hash.
     *
     * @param rawPassword the password typed by the user
     * @return {@code true} when it matches
     */
    public final boolean matchesPassword(String rawPassword) {
        return PasswordHasher.verify(rawPassword, passwordHash);
    }

    /**
     * Compares accounts by id and e-mail.
     *
     * @param o the other object
     * @return {@code true} when equal
     */
    // OOP[instanceof and Casting]: pattern matching for instanceof binds the cast variable in one step
    // OOP[equals hashCode toString]: equals and hashCode both use id and email
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User other)) {
            return false;
        }
        return id == other.id && email.equals(other.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email);
    }

    /**
     * Returns a readable description without the password hash.
     *
     * @return the text
     */
    @Override
    public String toString() {
        return getRoleLabel() + "#" + id + " " + name + " <" + email + ">";
    }
}
