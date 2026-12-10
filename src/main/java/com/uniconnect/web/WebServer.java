package com.uniconnect.web;

import com.uniconnect.service.AppContext;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import java.util.LinkedHashMap;
import java.util.Map;

/** Builds and starts the Javalin server: static files, security headers, error mapping and the controllers. */
public final class WebServer {
    private static final String LONG_CACHE = "public, max-age=31536000, immutable";
    private static final String NO_CACHE = "no-cache";

    private WebServer() {
    }

    /**
     * Starts the server and returns immediately after it is listening.
     *
     * @param context the wired application
     * @param port    the TCP port
     */
    public static void start(AppContext context, int port) {
        Javalin app = Javalin.create(config -> {
            config.showJavalinBanner = false;
            addStatic(config, "/css", LONG_CACHE);
            addStatic(config, "/js", LONG_CACHE);
            addStatic(config, "/assets", LONG_CACHE);
            addStatic(config, "/", NO_CACHE);
        });
        app.after(SecurityHeaders::apply);
        ErrorMapper.register(app);

        AuthMiddleware guard = new AuthMiddleware(context.auth());
        new SystemController(context.getConfig()).register(app);
        new AuthController(context, guard).register(app);
        new DashboardController(context, guard).register(app);
        new DirectoryController(context, guard).register(app);
        new ScheduleController(context, guard).register(app);
        new AppointmentController(context, guard).register(app);
        new MessageController(context, guard).register(app);
        new AnnouncementController(context, guard).register(app);
        new NotificationController(context, guard).register(app);
        new AdminController(context, guard).register(app);

        Runtime.getRuntime().addShutdownHook(new Thread(app::stop));
        app.start(port);
    }

    private static void addStatic(io.javalin.config.JavalinConfig config, String hostedPath, String cacheControl) {
        config.staticFiles.add(files -> {
            files.hostedPath = hostedPath;
            files.directory = "/public" + ("/".equals(hostedPath) ? "" : hostedPath);
            files.location = Location.CLASSPATH;
            Map<String, String> headers = new LinkedHashMap<>(SecurityHeaders.asMap());
            headers.put("Cache-Control", cacheControl);
            files.headers = headers;
        });
    }
}
