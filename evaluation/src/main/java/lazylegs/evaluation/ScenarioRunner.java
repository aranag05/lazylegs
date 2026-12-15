package lazylegs.evaluation;

import lazylegs.common.*;
/*
Sends the selected scenario to Central system
*/
public class ScenarioRunner {

    private final Scenario scenario;

    public ScenarioRunner(Scenario scenario) {
        this.scenario = scenario;
    }

    public void run() {

        System.out.println("Scenario: " + scenario.name());

        ElevatorParams params = scenario.elevatorParams();

        System.out.println("Capacity: " + params.capacity());

        for (Passenger p : scenario.passengers()) {

            System.out.println(
                "At " + p.atSecond() +
                "s: " + p.fromFloor() +
                " -> " + p.toFloor()
            );
        }
        
    }

}
