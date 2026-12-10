package com.uniconnect.repository;

import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.Course;
import com.uniconnect.model.Department;
import java.util.Optional;

/**
 * Storage contract for departments and their courses.
 */
public interface DepartmentRepository extends Repository<Department> {

    /**
     * Finds a department by its short code such as {@code CSE}.
     *
     * @param code the code
     * @return the department (with courses) or empty
     */
    Optional<Department> findByCode(String code);

    /**
     * Adds or updates a course of a department.
     *
     * @param departmentId the owning department
     * @param course       the course; id 0 means a new course
     * @return the saved course
     */
    Course saveCourse(long departmentId, Course course);

    /**
     * Deletes a course.
     *
     * @param courseId the course id
     * @return {@code true} when a course was deleted
     */
    boolean deleteCourse(long courseId);

    /**
     * Counts the teachers that belong to a department.
     *
     * @param departmentCode the department code
     * @return number of teachers
     */
    long countTeachers(String departmentCode);
}
