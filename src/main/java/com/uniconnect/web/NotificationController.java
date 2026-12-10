package com.uniconnect.web;

import com.uniconnect.model.Notification;
import com.uniconnect.model.User;
import com.uniconnect.service.AppContext;
import com.uniconnect.service.NotificationService;
import io.javalin.Javalin;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The signed-in user's notifications. */
public final class NotificationController {
    private final NotificationService notifications;
    private final AuthMiddleware guard;

    /**
     * Creates the controller.
     *
     * @param context the wired application
     * @param guard   the session middleware
     */
    public NotificationController(AppContext context, AuthMiddleware guard) {
        this.notifications = context.notifications();
        this.guard = guard;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        app.get("/api/notifications", ctx -> {
            User actor = guard.require(ctx);
            List<Map<String, Object>> items = new ArrayList<>();
            for (Notification notification : notifications.list(actor)) {
                items.add(Dtos.notification(notification));
            }
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("unread", notifications.unreadCount(actor));
            body.put("items", items);
            Json.ok(ctx, body);
        });
        app.post("/api/notifications/read-all", ctx -> {
            notifications.markAllRead(guard.require(ctx));
            Json.noContent(ctx);
        });
        app.post("/api/notifications/{id}/read", ctx -> {
            notifications.markRead(guard.require(ctx), Req.pathId(ctx, "id"));
            Json.noContent(ctx);
        });
    }
}
