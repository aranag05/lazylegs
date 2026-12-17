package lazylegs.evaluation;

import lazylegs.common.ElevatorParams;
import lazylegs.common.Scenario;
/*
Sends the selected scenario to Central system
*/
public class ScenarioRunner {

    private final Scenario scenario;

    public ScenarioRunner(Scenario scenario) {
        this.scenario = scenario;
    }

    public void run() {

        // Prints scenario name
        System.out.println("Scenario: " + scenario.name());

        // Loads the parameters of the elevator
        ElevatorParams params = scenario.elevatorParams();
        
        // Prints the capacity of the elevators
        System.out.println("Capacity: " + params.capacity());

    }

}
