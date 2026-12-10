# Javalin API surface used (please review when upgrading Javalin)

The web layer deliberately uses a very small part of Javalin 6.3. If a Javalin upgrade breaks compilation, this is the
complete list of calls to check. All of them live in `src/main/java/com/uniconnect/web/`.

| Call | Where |
|---|---|
| `Javalin.create(config -> ...)`, `app.start(port)`, `app.stop()` | `WebServer` |
| `config.showJavalinBanner = false` | `WebServer` |
| `config.staticFiles.add(files -> { hostedPath; directory; location = Location.CLASSPATH; headers })` | `WebServer` (four mounts: `/css`, `/js`, `/assets` with a one-year immutable cache, `/` with `no-cache`; all carry the security headers) |
| `app.after(handler)` | `WebServer` (adds security headers and `Cache-Control: no-store` for `/api/**`) |
| `app.get/post/put/delete("/path/{param}", ctx -> ...)` | every controller |
| `app.exception(Type.class, (e, ctx) -> ...)`, `app.error(404, ctx -> ...)` | `ErrorMapper` |
| `ctx.body()`, `ctx.pathParam(..)`, `ctx.queryParam(..)`, `ctx.ip()`, `ctx.path()`, `ctx.scheme()`, `ctx.method()` | `Req`, controllers, `ErrorMapper` |
| `ctx.header(name)`, `ctx.header(name, value)`, `ctx.cookie(name)` | `AuthMiddleware`, `SecurityHeaders` |
| `ctx.status(int)`, `ctx.contentType(..)`, `ctx.result(String)` | `Json`, `AppointmentController` |
| `ctx.attribute(key)`, `ctx.attribute(key, value)` | `AuthMiddleware` |
| `ctx.res().getContentType()` | `ErrorMapper` (404 for unknown `/api` paths) |

Choices made to stay on safe ground:

* JSON is written and read with Gson directly (`Json`, `Req`), so Javalin's own `JsonMapper` (Jackson by default) is never used.
* The session cookie is written as a plain `Set-Cookie` header, so the `io.javalin.http.Cookie` constructor is not needed.
* Path parameters use the `{name}` syntax of Javalin 6.
