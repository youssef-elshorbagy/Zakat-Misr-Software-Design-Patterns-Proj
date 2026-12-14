package lookup;

/** Lookup enum (diagram) - category of a beneficiary need. */
public enum NeedCategory {
    FOOD("Food"), MEDICAL("Medical"), EDUCATION("Education"), HOUSING("Housing"), CLOTHING("Clothing"), OTHER("Other");

    private final String label;
    NeedCategory(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
