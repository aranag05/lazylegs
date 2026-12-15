package lazylegs.evaluation;

import java.io.File;
import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;

import lazylegs.common.Scenario;

/**
 * Responsible for loading a test scenario from a JSON file.
 *
 * It does not communicate with Central.
 * It only converts the JSON file into Java objects
 * that the Evaluation module can process.
 */
public class ScenarioLoader {

    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Reads a JSON file and converts it into a Scenario object.
     *
     * @param filePath Path to the scenario JSON file.
     * @return The scenario represented by the JSON file.
     */
    public Scenario load(String filePath) throws IOException {
        return mapper.readValue(new File(filePath), Scenario.class);
    }
}
