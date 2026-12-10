package lazylegs.common;

/** Σφάλμα από κλήση REST προς άλλο υποσύστημα: κωδικός HTTP και, αν υπάρχει, το ApiError. */
public class RestException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final transient ApiError error;

    /**
     * @param status κωδικός HTTP (0 αν δεν απάντησε καθόλου)
     * @param error  το σώμα σφάλματος, αν υπάρχει
     * @param message περιγραφή
     */
    public RestException(int status, ApiError error, String message) {
        super(message);
        this.status = status;
        this.error = error;
    }

    /** Ο κωδικός HTTP, ή 0 αν το άλλο υποσύστημα δεν απάντησε. */
    public int status() {
        return status;
    }

    /** Το σφάλμα όπως το έστειλε το άλλο υποσύστημα, ή null. */
    public ApiError error() {
        return error;
    }
}
