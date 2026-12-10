package com.uniconnect.web;

import com.uniconnect.model.Role;
import com.uniconnect.model.User;
import com.uniconnect.service.AdminOverviewService;
import com.uniconnect.service.AppContext;
import com.uniconnect.service.DirectoryService;
import com.uniconnect.service.UserService;
import io.javalin.Javalin;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Administration: users, departments, courses, faculty head and the activity overview. ADMIN only. */
public final class AdminController {
    private static final String[] USER_ATTRIBUTES = {"studentId", "semester", "department", "employeeId",
        "designation", "office", "bio", "headOfDepartment"};
    private final UserService users;
    private final DirectoryService directory;
    private final AdminOverviewService overview;
    private final AuthMiddleware guard;

    /**
     * Creates the controller.
     *
     * @param context the wired application
     * @param guard   the session middleware
     */
    public AdminController(AppContext context, AuthMiddleware guard) {
        this.users = context.users();
        this.directory = context.directory();
        this.overview = context.overview();
        this.guard = guard;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        registerUsers(app);
        registerDepartments(app);
        app.get("/api/admin/overview", ctx -> {
            guard.require(ctx, Role.ADMIN);
            Json.ok(ctx, overviewBody(overview.overview()));
        });
    }

    private void registerUsers(Javalin app) {
        app.get("/api/admin/users", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            List<Map<String, Object>> list = new ArrayList<>();
            users.listUsers(actor).forEach(user -> list.add(Dtos.user(user)));
            Json.ok(ctx, list);
        });
        app.post("/api/admin/users", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            Req req = Req.of(ctx);
            Role role = Req.parseEnum(Role.class, "role", req.text("role"));
            Json.created(ctx, Dtos.user(users.createUser(actor, role, req.text("name"), req.text("email"),
                    req.text("password"), req.textMap(USER_ATTRIBUTES))));
        });
        app.post("/api/admin/users/{id}/deactivate", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            Json.ok(ctx, Dtos.user(users.setActive(actor, Req.pathId(ctx, "id"), false)));
        });
        app.post("/api/admin/users/{id}/activate", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            Json.ok(ctx, Dtos.user(users.setActive(actor, Req.pathId(ctx, "id"), true)));
        });
        app.post("/api/admin/users/{id}/role", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            Req req = Req.of(ctx);
            Role role = Req.parseEnum(Role.class, "role", req.text("role"));
            Json.ok(ctx, Dtos.user(users.changeRole(actor, Req.pathId(ctx, "id"), role,
                    req.textMap(USER_ATTRIBUTES))));
        });
    }

    private void registerDepartments(Javalin app) {
        app.post("/api/admin/departments", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            Req req = Req.of(ctx);
            Json.created(ctx, Dtos.department(directory.createDepartment(actor, req.text("code"), req.text("name"))));
        });
        app.put("/api/admin/departments/{id}", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            Req req = Req.of(ctx);
            Json.ok(ctx, Dtos.department(directory.updateDepartment(actor, Req.pathId(ctx, "id"), req.text("code"),
                    req.text("name"))));
        });
        app.delete("/api/admin/departments/{id}", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            directory.deleteDepartment(actor, Req.pathId(ctx, "id"));
            Json.noContent(ctx);
        });
        app.post("/api/admin/departments/{id}/courses", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            Req req = Req.of(ctx);
            directory.addCourse(actor, Req.pathId(ctx, "id"), req.text("code"), req.text("title"),
                    req.integer("creditHours", 3));
            Json.created(ctx, Map.of("ok", true));
        });
        app.delete("/api/admin/courses/{id}", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            directory.deleteCourse(actor, Req.pathId(ctx, "id"));
            Json.noContent(ctx);
        });
        app.post("/api/admin/teachers/{id}/head", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            Json.ok(ctx, Dtos.user(directory.setHeadOfDepartment(actor, Req.pathId(ctx, "id"),
                    Req.of(ctx).flag("headOfDepartment"))));
        });
    }

    private static Map<String, Object> overviewBody(AdminOverviewService.Overview data) {
        Map<String, Object> usersBody = new LinkedHashMap<>();
        usersBody.put("total", data.totalUsers());
        usersBody.put("students", data.students());
        usersBody.put("teachers", data.teachers());
        usersBody.put("admins", data.admins());
        Map<String, Long> byStatus = new LinkedHashMap<>();
        data.appointmentsByStatus().forEach((status, count) -> byStatus.put(status.name(), count));
        List<Map<String, Object>> activity = new ArrayList<>();
        for (AdminOverviewService.ActivityEntry entry : data.recentActivity()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("when", entry.when().toString());
            item.put("text", entry.text());
            activity.add(item);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("users", usersBody);
        body.put("appointmentsByStatus", byStatus);
        body.put("announcements", data.announcements());
        body.put("departments", data.departments());
        body.put("recentActivity", activity);
        return body;
    }
}
