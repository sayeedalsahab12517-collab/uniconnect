package com.uniconnect.web;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.javalin.http.Context;

/** Tiny helper that writes Gson JSON to the response. Controllers never touch Gson directly. */
public final class Json {
    private static final Gson GSON = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();

    private Json() {
    }

    /**
     * Converts a value to a JSON string.
     *
     * @param value any Gson-serialisable value
     * @return the JSON text
     */
    public static String toJson(Object value) {
        return GSON.toJson(value);
    }

    /**
     * Writes a JSON response with the given status.
     *
     * @param ctx    the request context
     * @param status the HTTP status code
     * @param value  the body value
     */
    public static void send(Context ctx, int status, Object value) {
        ctx.status(status);
        ctx.contentType("application/json; charset=utf-8");
        ctx.result(GSON.toJson(value));
    }

    /**
     * Writes a 200 JSON response.
     *
     * @param ctx   the request context
     * @param value the body value
     */
    public static void ok(Context ctx, Object value) {
        send(ctx, 200, value);
    }

    /**
     * Writes a 201 JSON response.
     *
     * @param ctx   the request context
     * @param value the body value
     */
    public static void created(Context ctx, Object value) {
        send(ctx, 201, value);
    }

    /**
     * Writes an empty 204 response.
     *
     * @param ctx the request context
     */
    public static void noContent(Context ctx) {
        ctx.status(204);
        ctx.result("");
    }
}
