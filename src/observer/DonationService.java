package observer;

import core.DatabaseManager;
import donation.AnonymousDonation;
import donation.Donation;
import donation.DonationFactory;
import donation.InKindDonation;
import donation.RecurringDonation;
import donation.SadaqahDonation;
import external.BankChequeSystem;
import external.PaymobGateway;
import external.WarehouseSystem;
import lookup.DonationCategory;
import lookup.PaymentMethod;
import payment.ChequeAdapter;
import payment.InKindAdapter;
import payment.OnlineGatewayAdapter;
import payment.PaymentProcessor;
import users.Donor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * OBSERVER PATTERN (Subject) - uses FACTORY, DECORATOR and SINGLETON,
 * and charges every donation through a PaymentProcessor (ADAPTER) chosen by its PaymentMethod.
 */
public class DonationService implements Subject {

    private List<Observer> observers = new ArrayList<>();
    private DatabaseManager db = DatabaseManager.getInstance();
    private PaymentProcessor paymentProcessor;                       // adapter used for the current payment
    private final Map<PaymentMethod, PaymentProcessor> processors = new EnumMap<>(PaymentMethod.class);
    private final List<Donation> allDonations = new ArrayList<>();

    public DonationService() {
        processors.put(PaymentMethod.ONLINE, new OnlineGatewayAdapter(new PaymobGateway()));
        processors.put(PaymentMethod.CHEQUE, new ChequeAdapter(new BankChequeSystem()));
        processors.put(PaymentMethod.IN_KIND, new InKindAdapter(new WarehouseSystem()));
    }

    @Override
    public void attach(Observer o) {
        if (o != null && !observers.contains(o)) {
            observers.add(o);
        }
    }

    @Override
    public void detach(Observer o) {
        observers.remove(o);
    }

    @Override
    public void notifyObservers(SystemEvent e) {
        for (Observer o : observers) {
            o.update(e);
        }
    }

    public Donation processDonation(String type, Donor donor, double amount) {
        return processDonation(type, donor, amount, null, 1, false, 0);
    }

    public Donation processDonation(String type, Donor donor, double amount, String detail, int quantity,
                                    boolean anonymous, int recurringMonths) {
        return processDonation(type, donor, amount, detail, quantity, anonymous, recurringMonths, null, null);
    }

    /**
     * @param detail          sadaqah campaign name / in-kind item name (optional)
     * @param quantity        in-kind quantity
     * @param anonymous       wrap with AnonymousDonation (DECORATOR)
     * @param recurringMonths &gt; 0 wraps with RecurringDonation (DECORATOR)
     * @param category        donation category (decides tax-receipt eligibility, CR4) - optional
     * @param method          payment method; null = IN_KIND for in-kind donations, ONLINE otherwise
     */
    public Donation processDonation(String type, Donor donor, double amount, String detail, int quantity,
                                    boolean anonymous, int recurringMonths,
                                    DonationCategory category, PaymentMethod method) {
        if (donor == null) {
            throw new IllegalArgumentException("Donor is required");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Donation amount must be positive");
        }
        Donation donation = DonationFactory.createDonation(type, donor, amount);     // FACTORY
        if (donation instanceof SadaqahDonation && detail != null && !detail.isBlank()) {
            ((SadaqahDonation) donation).setCampaignName(detail.trim());
        }
        if (donation instanceof InKindDonation) {
            if (quantity <= 0) throw new IllegalArgumentException("Quantity must be at least 1");
            if (detail != null && !detail.isBlank()) ((InKindDonation) donation).setItemName(detail.trim());
            ((InKindDonation) donation).setQuantity(quantity);
        }
        boolean inKind = donation instanceof InKindDonation;
        if (method == null) method = inKind ? PaymentMethod.IN_KIND : PaymentMethod.ONLINE;
        if (inKind != (method == PaymentMethod.IN_KIND)) {
            throw new IllegalArgumentException(inKind ? "In-kind donations are delivered as goods, not paid by "
                    + method : "Payment method 'In-kind' is only for in-kind donations");
        }
        donation.setCategory(category);
        donation.setPaymentMethod(method);

        paymentProcessor = processors.get(method);                                   // ADAPTER chosen by method
        if (!paymentProcessor.processPayment(donation)) {
            throw new IllegalStateException("Payment failed (" + method + ") - donation not recorded");
        }

        if (anonymous) donation = new AnonymousDonation(donation);                      // DECORATOR
        if (recurringMonths > 0) donation = new RecurringDonation(donation, recurringMonths); // DECORATOR

        db.executeUpdate("INSERT INTO donations (id, donor_id, type, amount, method) VALUES ("
                + donation.getDonationId() + ", " + donor.getUserId() + ", '" + type + "', " + amount
                + ", '" + method.name() + "')");
        donor.addDonation(donation);
        allDonations.add(donation);
        notifyObservers(new SystemEvent(SystemEvent.DONATION_RECEIVED, donation));   // OBSERVER
        return donation;
    }

    /** Puts back a donation loaded from the database (DataStore): no payment and no thank-you message. */
    public void restore(Donation d) {
        d.getDonor().addDonation(d);
        allDonations.add(d);
    }

    /** The adapter that handled the most recent payment. */
    public PaymentProcessor getPaymentProcessor() { return paymentProcessor; }

    public PaymentProcessor getProcessorFor(PaymentMethod method) { return processors.get(method); }

    public List<Donation> getAllDonations() {
        return new ArrayList<>(allDonations);
    }
}