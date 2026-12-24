package beneficiary;

import donation.Donation;
import users.Admin;
import users.Beneficiary;
import users.User;

import java.util.List;

/**
 * PROXY PATTERN (protection proxy + data masking) in front of BeneficiaryService.
 *  - Admin: may do everything and sees real data.
 *  - Beneficiary: may only act on themselves; national id is masked in what they get back.
 *  - Donor / Volunteer / nobody logged in: denied.
 */
public class BeneficiaryServiceProxy implements IBeneficiaryService {

    private BeneficiaryService realService;
    private User currentUser;

    public BeneficiaryServiceProxy(BeneficiaryService realService, User currentUser) {
        this.realService = realService;
        this.currentUser = currentUser;
    }

    @Override
    public void registerBeneficiary(Beneficiary b) {
        check("registerBeneficiary", b);
        realService.registerBeneficiary(b);
    }

    @Override
    public boolean verifyEligibility(Beneficiary b) {
        check("verifyEligibility", b);
        return realService.verifyEligibility(b);
    }

    @Override
    public AidDistribution distributeAid(Donation d, Need need) {
        check("distributeAid", null);
        return realService.distributeAid(d, need);
    }

    @Override
    public String evaluateImpact(Beneficiary b) {
        check("evaluateImpact", b);
        return realService.evaluateImpact(isAdmin() ? b : maskSensitiveData(b));
    }

    @Override
    public void approveAid(AidDistribution a) {
        check("approveAid", null);
        realService.approveAid(a);
    }

    @Override
    public void rejectAid(AidDistribution a) {
        check("rejectAid", null);
        realService.rejectAid(a);
    }

    @Override
    public void deliverAid(AidDistribution a) {
        check("deliverAid", null);
        realService.deliverAid(a);
    }

    @Override
    public int nextNeedId() {
        check("registerNeed", null);
        return realService.nextNeedId();
    }

    @Override
    public void registerNeed(Beneficiary b, Need n) {
        check("registerNeed", b);
        realService.registerNeed(b, n);
    }

    @Override
    public double getAvailable(Donation d) {
        check("getAvailable", null);
        return realService.getAvailable(d);
    }

    @Override
    public List<Need> getAllNeeds() {
        check("getAllNeeds", null);
        return realService.getAllNeeds();
    }

    @Override
    public Beneficiary getOwner(Need n) {
        check("getOwner", null);
        return realService.getOwner(n);
    }

    @Override
    public List<AidDistribution> getDistributions() {
        check("getDistributions", null);
        return realService.getDistributions();
    }

    @Override
    public List<AidDistribution> getDistributionsFor(Beneficiary b) {
        check("getDistributionsFor", b);
        return realService.getDistributionsFor(b);
    }

    // ---- protection ----
    private boolean isAdmin() { return currentUser instanceof Admin; }

    /** Role check for an action (target-independent part). */
    private boolean hasAccess(String action) {
        if (currentUser == null || !currentUser.isActive()) return false;
        if (isAdmin()) return true;
        if (!(currentUser instanceof Beneficiary)) return false;            // donors / volunteers
        switch (action) {                                                  // beneficiaries: self-service only
            case "registerBeneficiary":
            case "verifyEligibility":
            case "evaluateImpact":
            case "registerNeed":
            case "getDistributionsFor":
                return true;
            default:
                return false;
        }
    }

    private void check(String action, Beneficiary target) {
        boolean ok = hasAccess(action) && (isAdmin() || target == null || target == currentUser);
        if (!ok) {
            throw new SecurityException("Access denied: " + (currentUser == null ? "nobody" : currentUser.getRole())
                    + " may not " + action + (target != null && target != currentUser ? " for another beneficiary" : ""));
        }
    }

    /** Copy of b whose national id shows only the last 4 digits. */
    private Beneficiary maskSensitiveData(Beneficiary b) {
        String id = b.getNationalId() == null ? "" : b.getNationalId();
        String masked = id.length() <= 4 ? "****" : "*".repeat(id.length() - 4) + id.substring(id.length() - 4);
        return new Beneficiary(b, masked);
    }
}