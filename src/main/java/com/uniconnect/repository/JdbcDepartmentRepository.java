package com.uniconnect.repository;

import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.NotFoundException;
import com.uniconnect.model.Course;
import com.uniconnect.model.Department;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link DepartmentRepository}.
 */
public class JdbcDepartmentRepository implements DepartmentRepository {
    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database helper
     */
    public JdbcDepartmentRepository(Database database) {
        this.database = database;
    }

    @Override
    public Department save(Department department) {
        if (department.getId() == 0L) {
            long id = database.insert("INSERT INTO departments (code, name) VALUES (?, ?)", statement -> {
                statement.setString(1, department.getCode());
                statement.setString(2, department.getName());
            });
            department.setId(id);
            return department;
        }
        int changed = database.update("UPDATE departments SET code = ?, name = ? WHERE id = ?", statement -> {
            statement.setString(1, department.getCode());
            statement.setString(2, department.getName());
            statement.setLong(3, department.getId());
        });
        if (changed == 0) {
            throw NotFoundException.of("Department", department.getId());
        }
        return department;
    }

    @Override
    public Optional<Department> findById(long id) {
        Optional<Department> found = database.queryOne("SELECT id, code, name FROM departments WHERE id = ?",
                statement -> statement.setLong(1, id), JdbcDepartmentRepository::mapDepartment);
        found.ifPresent(this::loadCourses);
        return found;
    }

    @Override
    public Optional<Department> findByCode(String code) {
        Optional<Department> found = database.queryOne(
                "SELECT id, code, name FROM departments WHERE upper(code) = upper(?)",
                statement -> statement.setString(1, code), JdbcDepartmentRepository::mapDepartment);
        found.ifPresent(this::loadCourses);
        return found;
    }

    @Override
    public List<Department> findAll() {
        List<Department> all = database.queryList("SELECT id, code, name FROM departments ORDER BY code",
                Database.NO_PARAMETERS, JdbcDepartmentRepository::mapDepartment);
        all.forEach(this::loadCourses);
        return all;
    }

    @Override
    public boolean deleteById(long id) {
        return database.update("DELETE FROM departments WHERE id = ?", statement -> statement.setLong(1, id)) > 0;
    }

    @Override
    public Course saveCourse(long departmentId, Course course) {
        if (course.getId() == 0L) {
            long id = database.insert("INSERT INTO courses (department_id, code, title, credit_hours) "
                    + "VALUES (?, ?, ?, ?)", statement -> bindCourse(statement, departmentId, course));
            course.setId(id);
            return course;
        }
        int changed = database.update("UPDATE courses SET department_id = ?, code = ?, title = ?, credit_hours = ? "
                + "WHERE id = ?", statement -> {
                    bindCourse(statement, departmentId, course);
                    statement.setLong(5, course.getId());
                });
        if (changed == 0) {
            throw new ConflictException("That course does not exist any more.");
        }
        return course;
    }

    @Override
    public boolean deleteCourse(long courseId) {
        return database.update("DELETE FROM courses WHERE id = ?", statement -> statement.setLong(1, courseId)) > 0;
    }

    @Override
    public long countTeachers(String departmentCode) {
        return database.count("SELECT COUNT(*) FROM users WHERE role = 'TEACHER' AND department_code = ?",
                statement -> statement.setString(1, departmentCode));
    }

    private void loadCourses(Department department) {
        List<Course> courses = database.queryList(
                "SELECT id, code, title, credit_hours FROM courses WHERE department_id = ? ORDER BY code",
                statement -> statement.setLong(1, department.getId()),
                row -> new Course(row.getLong("id"), row.getString("code"), row.getString("title"),
                        row.getInt("credit_hours")));
        department.addCourses(courses.toArray(new Course[0]));
    }

    private static void bindCourse(java.sql.PreparedStatement statement, long departmentId, Course course)
            throws SQLException {
        statement.setLong(1, departmentId);
        statement.setString(2, course.getCode());
        statement.setString(3, course.getTitle());
        statement.setInt(4, course.getCreditHours());
    }

    private static Department mapDepartment(ResultSet row) throws SQLException {
        return new Department(row.getLong("id"), row.getString("code"), row.getString("name"));
    }
}
