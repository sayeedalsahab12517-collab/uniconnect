package com.uniconnect.web;

import com.uniconnect.model.Role;
import com.uniconnect.model.SlotStatus;
import com.uniconnect.model.User;
import com.uniconnect.service.AppContext;
import com.uniconnect.service.ScheduleService;
import io.javalin.Javalin;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** A teacher's own consultation slots and class schedule. Only the TEACHER role may use these routes. */
public final class ScheduleController {
    private final ScheduleService schedule;
    private final AuthMiddleware guard;

    /**
     * Creates the controller.
     *
     * @param context the wired application
     * @param guard   the session middleware
     */
    public ScheduleController(AppContext context, AuthMiddleware guard) {
        this.schedule = context.schedule();
        this.guard = guard;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        registerSlots(app);
        registerClassSchedule(app);
    }

    private void registerSlots(Javalin app) {
        app.get("/api/teacher/slots", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            List<Map<String, Object>> list = new ArrayList<>();
            schedule.listSlots(actor).forEach(slot -> list.add(Dtos.slot(slot)));
            Json.ok(ctx, list);
        });
        app.post("/api/teacher/slots", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            Req req = Req.of(ctx);
            Json.created(ctx, Dtos.slot(schedule.addSlot(actor, req.date("date"), req.time("start"),
                    req.time("end"))));
        });
        app.put("/api/teacher/slots/{id}", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            Req req = Req.of(ctx);
            SlotStatus status = req.text("status").isBlank() ? null
                    : Req.parseEnum(SlotStatus.class, "status", req.text("status"));
            Json.ok(ctx, Dtos.slot(schedule.updateSlot(actor, Req.pathId(ctx, "id"), req.date("date"),
                    req.time("start"), req.time("end"), status)));
        });
        app.delete("/api/teacher/slots/{id}", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            schedule.deleteSlot(actor, Req.pathId(ctx, "id"));
            Json.noContent(ctx);
        });
    }

    private void registerClassSchedule(Javalin app) {
        app.get("/api/teacher/schedule", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            List<Map<String, Object>> list = new ArrayList<>();
            schedule.listSchedule(actor).forEach(entry -> list.add(Dtos.schedule(entry)));
            Json.ok(ctx, list);
        });
        app.post("/api/teacher/schedule", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            Req req = Req.of(ctx);
            Json.created(ctx, Dtos.schedule(schedule.addScheduleEntry(actor, req.day("dayOfWeek"),
                    req.time("start"), req.time("end"), req.text("courseCode"), req.text("room"))));
        });
        app.put("/api/teacher/schedule/{id}", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            Req req = Req.of(ctx);
            Json.ok(ctx, Dtos.schedule(schedule.updateScheduleEntry(actor, Req.pathId(ctx, "id"),
                    req.day("dayOfWeek"), req.time("start"), req.time("end"), req.text("courseCode"),
                    req.text("room"))));
        });
        app.delete("/api/teacher/schedule/{id}", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            schedule.deleteScheduleEntry(actor, Req.pathId(ctx, "id"));
            Json.noContent(ctx);
        });
    }
}
