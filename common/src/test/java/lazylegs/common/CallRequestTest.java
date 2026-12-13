package lazylegs.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CallRequestTest {

    @Test
    void keepsFloors() {
        CallRequest call = new CallRequest(0, 12);
        assertEquals(0, call.fromFloor());
        assertEquals(12, call.toFloor());
        assertTrue(call.isGoingUp());
    }

    @Test
    void goingDown() {
        assertFalse(new CallRequest(12, 0).isGoingUp());
    }

    @Test
    void rejectsSameFloor() {
        assertThrows(IllegalArgumentException.class, () -> new CallRequest(5, 5));
        assertThrows(IllegalArgumentException.class, () -> new CommandRequest(5, 5));
    }

    @Test
    void rejectsBasement() {
        assertThrows(IllegalArgumentException.class, () -> new CallRequest(-1, 3));
        assertThrows(IllegalArgumentException.class, () -> new CommandRequest(3, -1));
    }
}
