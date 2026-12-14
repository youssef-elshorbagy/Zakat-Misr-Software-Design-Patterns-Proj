package external;

import java.util.HashMap;
import java.util.Map;

/**
 * «external» SIMULATED bank cheque-clearing system. Adapted by payment.ChequeAdapter.
 * Depositing a negative value records a reversal (refund).
 */
public class BankChequeSystem {

    private final Map<String, String> status = new HashMap<>();
    private int counter = 1;

    public String depositCheque(String chequeNo, double value) {
        String ref = "BNK-" + String.format("%05d", counter++);
        status.put(ref, value > 0 ? "CLEARED" : value < 0 ? "REVERSED" : "BOUNCED");
        System.out.println("[BANK] cheque " + chequeNo + " (" + value + " EGP) -> " + ref + " " + status.get(ref));
        return ref;
    }

    public String getStatus(String ref) {
        return status.getOrDefault(ref, "UNKNOWN");
    }
}
