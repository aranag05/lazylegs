package lazylegs.central;

import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;
import lazylegs.common.ElevatorDirection;
import lazylegs.common.ElevatorState;

/**
 * Εκτιμήσεις διαδρομής από την κατάσταση ενός ανελκυστήρα, σε «ορόφους».
 * Ακολουθούν τον αλγόριθμο LOOK του ανελκυστήρα: συνεχίζει στην ίδια κατεύθυνση
 * ως την πιο απομακρυσμένη στάση και μετά γυρίζει.
 */
final class TravelEstimate {

    private TravelEstimate() {
    }

    /** Πόσους ορόφους θα διανύσει ο ανελκυστήρας μέχρι να φτάσει στον όροφο target. */
    static int floorsToReach(CommandResponse s, int target) {
        int floor = s.currentFloor();
        if (!isMoving(s) || isAhead(s.direction(), floor, target)) {
            return Math.abs(target - floor);
        }
        int turn = turningFloor(s);
        return Math.abs(turn - floor) + Math.abs(turn - target);
    }

    /** Πόσες ήδη προγραμματισμένες στάσεις θα κάνει πριν φτάσει στον όροφο target. */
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

    /** Πόσες προγραμματισμένες στάσεις βρίσκονται αυστηρά ανάμεσα στους ορόφους a και b. */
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

    /**
     * Πόσες νέες στάσεις (0, 1 ή 2) προσθέτει το αίτημα στον ανελκυστήρα. Ο όροφος όπου
     * στέκεται ήδη με ανοιχτές πόρτες δεν μετρά ως νέα στάση: ο επιβάτης απλώς μπαίνει.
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

    /** true αν ο ανελκυστήρας έχει επιβάτες ή στάσεις, δηλαδή αν κάποιος θα καθυστερήσει. */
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
