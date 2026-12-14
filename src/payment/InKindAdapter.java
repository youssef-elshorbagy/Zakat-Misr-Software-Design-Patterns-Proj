package payment;

import donation.Donation;
import donation.InKindDonation;
import external.WarehouseSystem;

import java.util.HashMap;
import java.util.Map;

/** ADAPTER - adapts the external WarehouseSystem (items + quantity) to PaymentProcessor. */
public class InKindAdapter implements PaymentProcessor {

    private final WarehouseSystem warehouse;
    private final Map<Integer, Integer> receipts = new HashMap<>(); // donationId -> warehouse receipt

    public InKindAdapter(WarehouseSystem warehouse) { this.warehouse = warehouse; }

    @Override
    public boolean processPayment(Donation d) {
        if (!(d instanceof InKindDonation)) return false;
        InKindDonation k = (InKindDonation) d;
        int receipt = warehouse.receiveItems(k.getItemName(), k.getQuantity());
        if (receipt < 0) return false;
        receipts.put(d.getDonationId(), receipt);
        return true;
    }

    @Override
    public boolean refund(Donation d) {
        Integer receipt = receipts.remove(d.getDonationId());
        if (receipt == null) return false;
        warehouse.returnItems(receipt);
        return true;
    }
}
