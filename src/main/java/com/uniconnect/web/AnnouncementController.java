package com.uniconnect.web;

import com.uniconnect.model.Audience;
import com.uniconnect.model.Role;
import com.uniconnect.model.User;
import com.uniconnect.service.AnnouncementService;
import com.uniconnect.service.AppContext;
import io.javalin.Javalin;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Academic notices: list, post, edit, delete, pin and mark as read. */
public final class AnnouncementController {
    private final AnnouncementService announcements;
    private final AuthMiddleware guard;

    /**
     * Creates the controller.
     *
     * @param context the wired application
     * @param guard   the session middleware
     */
    public AnnouncementController(AppContext context, AuthMiddleware guard) {
        this.announcements = context.announcements();
        this.guard = guard;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        app.get("/api/announcements", ctx -> {
            User actor = guard.require(ctx);
            String query = ctx.queryParam("q");
            boolean unreadOnly = Boolean.parseBoolean(ctx.queryParam("unreadOnly"));
            List<Map<String, Object>> list = new ArrayList<>();
            for (AnnouncementService.Entry entry : announcements.list(actor, query == null ? "" : query, unreadOnly)) {
                list.add(Dtos.announcement(entry));
            }
            Json.ok(ctx, list);
        });
        app.post("/api/announcements", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER, Role.ADMIN);
            Req req = Req.of(ctx);
            Json.created(ctx, Dtos.announcement(announcements.post(actor, req.text("title"), req.text("body"),
                    Req.parseEnum(Audience.class, "audience", req.text("audience")), req.text("departmentCode"),
                    req.flag("pinned"))));
        });
        app.put("/api/announcements/{id}", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER, Role.ADMIN);
            Req req = Req.of(ctx);
            Json.ok(ctx, Dtos.announcement(announcements.update(actor, Req.pathId(ctx, "id"), req.text("title"),
                    req.text("body"), Req.parseEnum(Audience.class, "audience", req.text("audience")),
                    req.text("departmentCode"))));
        });
        app.delete("/api/announcements/{id}", ctx -> {
            User actor = guard.require(ctx, Role.TEACHER, Role.ADMIN);
            announcements.delete(actor, Req.pathId(ctx, "id"));
            Json.noContent(ctx);
        });
        app.post("/api/announcements/{id}/pin", ctx -> {
            User actor = guard.require(ctx, Role.ADMIN);
            Json.ok(ctx, Dtos.announcement(announcements.pin(actor, Req.pathId(ctx, "id"),
                    Req.of(ctx).flag("pinned"))));
        });
        app.post("/api/announcements/{id}/read", ctx -> {
            User actor = guard.require(ctx);
            announcements.markRead(actor, Req.pathId(ctx, "id"));
            Json.noContent(ctx);
        });
    }
}
