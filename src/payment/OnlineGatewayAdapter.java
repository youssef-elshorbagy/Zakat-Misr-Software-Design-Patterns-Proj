package payment;

import donation.Donation;
import external.PaymobGateway;

import java.util.HashMap;
import java.util.Map;

/** ADAPTER - adapts the external PaymobGateway (intents in cents) to PaymentProcessor. */
public class OnlineGatewayAdapter implements PaymentProcessor {

    private final PaymobGateway gateway;
    private final Map<Integer, Integer> paidCents = new HashMap<>(); // donationId -> amount charged

    public OnlineGatewayAdapter(PaymobGateway gateway) { this.gateway = gateway; }

    @Override
    public boolean processPayment(Donation d) {
        int cents = (int) Math.round(d.getAmount() * 100);
        boolean ok = gateway.confirm(gateway.createIntent(cents, "EGP"));
        if (ok) paidCents.put(d.getDonationId(), cents);
        return ok;
    }

    @Override
    public boolean refund(Donation d) {
        Integer cents = paidCents.get(d.getDonationId());
        if (cents == null) return false;
        boolean ok = gateway.confirm(gateway.createIntent(-cents, "EGP"));
        if (ok) paidCents.remove(d.getDonationId());
        return ok;
    }
}
