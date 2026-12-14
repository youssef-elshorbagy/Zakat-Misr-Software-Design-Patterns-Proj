package external;

import java.util.HashMap;
import java.util.Map;

/**
 * «external» SIMULATED third-party payment API (not our code - its interface is fixed and does NOT match
 * PaymentProcessor). Adapted by payment.OnlineGatewayAdapter.
 * Amounts are in piastres (cents). A negative intent is how this API issues a refund.
 */
public class PaymobGateway {

    private static final int CARD_LIMIT_CENTS = 100_000_000; // 1,000,000 EGP per transaction
    private final Map<String, Integer> intents = new HashMap<>();
    private int counter = 1;

    public String createIntent(int amountCents, String currency) {
        String id = "pi_" + String.format("%05d", counter++);
        intents.put(id, amountCents);
        System.out.println("[PAYMOB] intent " + id + " created: " + amountCents + " " + currency);
        return id;
    }

    public boolean confirm(String intentId) {
        Integer cents = intents.get(intentId);
        boolean ok = cents != null && Math.abs(cents) <= CARD_LIMIT_CENTS;
        System.out.println("[PAYMOB] intent " + intentId + (ok ? " confirmed" : " DECLINED"));
        return ok;
    }
}
