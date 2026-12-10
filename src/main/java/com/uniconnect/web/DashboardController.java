package com.uniconnect.web;

import com.uniconnect.model.User;
import com.uniconnect.service.AppContext;
import com.uniconnect.service.DashboardService;
import io.javalin.Javalin;
import java.util.LinkedHashMap;
import java.util.Map;

/** The role dashboard summary and numbers. */
public final class DashboardController {
    private final DashboardService dashboard;
    private final AuthMiddleware guard;

    /**
     * Creates the controller.
     *
     * @param context the wired application
     * @param guard   the session middleware
     */
    public DashboardController(AppContext context, AuthMiddleware guard) {
        this.dashboard = context.dashboard();
        this.guard = guard;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        app.get("/api/dashboard", ctx -> {
            User actor = guard.require(ctx);
            DashboardService.Dashboard result = dashboard.forUser(actor);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("summary", result.summary());
            body.put("roleLabel", result.roleLabel());
            body.put("stats", result.stats());
            Json.ok(ctx, body);
        });
    }
}
