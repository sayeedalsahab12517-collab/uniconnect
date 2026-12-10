package com.uniconnect.service;

import com.uniconnect.exception.InvalidLoginException;
import com.uniconnect.exception.ValidationException;
import com.uniconnect.model.Role;
import com.uniconnect.model.User;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.UserRepository;
import com.uniconnect.util.LoginRateLimiter;
import com.uniconnect.util.PasswordHasher;
import com.uniconnect.util.Validator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registration, login, logout and session lookup.
 */
public class AuthService {
    // OOP[Static Members]: one dummy hash is computed once so unknown e-mails take as long as wrong passwords
    private static final String DUMMY_HASH = PasswordHasher.hash("not-a-real-password-1");

    private final UserRepository users;
    private final DepartmentRepository departments;
    private final SessionManager sessions;
    private final LoginRateLimiter limiter;

    /**
     * Creates the service.
     *
     * @param users       user storage
     * @param departments department storage (to validate the chosen department)
     * @param sessions    the server-side session store
     * @param limiter     the login rate limiter
     */
    // OOP[SOLID]: DIP - the service receives repository interfaces through its constructor, never a JDBC class
    public AuthService(UserRepository users, DepartmentRepository departments, SessionManager sessions,
                       LoginRateLimiter limiter) {
        this.users = users;
        this.departments = departments;
        this.sessions = sessions;
        this.limiter = limiter;
    }

    /**
     * The outcome of a successful login or registration.
     *
     * @param user  the signed-in user
     * @param token the new session token
     */
    // OOP[Nested Classes]: static nested record carrying two values out of a method
    public record LoginResult(User user, String token) {
    }

    /**
     * Registers a new student and signs them in.
     *
     * @param name       full name
     * @param email      e-mail address
     * @param password   chosen password
     * @param studentId  university student id
     * @param department department code such as CSE
     * @param semester   current semester
     * @return the new student with a session token
     */
    public LoginResult registerStudent(String name, String email, String password, String studentId,
                                       String department, int semester) {
        Map<String, String> fieldErrors = new HashMap<>();
        String cleanEmail = Validator.email(email);
        if (users.findByEmail(cleanEmail).isPresent()) {
            fieldErrors.put("email", "An account with this e-mail already exists.");
        }
        if (departments.findByCode(department == null ? "" : department.trim()).isEmpty()) {
            fieldErrors.put("department", "Choose an existing department.");
        }
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException(ValidationException.DEFAULT_MESSAGE, fieldErrors);
        }
        Map<String, String> attrs = new HashMap<>();
        attrs.put("studentId", Validator.requireText("studentId", studentId, 30));
        attrs.put("department", department.trim().toUpperCase());
        attrs.put("semester", String.valueOf(Validator.range("semester", semester, 1, 12)));
        User student = UserFactory.create(Role.STUDENT, Validator.name(name), cleanEmail, password, attrs);
        users.save(student);
        return new LoginResult(student, sessions.createSession(student.getId(), student.getRole()));
    }

    /**
     * Signs a user in. The failure message is always the same generic text.
     *
     * @param clientKey identifies the caller (for example the IP address) for rate limiting
     * @param email     the e-mail address
     * @param password  the password
     * @return the user with a new session token
     */
    public LoginResult login(String clientKey, String email, String password) {
        String key = LoginRateLimiter.keyFor(clientKey, email == null ? "" : email.toLowerCase());
        limiter.checkAllowed(key);
        Optional<User> found = email == null ? Optional.empty() : users.findByEmail(email.trim());
        String hash = found.map(User::getPasswordHash).orElse(DUMMY_HASH);
        boolean passwordOk = password != null && PasswordHasher.verify(password, hash);
        if (found.isEmpty() || !passwordOk || !found.get().isActive()) {
            limiter.recordFailure(key);
            throw new InvalidLoginException();
        }
        limiter.recordSuccess(key);
        User user = found.get();
        return new LoginResult(user, sessions.createSession(user.getId(), user.getRole()));
    }

    /**
     * Ends a session.
     *
     * @param token the session token, may be {@code null}
     */
    public void logout(String token) {
        if (token != null) {
            sessions.invalidate(token);
        }
    }

    /**
     * Finds the active user that owns a session token.
     *
     * @param token the token from the cookie, may be {@code null}
     * @return the user or empty when the session is missing, expired or the account is inactive
     */
    public Optional<User> authenticate(String token) {
        if (token == null) {
            return Optional.empty();
        }
        return sessions.lookup(token).flatMap(session -> users.findById(session.getUserId()))
                .filter(User::isActive);
    }
}
