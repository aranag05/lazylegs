package lazylegs;

import java.util.ArrayList;
import java.util.List;

// Controls a single elevator's movement, stops, and state
public class ElevatorController {
    private final Elevator elevator;
    private final int capacity = 8;
    private int passengers = 0;
    private boolean inMaintenance = false;
    private final List<Integer> nextStops = new ArrayList<>();

    public ElevatorController(Elevator elevator) {
        this.elevator = elevator;
    }

    // Adds a floor to the elevator's stop list
    public synchronized void requestFloor(int floor) {
        if (floor < elevator.getMinFloor() || floor > elevator.getMaxFloor()) {
            throw new IllegalArgumentException("Floor out of range: " + floor);
        }
        if (!nextStops.contains(floor) && floor != elevator.getCurrentFloor()) {
            nextStops.add(floor);
        }
        if (!nextStops.isEmpty()) {
            elevator.setDestinationFloor(nextStops.get(0));
        }
    }

    // Returns direction per OpenAPI spec: "UP", "DOWN", or "NONE"
    public synchronized String getDirection() {
        if (nextStops.isEmpty() && elevator.isIdle()) {
            return "NONE";
        }
        int target = nextStops.isEmpty() ? elevator.getDestinationFloor() : nextStops.get(0);
        if (elevator.getCurrentFloor() < target) {
            return "UP";
        } else if (elevator.getCurrentFloor() > target) {
            return "DOWN";
        } else {
            return "NONE";
        }
    }

    // Returns state per OpenAPI spec: "IDLE", "MOVING", "DOORS_OPEN", or "MAINTENANCE"
    public synchronized String getState() {
        if (inMaintenance) {
            return "MAINTENANCE";
        }
        if (!nextStops.isEmpty() || !elevator.isIdle()) {
            return "MOVING";
        }
        return "IDLE";
    }

    // Called when Central sends POST /api/commands
    public synchronized String acceptCommand(int pickupFloor, int destinationFloor) {
        if (pickupFloor == destinationFloor
                || pickupFloor < elevator.getMinFloor() || pickupFloor > elevator.getMaxFloor()
                || destinationFloor < elevator.getMinFloor() || destinationFloor > elevator.getMaxFloor()) {
            throw new IllegalArgumentException("Invalid floors");
        }
        if (inMaintenance || passengers >= capacity) {
            throw new IllegalStateException("Elevator is full or in maintenance");
        }

        passengers++;
        requestFloor(pickupFloor);
        requestFloor(destinationFloor);
        return getStatusJson();
    }

    // Builds the CommandResponse JSON string for GET /api/status
    public synchronized String getStatusJson() {
        return "{"
                + "\"elevatorId\": \"" + elevator.getId() + "\", "
                + "\"elevatorState\": \"" + getState() + "\", "
                + "\"currentFloor\": " + elevator.getCurrentFloor() + ", "
                + "\"nextStops\": " + nextStops.toString() + ", "
                + "\"passengers\": " + passengers + ", "
                + "\"capacity\": " + capacity + ", "
                + "\"direction\": \"" + getDirection() + "\""
                + "}";
    }

    // Moves the elevator one floor toward its next stop
    public synchronized void move() {
        if (elevator.isIdle() && nextStops.isEmpty()) {
            return;
        }
        elevator.moveOneFloor();
        if (!nextStops.isEmpty() && elevator.getCurrentFloor() == nextStops.get(0)) {
            nextStops.remove(0);
            if (!nextStops.isEmpty()) {
                elevator.setDestinationFloor(nextStops.get(0));
            }
        }
    }

    public Elevator getElevator() {
        return elevator;
    }

    public boolean isIdle() {
        return elevator.isIdle();
    }
}