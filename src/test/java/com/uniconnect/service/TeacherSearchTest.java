package com.uniconnect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uniconnect.model.Schedule;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeSlot;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TeacherSearchTest {
    private final Teacher akter = new Teacher(1, "Dr. Nasrin Akter", "a@uni.edu", "h", "E-1", "Professor", "CSE");
    private final Teacher hasan = new Teacher(2, "Mr. Rafiq Hasan", "h@uni.edu", "h", "E-2", "Lecturer", "EEE");
    private final Teacher zaman = new Teacher(3, "Ms. Zara Zaman", "z@uni.edu", "h", "E-3", "Lecturer", "CSE");
    private final TeacherSearchStrategies search = new TeacherSearchStrategies(List.of(zaman, hasan, akter));

    @Test
    void searchByNameOnlyIsCaseInsensitive() {
        assertEquals(List.of(akter), search.searchTeachers("NASRIN"));
    }

    @Test
    void searchByNameAndDepartmentNarrowsTheResult() {
        assertEquals(2, search.searchTeachers("", "CSE").size());
        assertEquals(1, search.searchTeachers("zara", "CSE").size());
        assertTrue(search.searchTeachers("zara", "EEE").isEmpty());
    }

    @Test
    void searchWithDayKeepsTeachersWhoHaveAFreeSlotThatDay() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        akter.addSlot(new TimeSlot(1L, akter.getId(), monday, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        hasan.addSlot(new TimeSlot(2L, hasan.getId(), monday, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        hasan.addScheduleEntry(new Schedule(1L, hasan.getId(), DayOfWeek.MONDAY, LocalTime.of(8, 0),
                LocalTime.of(18, 0), "EEE101", "A-1"));
        assertEquals(List.of(akter), search.searchTeachers("", "", DayOfWeek.MONDAY));
    }

    @Test
    void emptyQueryReturnsEveryone() {
        assertEquals(3, search.searchTeachers("").size());
    }

    @Test
    void strategiesAreInterchangeableLambdas() {
        assertTrue(TeacherSearchStrategies.byDepartment("EEE").matches(hasan));
        assertEquals(false, TeacherSearchStrategies.byName("zara").matches(hasan));
    }

    @Test
    void comparatorsSortByNameAndByDepartmentThenName() {
        List<Teacher> list = new ArrayList<>(List.of(zaman, hasan, akter));
        list.sort(Teacher.BY_NAME);
        assertEquals(List.of("Dr. Nasrin Akter", "Mr. Rafiq Hasan", "Ms. Zara Zaman"),
                list.stream().map(Teacher::getName).toList());
        list.sort(Teacher.BY_DEPARTMENT);
        assertEquals(List.of("Dr. Nasrin Akter", "Ms. Zara Zaman", "Mr. Rafiq Hasan"),
                list.stream().map(Teacher::getName).toList());
    }
}
