package lazylegs.common;

/**
 * Παράμετροι λειτουργίας ανελκυστήρα. Σώμα του PUT /api/params του ανελκυστήρα
 * (επέκταση της ομάδας LazyLegs για τα σενάρια αξιολόγησης, όχι μέρος των κοινών διεπαφών).
 *
 * @param secondsPerFloor δευτερόλεπτα ανά όροφο
 * @param doorOpenSeconds πόσο μένουν ανοιχτές οι πόρτες
 * @param capacity        μέγιστοι επιβάτες
 */
public record ElevatorParams(Double secondsPerFloor, Double doorOpenSeconds, Integer capacity) {
}
