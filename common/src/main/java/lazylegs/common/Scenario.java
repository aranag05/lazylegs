package lazylegs.common;

import java.util.List;

/**
 * Represents a complete test scenario loaded from a JSON file.
 *
 * It contains the elevator configuration and the list of
 * passenger requests that will be sent to Central.
 */
public record Scenario(
    String name,
    ElevatorParams elevatorParams,
    List<Passenger> passengers
) {
}
