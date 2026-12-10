package com.uniconnect.web;

import com.uniconnect.service.AppConfig;
import io.javalin.Javalin;
import java.util.List;
import java.util.Map;

/** Public endpoints: health check and the small public configuration of the login page. */
public final class SystemController {
    private final AppConfig config;

    /**
     * Creates the controller.
     *
     * @param config the application configuration
     */
    public SystemController(AppConfig config) {
        this.config = config;
    }

    /**
     * Registers the routes.
     *
     * @param app the Javalin server
     */
    public void register(Javalin app) {
        app.get("/api/health", ctx -> Json.ok(ctx, Map.of("status", "UP")));
        app.get("/api/config", ctx -> Json.ok(ctx, Map.of(
                "showDemoCredentials", config.showDemoCredentials(),
                "demoCredentials", config.showDemoCredentials() ? demoCredentials() : List.of())));
    }

    private static List<Map<String, String>> demoCredentials() {
        return List.of(
                Map.of("role", "STUDENT", "email", "student1@uniconnect.edu", "password", "Demo@1234"),
                Map.of("role", "TEACHER", "email", "teacher1@uniconnect.edu", "password", "Demo@1234"),
                Map.of("role", "ADMIN", "email", "admin@uniconnect.edu", "password", "Demo@1234"));
    }
}
