package lazylegs.evaluation;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Results of one scenario with one dispatch strategy. Times are in seconds. */
public record EvaluationReport(
        String scenario,
        String strategy,
        int requests,
        int accepted,
        int rejected,
        int completed,
        double avgWaitSeconds,
        double p95WaitSeconds,
        double maxWaitSeconds,
        double avgRideSeconds,
        double avgTotalSeconds,
        double p95TotalSeconds,
        double durationSeconds,
        double passengersPerMinute,
        int totalStops,
        int floorsTravelled,
        Map<String, Integer> passengersPerElevator,
        boolean elevatorParamsApplied,
        int failedSamples) {

    /** true if every request was served, so the averages cover all passengers. */
    public boolean allServed() {
        return completed == requests;
    }

    /** Text shown on the command line. */
    public String format() {
        String text = String.format(Locale.ROOT, """

                === Results: %s (%s) ===
                Requests: %d | accepted: %d | rejected: %d | completed: %d
                Waiting time     avg %.2f s | p95 %.2f s | max %.2f s
                Ride time        avg %.2f s
                Time to arrival  avg %.2f s | p95 %.2f s
                Duration %.1f s | throughput %.1f passengers/min
                Stops %d | floors travelled %d | per elevator %s""",
                scenario, strategy, requests, accepted, rejected, completed,
                avgWaitSeconds, p95WaitSeconds, maxWaitSeconds, avgRideSeconds,
                avgTotalSeconds, p95TotalSeconds, durationSeconds, passengersPerMinute,
                totalStops, floorsTravelled, passengersPerElevator);
        if (!allServed()) {
            text += "\nWARNING: not every request was served; the averages are not comparable.";
        }
        if (failedSamples > 0) {
            text += "\nWARNING: " + failedSamples + " status requests failed.";
        }
        return text;
    }

    /** Comparison of several runs. */
    public static String table(List<EvaluationReport> reports) {
        StringBuilder text = new StringBuilder(String.format("%n%-16s %-22s %10s %9s %9s %9s %6s %7s%n",
                "scenario", "strategy", "completed", "wait", "p95 wait", "arrival", "stops", "floors"));
        for (EvaluationReport r : reports) {
            text.append(String.format(Locale.ROOT, "%-16s %-22s %10s %9.2f %9.2f %9.2f %6d %7d%n",
                    r.scenario, r.strategy, r.completed + "/" + r.requests, r.avgWaitSeconds,
                    r.p95WaitSeconds, r.avgTotalSeconds, r.totalStops, r.floorsTravelled));
        }
        return text.toString();
    }
}
