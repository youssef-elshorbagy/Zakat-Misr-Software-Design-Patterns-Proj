package payment;

import donation.Donation;
import external.BankChequeSystem;

import java.util.HashMap;
import java.util.Map;

/** ADAPTER - adapts the external BankChequeSystem (deposit + status by reference) to PaymentProcessor. */
public class ChequeAdapter implements PaymentProcessor {

    private final BankChequeSystem bank;
    private final Map<Integer, String> chequeNos = new HashMap<>(); // donationId -> cheque number

    public ChequeAdapter(BankChequeSystem bank) { this.bank = bank; }

    @Override
    public boolean processPayment(Donation d) {
        String chequeNo = "CHQ-" + d.getDonationId();
        String ref = bank.depositCheque(chequeNo, d.getAmount());
        boolean ok = "CLEARED".equals(bank.getStatus(ref));
        if (ok) chequeNos.put(d.getDonationId(), chequeNo);
        return ok;
    }

    @Override
    public boolean refund(Donation d) {
        String chequeNo = chequeNos.get(d.getDonationId());
        if (chequeNo == null) return false;
        String ref = bank.depositCheque(chequeNo + "-REV", -d.getAmount());
        boolean ok = "REVERSED".equals(bank.getStatus(ref));
        if (ok) chequeNos.remove(d.getDonationId());
        return ok;
    }
}
