package lazylegs.central;

import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;
import lazylegs.common.ElevatorDirection;
import lazylegs.common.ElevatorState;

/*
Estimations of travel distance from elevator state, counted in floors
Follows LOOK algorithm from elevator: continues in the same direction
towards the furthest floor and then returns 
*/
final class TravelEstimate {

    private TravelEstimate() {
    }

    /* 
    Total number of floors the elevator will go through before reaching
    target floor
    */
    static int floorsToReach(CommandResponse s, int target) {
        int floor = s.currentFloor();
        if (!isMoving(s) || isAhead(s.direction(), floor, target)) {
            return Math.abs(target - floor);
        }
        int turn = turningFloor(s);
        return Math.abs(turn - floor) + Math.abs(turn - target);
    }

    /*
    Total number of programmed stops before reaching target floor
    */
    static int stopsBefore(CommandResponse s, int target) {
        int floor = s.currentFloor();
        if (!isMoving(s) || isAhead(s.direction(), floor, target)) {
            return stopsBetween(s, floor, target);
        }
        int count = 0;
        for (int stop : s.nextStops()) {
            boolean beyondFloor = isAhead(s.direction(), floor, stop) && stop != floor;
            boolean onWayBack = stop != target && Math.min(target, floor) < stop
                    && stop < Math.max(target, floor);
            if (beyondFloor || onWayBack) {
                count++;
            }
        }
        return count;
    }

    /*
    Total number of programmed stops between floors a and b
    */
    static int stopsBetween(CommandResponse s, int a, int b) {
        int low = Math.min(a, b);
        int high = Math.max(a, b);
        int count = 0;
        for (int stop : s.nextStops()) {
            if (stop > low && stop < high) {
                count++;
            }
        }
        return count;
    }

    /*
    Number of new stops (0, 1 ή 2) added to the elevator by the request 
    The curent floor of the elevator is not considered as a new stop:
    The passenger just gets inside 
    */
    static int newStops(CommandResponse s, CallRequest r) {
        int count = 0;
        boolean boardingNow = s.currentFloor() == r.fromFloor() && s.elevatorState() == ElevatorState.DOORS_OPEN;
        if (!boardingNow && !s.nextStops().contains(r.fromFloor())) {
            count++;
        }
        if (!s.nextStops().contains(r.toFloor())) {
            count++;
        }
        return count;
    }

    /*
    true if the elevator has passengers or has stops
    true if someone is late
    */
    static boolean isBusy(CommandResponse s) {
        return s.passengers() > 0 || !s.nextStops().isEmpty();
    }

    private static boolean isMoving(CommandResponse s) {
        return s.direction() != ElevatorDirection.NONE && !s.nextStops().isEmpty();
    }

    private static boolean isAhead(ElevatorDirection direction, int floor, int target) {
        return direction == ElevatorDirection.UP ? target >= floor : target <= floor;
    }

    private static int turningFloor(CommandResponse s) {
        int turn = s.currentFloor();
        for (int stop : s.nextStops()) {
            turn = s.direction() == ElevatorDirection.UP ? Math.max(turn, stop) : Math.min(turn, stop);
        }
        return turn;
    }
}
