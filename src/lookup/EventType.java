package lookup;

/** Lookup enum (diagram) - kind of charity event. */
public enum EventType {
    FUNDRAISER("Fundraiser"), WORKSHOP("Workshop"), AWARENESS("Awareness"), DISTRIBUTION("Distribution");

    private final String label;
    EventType(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
