package lazylegs.evaluation;

import java.io.IOException;

import lazylegs.common.Scenario;

/**
 * Entry point of the Evaluation module.
 *
 * Coordinates scenario selection, loading and execution.
 */
public class EvaluationMain {

    public static void main(String[] args) {

        try {

            // 1. Select scenario file
            String filename = ScenarioSelection.selectScenario();

            // 2. Load scenario
            ScenarioLoader loader = new ScenarioLoader();

            Scenario scenario = loader.load(filename);

            // 3. Run scenario
            ScenarioRunner runner =
                new ScenarioRunner(scenario);

            runner.run();

        } catch (IOException e) {

            System.err.println(
                "Could not load scenario: " + e.getMessage()
            );

        }
    }
}
