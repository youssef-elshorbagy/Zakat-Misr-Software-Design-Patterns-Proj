package beneficiary;

import donation.Donation;
import users.Beneficiary;

import java.util.List;

/**
 * PROXY (subject interface) - implemented by the real BeneficiaryService and by BeneficiaryServiceProxy.
 * The first four methods are the diagram's; the rest are the queries the screens need.
 */
public interface IBeneficiaryService {

    void registerBeneficiary(Beneficiary b);
    boolean verifyEligibility(Beneficiary b);
    AidDistribution distributeAid(Donation d, Need need);
    String evaluateImpact(Beneficiary b);

    // ---- supporting operations used by the UI ----
    int nextNeedId();
    void registerNeed(Beneficiary b, Need n);
    double getAvailable(Donation d);
    List<Need> getAllNeeds();
    Beneficiary getOwner(Need n);
    List<AidDistribution> getDistributions();
    List<AidDistribution> getDistributionsFor(Beneficiary b);
}
