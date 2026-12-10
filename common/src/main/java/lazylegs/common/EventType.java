package lazylegs.common;

/** Τύποι συμβάντων που στέλνει ο ανελκυστήρας στο σύστημα αξιολόγησης. */
public enum EventType {
    /** Έφτασε σε όροφο. */
    ARRIVED,
    /** Έφυγε από όροφο. */
    DEPARTED,
    /** Άνοιξαν οι πόρτες. */
    DOORS_OPENED,
    /** Έκλεισαν οι πόρτες. */
    DOORS_CLOSED,
    /** Μπήκε ο επιβάτης ενός αιτήματος (απαιτεί requestId). */
    PICKUP,
    /** Βγήκε ο επιβάτης ενός αιτήματος (απαιτεί requestId). */
    DROPOFF
}
