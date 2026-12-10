package com.uniconnect.web;

import io.javalin.http.Context;
import java.util.LinkedHashMap;
import java.util.Map;

/** The security response headers added to every answer (API and static files). */
public final class SecurityHeaders {
    private static final String CSP = "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; "
            + "font-src 'self'; connect-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; "
            + "form-action 'self'";

    private SecurityHeaders() {
    }

    /**
     * Returns the headers as a map, so they can be handed to the static-file handler too.
     *
     * @return the header names and values
     */
    public static Map<String, String> asMap() {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Security-Policy", CSP);
        headers.put("X-Content-Type-Options", "nosniff");
        headers.put("X-Frame-Options", "DENY");
        headers.put("Referrer-Policy", "strict-origin-when-cross-origin");
        headers.put("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
        return headers;
    }

    /**
     * Adds the security headers to a response.
     *
     * @param ctx the request context
     */
    public static void apply(Context ctx) {
        asMap().forEach(ctx::header);
        if (ctx.path().startsWith("/api/")) {
            ctx.header("Cache-Control", "no-store");
        }
    }
}
