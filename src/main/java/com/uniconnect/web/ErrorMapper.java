package com.uniconnect.web;

import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.IllegalStatusTransitionException;
import com.uniconnect.exception.InvalidLoginException;
import com.uniconnect.exception.NotFoundException;
import com.uniconnect.exception.RateLimitedException;
import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.exception.UnauthenticatedException;
import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.exception.UniConnectException;
import com.uniconnect.exception.ValidationException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The global exception handler. It maps our custom exceptions to HTTP codes and never sends a
 * stack trace to the browser.
 */
public final class ErrorMapper {
    private static final System.Logger LOG = System.getLogger(ErrorMapper.class.getName());

    private ErrorMapper() {
    }

    /**
     * Registers the handlers on the server.
     *
     * @param app the Javalin server
     */
    public static void register(Javalin app) {
        app.exception(UniConnectException.class, (e, ctx) -> handleKnown(e, ctx));
        app.exception(SlotAlreadyBookedException.class,
                (e, ctx) -> send(ctx, 409, "SLOT_TAKEN", e.getMessage(), null));
        app.exception(Exception.class, (e, ctx) -> {
            LOG.log(System.Logger.Level.ERROR, "Unexpected error on " + ctx.method() + " " + ctx.path(), e);
            send(ctx, 500, "SERVER_ERROR", "Something went wrong on our side. Please try again.", null);
        });
        app.error(404, ctx -> {
            if (ctx.path().startsWith("/api/") && ctx.res().getContentType() == null) {
                send(ctx, 404, "NOT_FOUND", "That resource does not exist.", null);
            }
        });
    }

    /**
     * Writes the standard error body.
     *
     * @param ctx     the request context
     * @param status  the HTTP status
     * @param code    the machine readable code
     * @param message the human readable message
     * @param fields  optional per-field messages
     */
    public static void send(Context ctx, int status, String code, String message, Map<String, String> fields) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code", code);
        error.put("message", message);
        error.put("fields", fields == null ? Map.of() : fields);
        Json.send(ctx, status, Map.of("error", error));
    }

    private static void handleKnown(UniConnectException e, Context ctx) {
        if (e instanceof ValidationException validation) {
            send(ctx, 400, "VALIDATION", validation.getMessage(), validation.getFieldErrors());
        } else if (e instanceof UnauthenticatedException) {
            send(ctx, 401, "UNAUTHENTICATED", e.getMessage(), null);
        } else if (e instanceof InvalidLoginException) {
            send(ctx, 401, "INVALID_LOGIN", "Incorrect email or password.", null);
        } else if (e instanceof UnauthorizedActionException) {
            send(ctx, 403, "FORBIDDEN", e.getMessage(), null);
        } else if (e instanceof NotFoundException) {
            send(ctx, 404, "NOT_FOUND", e.getMessage(), null);
        } else if (e instanceof IllegalStatusTransitionException) {
            send(ctx, 409, "ILLEGAL_TRANSITION", e.getMessage(), null);
        } else if (e instanceof ConflictException) {
            send(ctx, 409, "CONFLICT", e.getMessage(), null);
        } else if (e instanceof RateLimitedException) {
            send(ctx, 429, "RATE_LIMITED", e.getMessage(), null);
        } else {
            LOG.log(System.Logger.Level.ERROR, "Unmapped application error", e);
            send(ctx, 500, "SERVER_ERROR", "Something went wrong on our side. Please try again.", null);
        }
    }
}
