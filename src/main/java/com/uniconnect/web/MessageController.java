package com.uniconnect.web;

import com.uniconnect.model.MessageThread;
import com.uniconnect.model.Role;
import com.uniconnect.model.User;
import com.uniconnect.service.AppContext;
import com.uniconnect.service.MessageService;
import com.uniconnect.service.UserService;
import io.javalin.Javalin;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Academic inquiries between a student and a teacher. */
public final class MessageController {
    private final MessageService messages;
    private final UserService users;
    private final AuthMiddleware guard;

    /**
     * Creates the controller.
     *
     * @param context the wired application
     * @param guard   the session middleware
     */
    public MessageController(AppContext context, AuthMiddleware guard) {
        this.messages = context.messages();
        this.users = context.users();
        this.guard = guard;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        app.post("/api/messages", ctx -> {
            User actor = guard.require(ctx, Role.STUDENT);
            Req req = Req.of(ctx);
            MessageThread thread = messages.startThread(actor, req.number("teacherId"), req.text("subject"),
                    req.text("body"));
            Json.created(ctx, Dtos.thread(thread, actor.getId(), this::nameOf, false));
        });
        app.get("/api/messages", ctx -> {
            User actor = guard.require(ctx, Role.STUDENT, Role.TEACHER);
            List<Map<String, Object>> list = new ArrayList<>();
            for (MessageThread thread : messages.list(actor)) {
                list.add(Dtos.thread(thread, actor.getId(), this::nameOf, true));
            }
            Json.ok(ctx, list);
        });
        app.get("/api/messages/{id}", ctx -> {
            User actor = guard.require(ctx, Role.STUDENT, Role.TEACHER);
            MessageThread thread = messages.open(actor, Req.pathId(ctx, "id"));
            Json.ok(ctx, Dtos.thread(thread, actor.getId(), this::nameOf, false));
        });
        app.post("/api/messages/{id}/reply", ctx -> {
            User actor = guard.require(ctx, Role.STUDENT, Role.TEACHER);
            MessageThread thread = messages.reply(actor, Req.pathId(ctx, "id"), Req.of(ctx).text("body"));
            Json.created(ctx, Dtos.thread(thread, actor.getId(), this::nameOf, false));
        });
    }

    private String nameOf(long userId) {
        return users.require(userId).getName();
    }
}
