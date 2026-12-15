package lazylegs.common;
/**
 * Represents a passenger request included in a test scenario.
 *
 * The Evaluation module reads these requests from the JSON file
 * and sends them to Central at the appropriate simulation time.
 *
 * @param atSecond  Simulation time when the passenger makes the request.
 * @param fromFloor Floor where the passenger is waiting.
 * @param toFloor   Destination floor requested by the passenger.
 */
public record Passenger(
    Double atSecond,
    Integer fromFloor,
    Integer toFloor
) {    
}
