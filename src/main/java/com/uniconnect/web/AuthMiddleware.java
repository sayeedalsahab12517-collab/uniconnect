package com.uniconnect.web;

import com.uniconnect.exception.UnauthenticatedException;
import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.model.Role;
import com.uniconnect.model.User;
import com.uniconnect.service.AuthService;
import com.uniconnect.util.Constants;
import io.javalin.http.Context;
import java.util.Arrays;
import java.util.Optional;

/**
 * Session and role checks. Every protected endpoint starts with {@link #require}, so authorization
 * is enforced on the server and not only hidden in the UI.
 */
public final class AuthMiddleware {
    private static final String USER_ATTRIBUTE = "uc.user";
    private final AuthService auth;

    /**
     * Creates the middleware.
     *
     * @param auth the authentication service
     */
    public AuthMiddleware(AuthService auth) {
        this.auth = auth;
    }

    /**
     * Requires a signed-in user whose role is one of the allowed roles.
     *
     * @param ctx     the request context
     * @param allowed the roles that may use the endpoint (none listed means any signed-in user)
     * @return the signed-in user
     * @throws UnauthenticatedException when nobody is signed in
     * @throws UnauthorizedActionException when the role is not allowed
     */
    public User require(Context ctx, Role... allowed) {
        User user = current(ctx).orElseThrow(UnauthenticatedException::new);
        if (allowed.length > 0 && !Arrays.asList(allowed).contains(user.getRole())) {
            throw new UnauthorizedActionException("Your role is not allowed to do this.");
        }
        return user;
    }

    /**
     * Finds the signed-in user from the session cookie (cached for the request).
     *
     * @param ctx the request context
     * @return the user, if the session is valid
     */
    public Optional<User> current(Context ctx) {
        User cached = ctx.attribute(USER_ATTRIBUTE);
        if (cached != null) {
            return Optional.of(cached);
        }
        String token = ctx.cookie(Constants.SESSION_COOKIE_NAME);
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        Optional<User> user = auth.authenticate(token);
        user.ifPresent(found -> ctx.attribute(USER_ATTRIBUTE, found));
        return user;
    }

    /**
     * Returns the raw session token of the request, if any.
     *
     * @param ctx the request context
     * @return the token or null
     */
    public String token(Context ctx) {
        return ctx.cookie(Constants.SESSION_COOKIE_NAME);
    }

    /**
     * Writes the session cookie: HttpOnly, SameSite=Lax, and Secure behind an https proxy.
     *
     * @param ctx   the request context
     * @param token the session token
     */
    public void setSessionCookie(Context ctx, String token) {
        long seconds = Constants.SESSION_LIFETIME.toSeconds();
        ctx.header("Set-Cookie", cookieText(ctx, token, seconds));
    }

    /**
     * Expires the session cookie in the browser.
     *
     * @param ctx the request context
     */
    public void clearSessionCookie(Context ctx) {
        ctx.header("Set-Cookie", cookieText(ctx, "", 0));
    }

    private String cookieText(Context ctx, String value, long maxAgeSeconds) {
        boolean https = "https".equalsIgnoreCase(ctx.header("X-Forwarded-Proto")) || ctx.scheme().equals("https");
        return Constants.SESSION_COOKIE_NAME + "=" + value + "; Path=/; Max-Age=" + maxAgeSeconds
                + "; HttpOnly; SameSite=Lax" + (https ? "; Secure" : "");
    }
}
