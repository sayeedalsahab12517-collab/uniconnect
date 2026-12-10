package com.uniconnect;

import com.uniconnect.demo.ConsoleDemo;
import com.uniconnect.service.AppConfig;
import com.uniconnect.service.AppContext;
import com.uniconnect.web.WebServer;
import java.util.Arrays;
import java.util.logging.Logger;

/**
 * Entry point. Without arguments the web server starts; with {@code --demo} the console walkthrough runs.
 */
public final class App {
    private static final Logger LOG = Logger.getLogger(App.class.getName());
    private static final int DEFAULT_PORT = 8080;

    private App() {
    }

    /**
     * Starts UniConnect.
     *
     * @param args {@code --demo} for the console walkthrough, nothing for the web server
     */
    public static void main(String[] args) {
        if (Arrays.asList(args).contains("--demo")) {
            runDemo();
            return;
        }
        int port = readPort();
        AppContext context = new AppContext(AppConfig.fromEnvironment());
        context.startBackgroundJobs();
        Runtime.getRuntime().addShutdownHook(new Thread(context::close));
        LOG.info("Starting UniConnect on port " + port);
        WebServer.start(context, port);
    }

    private static void runDemo() {
        try {
            ConsoleDemo.run();
        } catch (RuntimeException e) {
            LOG.severe("Demo failed: " + e.getMessage());
            System.exit(1);
        }
    }

    private static int readPort() {
        String text = System.getenv("PORT");
        if (text == null || text.isBlank()) {
            return DEFAULT_PORT;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            LOG.warning("PORT is not a number, using " + DEFAULT_PORT);
            return DEFAULT_PORT;
        }
    }
}
