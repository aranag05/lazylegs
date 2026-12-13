package lazylegs.common;

import io.javalin.Javalin;
import io.javalin.http.Context;

/**
 * Βοηθήματα για τους REST servers των υποσυστημάτων (Javalin).
 */
public final class Web {

    private Web() {
    }

    /**
     * Νέος server με κοινό χειρισμό σφαλμάτων: κάθε λάθος επιστρέφεται ως ApiError, με τους
     * κωδικούς των κοινών διεπαφών: 400 λάθος αίτημα, 409 ο ανελκυστήρας αρνείται την εντολή,
     * 502 άλλος server απάντησε με σφάλμα, 503 άλλος server δεν απαντά ή δεν υπάρχει διαθέσιμος ανελκυστήρας.
     */
    public static Javalin server() {
        Javalin app = Javalin.create();
        app.exception(IllegalArgumentException.class, (e, ctx) ->
                json(ctx, 400, new ApiError("BAD_REQUEST", e.getMessage())));
        app.exception(NotFoundException.class, (e, ctx) ->
                json(ctx, 404, new ApiError("NOT_FOUND", e.getMessage())));
        app.exception(ConflictException.class, (e, ctx) ->
                json(ctx, 409, new ApiError("CONFLICT", e.getMessage())));
        app.exception(UnavailableException.class, (e, ctx) ->
                json(ctx, 503, new ApiError("UNAVAILABLE", e.getMessage())));
        app.exception(RestException.class, (e, ctx) -> {
            if (e.status() == 0) {
                json(ctx, 503, new ApiError("UNAVAILABLE", e.getMessage()));
            } else {
                json(ctx, 502, new ApiError("BAD_GATEWAY", e.getMessage()));
            }
        });
        return app;
    }

    /** Απαντά με κωδικό HTTP και σώμα JSON. */
    public static void json(Context ctx, int status, Object body) {
        ctx.status(status).contentType("application/json").result(Json.write(body));
    }

    /** Απαντά με κωδικό HTTP χωρίς σώμα (π.χ. 204). */
    public static void empty(Context ctx, int status) {
        ctx.status(status);
    }

    /** Διαβάζει το σώμα JSON του αιτήματος ως type. */
    public static <T> T body(Context ctx, Class<T> type) {
        return Json.read(ctx.body(), type);
    }

    /** Σφάλμα 404: δεν βρέθηκε κάτι. */
    public static class NotFoundException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /** @param message τι δεν βρέθηκε */
        public NotFoundException(String message) {
            super(message);
        }
    }

    /** Σφάλμα 409: η εντολή απορρίπτεται (π.χ. ο ανελκυστήρας είναι γεμάτος). */
    public static class ConflictException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /** @param message γιατί απορρίφθηκε */
        public ConflictException(String message) {
            super(message);
        }
    }

    /** Σφάλμα 503: δεν υπάρχει διαθέσιμος ανελκυστήρας. */
    public static class UnavailableException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /** @param message τι δεν είναι διαθέσιμο */
        public UnavailableException(String message) {
            super(message);
        }
    }
}
