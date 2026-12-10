package com.uniconnect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uniconnect.interfaces.SearchStrategy;
import com.uniconnect.model.Role;
import com.uniconnect.model.Schedule;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeSlot;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SearchAndComparatorTest {
    private final Teacher zaman = teacher("Prof. Zaman", "CSE");
    private final Teacher akter = teacher("Dr. Akter", "CSE");
    private final Teacher hasan = teacher("Mr. Hasan", "EEE");
    private final TeacherSearchStrategies search = new TeacherSearchStrategies(List.of(zaman, akter, hasan));

    private static Teacher teacher(String name, String department) {
        return (Teacher) UserFactory.create(Role.TEACHER, name, name.replaceAll("\\W", "") + "@uni.edu", "Passw0rd!",
                Map.of("employeeId", name, "designation", "Lecturer", "department", department));
    }

    @Test
    void overloadWithOneArgumentSearchesByName() {
        assertEquals(List.of(akter), search.searchTeachers("akter"));
    }

    @Test
    void overloadWithTwoArgumentsAlsoFiltersByDepartment() {
        assertEquals(2, search.searchTeachers("", "CSE").size());
        assertTrue(search.searchTeachers("hasan", "CSE").isEmpty());
    }

    @Test
    void overloadWithADayKeepsOnlyTeachersWithAFreeSlotThatDay() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        zaman.addSlot(new TimeSlot(1L, zaman.getId(), monday, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        akter.addSlot(new TimeSlot(2L, akter.getId(), monday, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        akter.addScheduleEntry(new Schedule(1L, akter.getId(), DayOfWeek.MONDAY, LocalTime.of(8, 0),
                LocalTime.of(18, 0), "CSE101", "B-1"));
        List<Teacher> free = search.searchTeachers("", "CSE", DayOfWeek.MONDAY);
        assertEquals(List.of(zaman), free);
    }

    @Test
    void searchIsCaseInsensitive() {
        assertEquals(1, search.searchTeachers("ZAMAN").size());
    }

    @Test
    void comparatorSortsTeachersByName() {
        List<Teacher> list = new ArrayList<>(List.of(zaman, hasan, akter));
        list.sort(Teacher.BY_NAME);
        assertEquals(List.of(akter, hasan, zaman), list);
    }

    @Test
    void strategiesAreInterchangeableFunctions() {
        List<Teacher> all = List.of(zaman, akter, hasan);
        assertEquals(2, all.stream().filter(TeacherSearchStrategies.byDepartment("CSE")::matches).count());
        SearchStrategy<Teacher> cseNamedZaman = TeacherSearchStrategies.byDepartment("CSE")
                .and(TeacherSearchStrategies.byName("zaman"));
        assertEquals(List.of(zaman), all.stream().filter(cseNamedZaman::matches).toList());
    }
}
