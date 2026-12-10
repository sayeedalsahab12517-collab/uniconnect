package com.uniconnect.web;

import com.uniconnect.service.AppContext;
import com.uniconnect.service.AuthService;
import io.javalin.Javalin;
import java.util.LinkedHashMap;
import java.util.Map;

/** Register, login, logout and "who am I". Parses the request, calls AuthService, returns JSON. */
public final class AuthController {
    private final AuthService auth;
    private final AuthMiddleware guard;

    /**
     * Creates the controller.
     *
     * @param context the wired application
     * @param guard   the session middleware
     */
    public AuthController(AppContext context, AuthMiddleware guard) {
        this.auth = context.auth();
        this.guard = guard;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        app.post("/api/auth/register", ctx -> {
            Req req = Req.of(ctx);
            AuthService.LoginResult result = auth.registerStudent(req.text("name"), req.text("email"),
                    req.text("password"), req.text("studentId"), req.text("department"), req.integer("semester", 0));
            guard.setSessionCookie(ctx, result.token());
            Json.created(ctx, Map.of("user", Dtos.user(result.user())));
        });
        app.post("/api/auth/login", ctx -> {
            Req req = Req.of(ctx);
            String email = req.text("email");
            AuthService.LoginResult result = auth.login(ctx.ip() + "|" + email.toLowerCase(), email,
                    req.text("password"));
            guard.setSessionCookie(ctx, result.token());
            Json.ok(ctx, Map.of("user", Dtos.user(result.user())));
        });
        app.post("/api/auth/logout", ctx -> {
            guard.require(ctx);
            auth.logout(guard.token(ctx));
            guard.clearSessionCookie(ctx);
            Json.noContent(ctx);
        });
        app.get("/api/auth/me", ctx -> {
            // 200 with a null user (not 401) keeps the browser console clean for visitors who are not signed in
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("user", guard.current(ctx).map(Dtos::user).orElse(null));
            Json.ok(ctx, body);
        });
    }
}
