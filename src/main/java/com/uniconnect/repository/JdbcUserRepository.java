package com.uniconnect.repository;

import com.uniconnect.exception.NotFoundException;
import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.Role;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.User;
import com.uniconnect.service.UserFactory;
import com.uniconnect.util.IdGenerator;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC implementation of {@link UserRepository}. All roles share the {@code users} table.
 */
// OOP[Design Patterns]: Repository/DAO pattern - SQL lives here and nowhere else
public class JdbcUserRepository implements UserRepository {
    private static final String COLUMNS = "id, role, name, email, password_hash, active, student_id, department_code, "
            + "semester, employee_id, designation, office, bio, head_of_department";

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database helper
     */
    public JdbcUserRepository(Database database) {
        this.database = database;
    }

    @Override
    public User save(User user) {
        if (user.getId() == 0L) {
            return insert(user);
        }
        int changed = update(user);
        if (changed == 0) {
            throw NotFoundException.of("User", user.getId());
        }
        return user;
    }

    @Override
    public Optional<User> findById(long id) {
        return database.queryOne("SELECT " + COLUMNS + " FROM users WHERE id = ?",
                statement -> statement.setLong(1, id), JdbcUserRepository::map);
    }

    @Override
    public List<User> findAll() {
        return database.queryList("SELECT " + COLUMNS + " FROM users ORDER BY name",
                Database.NO_PARAMETERS, JdbcUserRepository::map);
    }

    @Override
    public boolean deleteById(long id) {
        return database.update("DELETE FROM users WHERE id = ?", statement -> statement.setLong(1, id)) > 0;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return database.queryOne("SELECT " + COLUMNS + " FROM users WHERE lower(email) = lower(?)",
                statement -> statement.setString(1, email), JdbcUserRepository::map);
    }

    @Override
    public List<User> findByRole(Role role) {
        return database.queryList("SELECT " + COLUMNS + " FROM users WHERE role = ? ORDER BY name",
                statement -> statement.setString(1, role.name()), JdbcUserRepository::map);
    }

    @Override
    public long countByRole(Role role) {
        return database.count("SELECT COUNT(*) FROM users WHERE role = ?",
                statement -> statement.setString(1, role.name()));
    }

    private User insert(User user) {
        long id = database.insert("INSERT INTO users (role, name, email, password_hash, active, student_id, "
                + "department_code, semester, employee_id, designation, office, bio, head_of_department) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", statement -> bind(statement, user, 1));
        user.setId(id);
        IdGenerator.reserve(id);
        return user;
    }

    private int update(User user) {
        return database.update("UPDATE users SET role = ?, name = ?, email = ?, password_hash = ?, active = ?, "
                + "student_id = ?, department_code = ?, semester = ?, employee_id = ?, designation = ?, "
                + "office = ?, bio = ?, head_of_department = ? WHERE id = ?", statement -> {
                    bind(statement, user, 1);
                    statement.setLong(14, user.getId());
                });
    }

    private static void bind(java.sql.PreparedStatement statement, User user, int first) throws SQLException {
        int i = first;
        statement.setString(i++, user.getRole().name());
        statement.setString(i++, user.getName());
        statement.setString(i++, user.getEmail());
        statement.setString(i++, user.getPasswordHash());
        statement.setInt(i++, user.isActive() ? 1 : 0);
        // OOP[instanceof and Casting]: pattern matching for instanceof picks the role-specific columns
        if (user instanceof Student student) {
            statement.setString(i++, student.getStudentId());
            statement.setString(i++, student.getDepartmentCode());
            statement.setInt(i++, student.getSemester());
            i = setNulls(statement, i, 4);
        } else if (user instanceof Teacher teacher) {
            statement.setNull(i++, Types.VARCHAR);
            statement.setString(i++, teacher.getDepartmentCode());
            statement.setNull(i++, Types.INTEGER);
            statement.setString(i++, teacher.getEmployeeId());
            statement.setString(i++, teacher.getDesignation());
            statement.setString(i++, teacher.getOffice());
            statement.setString(i++, teacher.getBio());
        } else {
            i = setNulls(statement, i, 7);
        }
        statement.setInt(i, user.isHeadOfDepartment() ? 1 : 0);
    }

    private static int setNulls(java.sql.PreparedStatement statement, int first, int count) throws SQLException {
        int i = first;
        for (int n = 0; n < count; n++) {
            statement.setNull(i++, Types.VARCHAR);
        }
        return i;
    }

    private static User map(ResultSet row) throws SQLException {
        Role role = Role.valueOf(row.getString("role"));
        Map<String, String> attrs = new HashMap<>();
        putIfPresent(attrs, "studentId", row.getString("student_id"));
        putIfPresent(attrs, "department", row.getString("department_code"));
        putIfPresent(attrs, "semester", row.getObject("semester") == null ? null : String.valueOf(row.getInt("semester")));
        putIfPresent(attrs, "employeeId", row.getString("employee_id"));
        putIfPresent(attrs, "designation", row.getString("designation"));
        putIfPresent(attrs, "office", row.getString("office"));
        putIfPresent(attrs, "bio", row.getString("bio"));
        attrs.put("headOfDepartment", String.valueOf(row.getInt("head_of_department") == 1));
        // OOP[Design Patterns]: Factory pattern rebuilds the right subclass from a stored row
        User user = UserFactory.restore(row.getLong("id"), role, row.getString("name"), row.getString("email"),
                row.getString("password_hash"), attrs);
        if (row.getInt("active") == 0) {
            user.deactivate();
        }
        return user;
    }

    private static void putIfPresent(Map<String, String> attrs, String key, String value) {
        if (value != null) {
            attrs.put(key, value);
        }
    }

    /**
     * Gives the generic {@link Repository} helper a use: indexes all users by id.
     *
     * @return map of user id to user
     */
    public Map<Long, User> indexAll() {
        return Repository.indexById(findAll());
    }
}
