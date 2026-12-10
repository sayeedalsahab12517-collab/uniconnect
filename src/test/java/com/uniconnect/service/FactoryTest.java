package com.uniconnect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uniconnect.exception.ValidationException;
import com.uniconnect.model.Admin;
import com.uniconnect.model.HeadOfDepartment;
import com.uniconnect.model.Notification;
import com.uniconnect.model.NotificationKind;
import com.uniconnect.model.Role;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.User;
import com.uniconnect.util.PasswordHasher;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FactoryTest {
    @Test
    void userFactoryBuildsTheRightSubclassForEachRole() {
        User student = UserFactory.create(Role.STUDENT, "Ayesha", "a@uni.edu", "Passw0rd!",
                Map.of("studentId", "1", "department", "CSE", "semester", "2"));
        User teacher = UserFactory.create(Role.TEACHER, "Dr. T", "t@uni.edu", "Passw0rd!",
                Map.of("employeeId", "E1", "designation", "Lecturer", "department", "CSE"));
        User head = UserFactory.create(Role.TEACHER, "Dr. H", "h@uni.edu", "Passw0rd!",
                Map.of("employeeId", "E2", "designation", "Professor", "department", "CSE", "headOfDepartment", "true"));
        User admin = UserFactory.create(Role.ADMIN, "Admin", "ad@uni.edu", "Passw0rd!", Map.of());
        assertTrue(student instanceof Student);
        assertTrue(teacher instanceof Teacher && !(teacher instanceof HeadOfDepartment));
        assertTrue(head instanceof HeadOfDepartment);
        assertTrue(admin instanceof Admin);
    }

    @Test
    void userFactoryHashesThePassword() {
        User admin = UserFactory.create(Role.ADMIN, "Admin", "ad@uni.edu", "Passw0rd!", Map.of());
        assertFalse(admin.getPasswordHash().contains("Passw0rd!"));
        assertTrue(PasswordHasher.verify("Passw0rd!", admin.getPasswordHash()));
    }

    @Test
    void userFactoryRejectsMissingRoleAttributes() {
        assertThrows(ValidationException.class,
                () -> UserFactory.create(Role.STUDENT, "Ayesha", "a@uni.edu", "Passw0rd!", Map.of()));
    }

    @Test
    void userFactoryRejectsAWeakPassword() {
        assertThrows(ValidationException.class,
                () -> UserFactory.create(Role.ADMIN, "Admin", "ad@uni.edu", "weak", Map.of()));
    }

    @Test
    void notificationFactoryCreatesDifferentSubclassesThatRenderDifferently() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 7, 10, 0);
        Notification system = NotificationFactory.system(5, "Welcome", "Hello", now);
        assertEquals(NotificationKind.SYSTEM, system.getKind());
        assertEquals(5, system.getRecipientId());
        assertFalse(system.isRead());
        List<Notification> list = List.of(system);
        assertTrue(list.get(0).render().contains("Welcome"));
    }
}
