package lazylegs.common;

/*
Παράμετροι λειτουργίας ανελκυστήρα. Σώμα του PUT /api/params του ανελκυστήρα
(επέκταση της ομάδας LazyLegs για τα σενάρια αξιολόγησης, όχι μέρος των κοινών διεπαφών).

@param secondsPerFloor δευτερόλεπτα ανά όροφο
@param doorOpenSeconds How long the doors stay open (in seconds)
@param capacity        Maximum passenger capacity
*/
public record ElevatorParams(
    Double secondsPerFloor,
    Double doorOpenSeconds,
    Integer capacity) {
}
