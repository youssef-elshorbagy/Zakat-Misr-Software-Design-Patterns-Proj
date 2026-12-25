package beneficiary;

import core.DatabaseManager;
import document.ImpactReport;
import donation.Donation;
import lookup.PaymentMethod;
import lookup.ResourceType;
import users.Beneficiary;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Real subject behind BeneficiaryServiceProxy (PROXY). Uses the DatabaseManager SINGLETON. */
public class BeneficiaryService implements IBeneficiaryService {

    private static final double INCOME_PER_PERSON_LIMIT = 2000; // EGP per month
    private DatabaseManager db = DatabaseManager.getInstance();
    private int distributionCounter = 1;
    private int needCounter = 1;
    private final List<Beneficiary> beneficiaries = new ArrayList<>();
    private final Map<Need, Beneficiary> needOwners = new LinkedHashMap<>();
    private final List<AidDistribution> distributions = new ArrayList<>();

    @Override
    public void registerBeneficiary(Beneficiary b) {
        if (beneficiaries.contains(b)) return;
        beneficiaries.add(b);
        db.executeUpdate("INSERT INTO beneficiaries (id, name, national_id) VALUES (" + b.getUserId()
                + ", '" + b.getFullName() + "', '" + b.getNationalId() + "')");
    }

    @Override
    public boolean verifyEligibility(Beneficiary b) {
        boolean validId = b.getNationalId() != null && b.getNationalId().matches("\\d{14}");
        boolean validFamily = b.getFamilySize() > 0;
        boolean lowIncome = validFamily && (b.getMonthlyIncome() / b.getFamilySize()) < INCOME_PER_PERSON_LIMIT;
        return validId && validFamily && lowIncome;
    }

    @Override
    public int nextNeedId() { return needCounter++; }

    /** Records a need for an eligible beneficiary. */
    @Override
    public void registerNeed(Beneficiary b, Need n) {
        if (!verifyEligibility(b)) {
            throw new IllegalStateException(b.getFullName() + " is not eligible for aid");
        }
        if (n.getAmountRequired() <= 0) throw new IllegalArgumentException("Amount required must be positive");
        b.submitNeed(n);
        needOwners.put(n, b);
        db.executeUpdate("INSERT INTO needs (id, beneficiary_id, category, amount) VALUES (" + n.getNeedId() + ", "
                + b.getUserId() + ", '" + n.getCategory() + "', " + n.getAmountRequired() + ")");
    }

    /** How much of this donation has not been given to any need yet. */
    @Override
    public double getAvailable(Donation d) {
        double used = 0;
        for (AidDistribution a : distributions)
            if (!a.isCancelled() && a.getDonation().getDonationId() == d.getDonationId()) used += a.getAmount();
        return d.getAmount() - used;
    }

    @Override
    public AidDistribution distributeAid(Donation d, Need need) {
        if (need.isFulfilled()) {
            throw new IllegalStateException("Need #" + need.getNeedId() + " is already fulfilled");
        }
        double available = getAvailable(d);
        if (available <= 0) {
            throw new IllegalStateException("Donation #" + d.getDonationId() + " is already fully distributed");
        }
        double amount = Math.min(available, need.getRemaining());
        AidDistribution aid = new AidDistribution(distributionCounter++, amount,
                d.getPaymentMethod() == PaymentMethod.IN_KIND ? ResourceType.GOODS : ResourceType.CASH);
        aid.link(d, need);
        need.fund(amount);
        distributions.add(aid);
        db.executeUpdate("INSERT INTO aid_distributions (id, donation_id, need_id, amount) VALUES ("
                + aid.getDistributionId() + ", " + d.getDonationId() + ", " + need.getNeedId() + ", " + amount + ")");
        return aid;
    }

    @Override
    public String evaluateImpact(Beneficiary b) {
        return new ImpactReport(b, getDistributionsFor(b)).generate();             // TEMPLATE METHOD
    }

    // ---- aid decisions (STATE decides if the move is allowed) ----
    @Override public void approveAid(AidDistribution a) { a.approve(); }
    @Override public void rejectAid(AidDistribution a) { a.cancel(); }
    @Override public void deliverAid(AidDistribution a) { a.deliver(); }

    /** Put back needs and aid loaded from the database (DataStore). */
    public void restoreNeed(Beneficiary owner, Need n) {
        needCounter = Math.max(needCounter, n.getNeedId() + 1);
        if (owner == null) return;                        // its beneficiary was deleted, only the aid history needs it
        owner.getNeeds().add(n);
        needOwners.put(n, owner);
    }

    public void restoreAid(AidDistribution a) {
        distributions.add(a);
        distributionCounter = Math.max(distributionCounter, a.getDistributionId() + 1);
    }

    // ---- lists used by the UI ----
    public List<Beneficiary> getBeneficiaries() { return new ArrayList<>(beneficiaries); }
    @Override public List<Need> getAllNeeds() { return new ArrayList<>(needOwners.keySet()); }
    @Override public Beneficiary getOwner(Need n) { return needOwners.get(n); }
    @Override public List<AidDistribution> getDistributions() { return new ArrayList<>(distributions); }

    @Override
    public List<AidDistribution> getDistributionsFor(Beneficiary b) {
        List<AidDistribution> r = new ArrayList<>();
        for (AidDistribution a : distributions) if (b.getNeeds().contains(a.getNeed())) r.add(a);
        return r;
    }

    public void removeBeneficiary(Beneficiary b) {
        beneficiaries.remove(b);
        needOwners.entrySet().removeIf(e -> e.getValue() == b);
    }
}