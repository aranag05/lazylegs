package lazylegs.central;

import java.util.List;
import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;

/**
 * Αλγόριθμος ανάθεσης (μοτίβο Strategy): αποφασίζει ποιος ανελκυστήρας εξυπηρετεί κάθε αίτημα.
 * Το {@link CentralControl} δεν αλλάζει όταν αλλάζει ο αλγόριθμος.
 */
public interface Dispatcher {

    /**
     * Επιστρέφει το γράμμα του ανελκυστήρα που θα εξυπηρετήσει το αίτημα.
     *
     * @param request   το αίτημα του επιβάτη
     * @param elevators η τρέχουσα κατάσταση κάθε υποψήφιου ανελκυστήρα (τουλάχιστον ένας)
     */
    String assign(CallRequest request, List<CommandResponse> elevators);
}
