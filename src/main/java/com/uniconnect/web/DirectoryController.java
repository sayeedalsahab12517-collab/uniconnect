package com.uniconnect.web;

import com.uniconnect.model.Department;
import com.uniconnect.model.Role;
import com.uniconnect.model.SlotStatus;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeSlot;
import com.uniconnect.model.User;
import com.uniconnect.service.AppContext;
import com.uniconnect.service.DirectoryService;
import com.uniconnect.service.UserService;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Departments, the faculty directory, teacher profiles and the teacher's own profile edit. */
public final class DirectoryController {
    private static final int SLOT_WINDOW_DAYS = 30;
    private final AppContext context;
    private final DirectoryService directory;
    private final UserService users;
    private final AuthMiddleware guard;

    /**
     * Creates the controller.
     *
     * @param context the wired application
     * @param guard   the session middleware
     */
    public DirectoryController(AppContext context, AuthMiddleware guard) {
        this.context = context;
        this.directory = context.directory();
        this.users = context.users();
        this.guard = guard;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        app.get("/api/departments", ctx -> {
            guard.require(ctx);
            List<Map<String, Object>> list = new ArrayList<>();
            for (Department department : directory.listDepartments()) {
                list.add(Dtos.department(department));
            }
            Json.ok(ctx, list);
        });
        app.get("/api/teachers", this::searchTeachers);
        app.get("/api/teachers/{id}", this::teacherProfile);
        app.put("/api/teachers/me", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            Req req = Req.of(ctx);
            Teacher updated = users.updateTeacherProfile(actor, req.text("designation"), req.text("office"),
                    req.text("bio"));
            Json.ok(ctx, Map.of("user", Dtos.user(updated)));
        });
    }

    private void searchTeachers(Context ctx) {
        guard.require(ctx);
        String name = valueOrEmpty(ctx.queryParam("name"));
        String department = valueOrEmpty(ctx.queryParam("department"));
        String dayText = valueOrEmpty(ctx.queryParam("day"));
        List<Teacher> found = dayText.isBlank()
                ? directory.searchTeachers(name, department)
                : directory.searchTeachers(name, department, Req.parseDay("day", dayText));
        List<Teacher> sorted = directory.sorted(found, valueOrEmpty(ctx.queryParam("sort")));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Teacher teacher : sorted) {
            list.add(Dtos.teacherSummary(teacher, directory.openSlots(teacher)));
        }
        Json.ok(ctx, list);
    }

    private void teacherProfile(Context ctx) {
        guard.require(ctx);
        Teacher teacher = directory.loadProfile(Req.pathId(ctx, "id"));
        LocalDate today = LocalDate.now(context.getConfig().clock());
        LocalDate last = today.plusDays(SLOT_WINDOW_DAYS);
        List<Map<String, Object>> slots = new ArrayList<>();
        for (TimeSlot slot : teacher.getSlots()) {
            boolean inWindow = !slot.getDate().isBefore(today) && !slot.getDate().isAfter(last);
            if (inWindow && slot.getStatus() != SlotStatus.BLOCKED) {
                slots.add(Dtos.slot(slot));
            }
        }
        List<Map<String, Object>> schedule = new ArrayList<>();
        teacher.getSchedule().forEach(entry -> schedule.add(Dtos.schedule(entry)));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("teacher", Dtos.user(teacher));
        body.put("departmentName", departmentName(teacher.getDepartmentCode()));
        body.put("schedule", schedule);
        body.put("slots", slots);
        Json.ok(ctx, body);
    }

    private String departmentName(String code) {
        return directory.listDepartments().stream()
                .filter(department -> department.getCode().equalsIgnoreCase(code))
                .map(Department::getName)
                .findFirst()
                .orElse(code);
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
