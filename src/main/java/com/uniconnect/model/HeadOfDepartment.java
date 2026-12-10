package com.uniconnect.model;

/**
 * A teacher who also leads a department.
 */
// OOP[Inheritance]: multilevel inheritance User -> Teacher -> HeadOfDepartment
public class HeadOfDepartment extends Teacher {

    /**
     * Creates a head of department with all profile data.
     *
     * @param id             id, 0 when not saved yet
     * @param name           full name
     * @param email          e-mail address
     * @param passwordHash   stored password hash
     * @param employeeId     employee number
     * @param designation    job title
     * @param departmentCode department code
     * @param office         office or room
     * @param bio            short biography
     */
    public HeadOfDepartment(long id, String name, String email, String passwordHash, String employeeId,
                            String designation, String departmentCode, String office, String bio) {
        super(id, name, email, passwordHash, employeeId, designation, departmentCode, office, bio);
    }

    /**
     * Promotes a teacher: copies the teacher (including slots and schedule) into a head of department.
     *
     * @param teacher the teacher to promote
     */
    public HeadOfDepartment(Teacher teacher) {
        super(teacher);
    }

    @Override
    public boolean isHeadOfDepartment() {
        return true;
    }

    @Override
    public String getRoleLabel() {
        return "Head of Department";
    }

    @Override
    public String getDashboardSummary() {
        // OOP[this and super]: super.getDashboardSummary() reuses the Teacher text and extends it
        return super.getDashboardSummary() + " You lead the " + getDepartmentCode() + " department.";
    }
}
