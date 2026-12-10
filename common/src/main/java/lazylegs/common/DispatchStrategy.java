package lazylegs.common;

/** Στρατηγική ανάθεσης του κεντρικού συστήματος. */
public enum DispatchStrategy {
    /** Ο πιο κοντινός ανελκυστήρας (κλασικός τρόπος). */
    NEAREST_CAR,
    /** Ομαδοποίηση επιβατών με κοινό προορισμό (destination dispatch). */
    GROUP_BY_DESTINATION
}
