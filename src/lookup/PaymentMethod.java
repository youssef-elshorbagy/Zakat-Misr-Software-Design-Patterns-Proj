package lookup;

/** Lookup enum (diagram) - how a donation is paid. Each value is routed to its own ADAPTER (see payment/*). */
public enum PaymentMethod {
    ONLINE("Online (card)"), CHEQUE("Bank cheque"), IN_KIND("In-kind (goods)");

    private final String label;
    PaymentMethod(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
