package lazylegs.common;

/**
 * Παράμετροι λειτουργίας του κεντρικού συστήματος. Σώμα του PUT /api/config
 * (επέκταση της ομάδας LazyLegs για την αξιολόγηση, όχι μέρος των κοινών διεπαφών).
 *
 * @param dispatchStrategy     η στρατηγική ανάθεσης
 * @param maxPassengersPerTrip μέγιστοι επιβάτες ανά διαδρομή
 */
public record OperationParams(DispatchStrategy dispatchStrategy, Integer maxPassengersPerTrip) {
}
