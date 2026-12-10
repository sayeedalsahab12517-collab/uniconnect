package com.uniconnect.repository;

import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.Role;
import com.uniconnect.model.User;
import java.util.List;
import java.util.Optional;

/**
 * Storage contract for users of every role.
 */
// OOP[Interfaces]: a repository interface extending the generic Repository<T>
public interface UserRepository extends Repository<User> {

    /**
     * Finds a user by e-mail address (case-insensitive).
     *
     * @param email the address
     * @return the user or empty
     */
    Optional<User> findByEmail(String email);

    /**
     * Lists all users with a role.
     *
     * @param role the role
     * @return the users, ordered by name
     */
    List<User> findByRole(Role role);

    /**
     * Counts users with a role.
     *
     * @param role the role
     * @return the number of users
     */
    long countByRole(Role role);
}
