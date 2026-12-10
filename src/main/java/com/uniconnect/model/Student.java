package com.uniconnect.model;

import com.uniconnect.util.Validator;

/**
 * A student account.
 */
// OOP[Inheritance]: single inheritance, Student is-a User
public class Student extends User {

    private String studentId;
    private String departmentCode;
    private int semester;

    /**
     * Creates a student.
     *
     * @param id             id, 0 when not saved yet
     * @param name           full name
     * @param email          e-mail address
     * @param passwordHash   stored password hash
     * @param studentId      university student number
     * @param departmentCode department code such as CSE
     * @param semester       current semester (1 to 12)
     */
    public Student(long id, String name, String email, String passwordHash,
                   String studentId, String departmentCode, int semester) {
        // OOP[this and super]: super(...) runs the User constructor with the Student role
        super(id, name, email, passwordHash, Role.STUDENT);
        setStudentId(studentId);
        setDepartmentCode(departmentCode);
        setSemester(semester);
    }

    /**
     * Returns the student number.
     *
     * @return the student id
     */
    public String getStudentId() {
        return studentId;
    }

    /**
     * Sets the student number.
     *
     * @param studentId the new number
     */
    public final void setStudentId(String studentId) {
        this.studentId = Validator.requireText("studentId", studentId, 30);
    }

    /**
     * Returns the department code.
     *
     * @return the code
     */
    public String getDepartmentCode() {
        return departmentCode;
    }

    /**
     * Sets the department code.
     *
     * @param departmentCode the new code
     */
    public final void setDepartmentCode(String departmentCode) {
        this.departmentCode = Validator.requireText("department", departmentCode, 20);
    }

    /**
     * Returns the semester.
     *
     * @return the semester
     */
    public int getSemester() {
        return semester;
    }

    /**
     * Sets the semester.
     *
     * @param semester value from 1 to 12
     */
    public final void setSemester(int semester) {
        this.semester = Validator.range("semester", semester, 1, 12);
    }

    // OOP[Polymorphism-Overriding]: Student gives its own body to the abstract getRoleLabel()
    @Override
    public String getRoleLabel() {
        return Role.STUDENT.getLabel();
    }

    @Override
    public String getDashboardSummary() {
        return greeting() + " (" + studentId + "), " + departmentCode + ", semester " + semester + ".";
    }
}
