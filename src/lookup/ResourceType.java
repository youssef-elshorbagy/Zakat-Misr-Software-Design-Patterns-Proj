package lookup;

/** Lookup enum (diagram) - what an aid distribution hands over (money or goods). */
public enum ResourceType {
    CASH("Cash"), GOODS("Goods");

    private final String label;
    ResourceType(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
