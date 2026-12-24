package beneficiary;

import donation.Donation;
import users.Beneficiary;

import java.util.List;

/**
 * PROXY (subject interface) - implemented by the real BeneficiaryService and by BeneficiaryServiceProxy.
 * The first seven methods are the diagram's; the rest are the queries the screens need.
 */
public interface IBeneficiaryService {

    void registerBeneficiary(Beneficiary b);
    boolean verifyEligibility(Beneficiary b);
    AidDistribution distributeAid(Donation d, Need need);
    String evaluateImpact(Beneficiary b);
    void approveAid(AidDistribution a);
    void rejectAid(AidDistribution a);
    void deliverAid(AidDistribution a);

    // ---- supporting operations used by the UI ----
    int nextNeedId();
    void registerNeed(Beneficiary b, Need n);
    double getAvailable(Donation d);
    List<Need> getAllNeeds();
    Beneficiary getOwner(Need n);
    List<AidDistribution> getDistributions();
    List<AidDistribution> getDistributionsFor(Beneficiary b);
}