package lazylegs.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ArgsTest {

    @Test
    void readsNamedValues() {
        Args args = new Args(new String[] {"--floor", "0", "--central", "http://localhost:8080"});
        assertEquals(0, args.requireInt("floor"));
        assertEquals("http://localhost:8080", args.require("central"));
        assertNull(args.get("evaluation"));
        assertEquals(7001, args.getInt("port", 7001));
    }

    @Test
    void readsNameEqualsValue() {
        Args args = new Args(new String[] {"--elevators=10", "--floors", "20"});
        assertEquals(10, args.getInt("elevators", 4));
        assertEquals(20, args.getInt("floors", 30));
    }

    @Test
    void rejectsMissingValue() {
        assertThrows(IllegalArgumentException.class, () -> new Args(new String[] {"--floor"}));
    }

    @Test
    void rejectsMissingRequired() {
        Args args = new Args(new String[] {});
        assertThrows(IllegalArgumentException.class, () -> args.require("id"));
    }

    @Test
    void rejectsNonNumber() {
        Args args = new Args(new String[] {"--floor", "ten"});
        assertThrows(IllegalArgumentException.class, () -> args.getInt("floor", 0));
    }
}
