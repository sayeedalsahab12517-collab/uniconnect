package com.uniconnect.web;

import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentStatus;
import com.uniconnect.model.Role;
import com.uniconnect.model.User;
import com.uniconnect.service.AppContext;
import com.uniconnect.service.AppointmentService;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Booking and deciding on appointments, plus the CSV history export. All rules live in AppointmentService. */
public final class AppointmentController {
    private final AppointmentService appointments;
    private final AuthMiddleware guard;

    /**
     * Creates the controller.
     *
     * @param context the wired application
     * @param guard   the session middleware
     */
    public AppointmentController(AppContext context, AuthMiddleware guard) {
        this.appointments = context.appointments();
        this.guard = guard;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        app.post("/api/appointments", ctx -> {
            User actor = guard.require(ctx, Role.STUDENT);
            Req req = Req.of(ctx);
            Json.created(ctx, Dtos.appointment(appointments.book(actor, req.number("slotId"), req.text("purpose"))));
        });
        app.get("/api/appointments/mine", this::listMine);
        app.get("/api/appointments/export.csv", this::exportCsv);
        app.get("/api/appointments/{id}", ctx -> {
            User actor = guard.require(ctx);
            Json.ok(ctx, Dtos.appointment(appointments.get(actor, Req.pathId(ctx, "id"))));
        });
        registerStudentActions(app);
        registerTeacherActions(app);
    }

    private void registerStudentActions(Javalin app) {
        app.post("/api/appointments/{id}/cancel", ctx -> {
            User actor = guard.require(ctx, Role.STUDENT);
            Json.ok(ctx, Dtos.appointment(appointments.cancel(actor, Req.pathId(ctx, "id"))));
        });
        app.post("/api/appointments/{id}/accept-proposal", ctx -> {
            User actor = guard.require(ctx, Role.STUDENT);
            Json.ok(ctx, Dtos.appointment(appointments.acceptProposal(actor, Req.pathId(ctx, "id"))));
        });
        app.post("/api/appointments/{id}/decline-proposal", ctx -> {
            User actor = guard.require(ctx, Role.STUDENT);
            Json.ok(ctx, Dtos.appointment(appointments.declineProposal(actor, Req.pathId(ctx, "id"))));
        });
    }

    private void registerTeacherActions(Javalin app) {
        app.post("/api/appointments/{id}/approve", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            Json.ok(ctx, Dtos.appointment(appointments.approve(actor, Req.pathId(ctx, "id"))));
        });
        app.post("/api/appointments/{id}/reject", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            Json.ok(ctx, Dtos.appointment(appointments.reject(actor, Req.pathId(ctx, "id"),
                    Req.of(ctx).text("note"))));
        });
        app.post("/api/appointments/{id}/propose", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER);
            Req req = Req.of(ctx);
            Json.ok(ctx, Dtos.appointment(appointments.propose(actor, Req.pathId(ctx, "id"), req.number("slotId"),
                    req.text("note"))));
        });
    }

    private void listMine(Context ctx) {
        User actor = guard.require(ctx, Role.STUDENT, Role.TEACHER);
        String statusText = ctx.queryParam("status");
        AppointmentStatus status = statusText == null || statusText.isBlank() ? null
                : Req.parseEnum(AppointmentStatus.class, "status", statusText);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Appointment appointment : appointments.listFor(actor, status)) {
            list.add(Dtos.appointment(appointment));
        }
        Json.ok(ctx, list);
    }

    private void exportCsv(Context ctx) {
        User actor = guard.require(ctx, Role.STUDENT, Role.TEACHER);
        ctx.contentType("text/csv; charset=utf-8");
        ctx.header("Content-Disposition", "attachment; filename=\"appointments.csv\"");
        ctx.result(appointments.exportCsv(actor));
    }
}
