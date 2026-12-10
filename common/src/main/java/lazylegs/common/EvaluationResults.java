package lazylegs.common;

/**
 * Αποτελέσματα αξιολόγησης. Απάντηση του GET /eval/results.
 *
 * @param scenario          το όνομα του σεναρίου
 * @param requestsCompleted πόσα αιτήματα ολοκληρώθηκαν
 * @param avgWaitSeconds    μέσος χρόνος αναμονής
 * @param maxWaitSeconds    μέγιστος χρόνος αναμονής
 * @param avgTravelSeconds  μέσος χρόνος διαδρομής
 * @param totalStops        συνολικές στάσεις
 */
public record EvaluationResults(String scenario, int requestsCompleted, double avgWaitSeconds,
                                double maxWaitSeconds, double avgTravelSeconds, int totalStops) {
}
