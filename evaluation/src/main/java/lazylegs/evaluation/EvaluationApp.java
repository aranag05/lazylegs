package lazylegs.evaluation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

import lazylegs.common.Args;
import lazylegs.common.DispatchStrategy;
import lazylegs.common.Json;
import lazylegs.common.OperationParams;
import lazylegs.common.RestClient;
import lazylegs.common.RestException;
import lazylegs.common.Scenario;

/**
 * Entry point of the Evaluation module: reads the parameters, runs every scenario
 * (once per dispatch strategy) and shows the results.
 */
public final class EvaluationApp {

    private static final Set<String> OPTIONS = Set.of(
            "scenario", "central", "elevator-host", "strategy", "poll-ms", "timeout", "out");

    private static final String USAGE = """
            Usage: java -jar evaluation/target/evaluation.jar [options]
              --scenario PATH      scenario file, directory or comma separated list (asked if missing)
              --central URL        central system (default http://localhost:8080)
              --elevator-host HOST computer of the elevators (default localhost)
              --strategy LIST      e.g. NEAREST_CAR,GROUP_BY_DESTINATION (default: leave central as is)
              --poll-ms N          how often the elevators are sampled (default 100)
              --timeout N          seconds to wait after the last call (default 180)
              --out FILE           also save the results as JSON""";

    private EvaluationApp() {
    }

    /** Entry point. */
    public static void main(String[] argv) {
        if (List.of(argv).contains("--help")) {
            System.out.println(USAGE);
            return;
        }
        try {
            run(argv);
        } catch (IOException | IllegalArgumentException | IllegalStateException | RestException e) {
            System.err.println("Evaluation failed: " + e.getMessage());
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void run(String[] argv) throws IOException, InterruptedException {
        Args args = new Args(argv);
        for (String arg : argv) {
            if (arg.startsWith("--") && !OPTIONS.contains(arg.substring(2).split("=", 2)[0])) {
                throw new IllegalArgumentException("Unknown option " + arg + "\n" + USAGE);
            }
        }
        String central = args.get("central", "http://localhost:8080").replaceAll("/+$", "");
        String host = args.get("elevator-host", "localhost");
        int pollMillis = args.getInt("poll-ms", 100);
        int timeoutSeconds = args.getInt("timeout", 180);
        if (pollMillis < 10 || timeoutSeconds < 1) {
            throw new IllegalArgumentException("--poll-ms must be >= 10 and --timeout >= 1");
        }
        String selection = args.get("scenario");
        if (selection == null) {
            selection = ScenarioSelection.selectScenario();
        }

        // Load everything first, so that a bad file fails before any call is sent
        ScenarioLoader loader = new ScenarioLoader();
        List<Scenario> scenarios = new ArrayList<>();
        for (Path file : scenarioFiles(selection)) {
            scenarios.add(loader.load(file.toString()));
        }
        List<DispatchStrategy> strategies = strategies(args.get("strategy"));

        List<EvaluationReport> reports = new ArrayList<>();
        RestClient client = new RestClient();
        for (Scenario scenario : scenarios) {
            for (DispatchStrategy strategy : strategies.isEmpty()
                    ? java.util.Collections.<DispatchStrategy>singletonList(null) : strategies) {
                if (strategy != null) {
                    // LazyLegs extension of central, not part of the common interfaces
                    client.put(central + "/api/config", new OperationParams(strategy, null), null);
                }
                String label = strategy == null ? "as configured" : strategy.name();
                ScenarioRunner runner = new ScenarioRunner(scenario, central, new EvaluationMetrics());
                EvaluationReport report = runner.run(label, host, pollMillis, timeoutSeconds);
                reports.add(report);
                System.out.println(report.format());
            }
        }
        if (reports.size() > 1) {
            System.out.println(EvaluationReport.table(reports));
        }
        String out = args.get("out");
        if (out != null) {
            Files.writeString(Path.of(out), Json.write(reports), StandardCharsets.UTF_8);
            System.out.println("Results saved to " + out);
        }
    }

    static List<Path> scenarioFiles(String selection) throws IOException {
        List<Path> files = new ArrayList<>();
        for (String part : selection.split(",")) {
            if (part.isBlank()) {
                continue;
            }
            Path path = Path.of(part.trim());
            if (Files.isDirectory(path)) {
                try (Stream<Path> entries = Files.list(path)) {
                    entries.filter(p -> p.toString().endsWith(".json")).sorted().forEach(files::add);
                }
            } else {
                files.add(path);
            }
        }
        if (files.isEmpty()) {
            throw new IllegalArgumentException("No scenario files in: " + selection);
        }
        return files;
    }

    static List<DispatchStrategy> strategies(String value) {
        List<DispatchStrategy> result = new ArrayList<>();
        if (value != null) {
            for (String part : value.split(",")) {
                result.add(DispatchStrategy.valueOf(part.trim().toUpperCase(Locale.ROOT)));
            }
        }
        return result;
    }
}
