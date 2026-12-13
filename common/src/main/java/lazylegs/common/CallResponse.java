package lazylegs.common;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Απάντηση του κεντρικού στην κλήση: ποιος ανελκυστήρας ανατέθηκε. Απάντηση του POST /api/calls.
 * JSON: { "assignedElevator": "C" }
 *
 * @param assignedElevator το γράμμα του ανελκυστήρα (A–T)
 */
public record CallResponse(
        @JsonProperty(required = true) String assignedElevator) {

    /** Έλεγχος ότι το γράμμα του ανελκυστήρα είναι έγκυρο. */
    public CallResponse {
        ElevatorIds.require(assignedElevator);
    }
}
