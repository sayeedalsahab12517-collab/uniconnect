package com.uniconnect.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uniconnect.exception.ValidationException;
import com.uniconnect.service.UserFactory;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UserPolymorphismTest {
    private final Student student = (Student) UserFactory.create(Role.STUDENT, "Ayesha Rahman", "ayesha@uni.edu",
            "Passw0rd!", Map.of("studentId", "252-15-101", "department", "CSE", "semester", "3"));
    private final Teacher teacher = (Teacher) UserFactory.create(Role.TEACHER, "Dr. Akter", "akter@uni.edu",
            "Passw0rd!", Map.of("employeeId", "E1", "designation", "Professor", "department", "CSE"));
    private final Teacher head = (Teacher) UserFactory.create(Role.TEACHER, "Dr. Head", "head@uni.edu", "Passw0rd!",
            Map.of("employeeId", "E2", "designation", "Professor", "department", "CSE", "headOfDepartment", "true"));
    private final User admin = UserFactory.create(Role.ADMIN, "Admin", "admin@uni.edu", "Passw0rd!", Map.of());

    @Test
    void parentReferenceCallsTheChildOverride() {
        List<User> users = List.of(student, teacher, head, admin);
        List<String> labels = users.stream().map(User::getRoleLabel).toList();
        assertEquals(4, labels.stream().distinct().count());
    }

    @Test
    void dashboardSummaryDiffersPerRole() {
        assertTrue(student.getDashboardSummary().contains("CSE"));
        assertNotEquals(teacher.getDashboardSummary(), head.getDashboardSummary());
    }

    @Test
    void factoryBuildsTheRightSubclass() {
        assertTrue(head instanceof HeadOfDepartment);
        assertTrue(head.isHeadOfDepartment());
        assertEquals(false, teacher.isHeadOfDepartment());
        assertEquals(Role.ADMIN, admin.getRole());
    }

    @Test
    void factoryHashesThePassword() {
        assertNotEquals("Passw0rd!", student.getPasswordHash());
        assertTrue(student.matchesPassword("Passw0rd!"));
    }

    @Test
    void setterValidatesTheName() {
        assertThrows(ValidationException.class, () -> student.setName(""));
        student.setName("Ayesha R.");
        assertEquals("Ayesha R.", student.getName());
    }

    @Test
    void copyConstructorMakesAnEqualButDistinctObject() {
        Teacher copy = new Teacher(teacher);
        assertNotSame(teacher, copy);
        assertEquals(teacher, copy);
        assertEquals(teacher.hashCode(), copy.hashCode());
    }

    @Test
    void toStringDoesNotLeakThePasswordHash() {
        assertTrue(!student.toString().contains(student.getPasswordHash()));
    }
}
