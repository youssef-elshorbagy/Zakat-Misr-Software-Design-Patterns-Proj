package document;

import beneficiary.AidDistribution;
import beneficiary.Need;
import users.Beneficiary;

import java.util.ArrayList;
import java.util.List;

/** TEMPLATE METHOD (concrete) - impact report for one beneficiary; uses the default footer. */
public class ImpactReport extends DocumentGenerator {

    private Beneficiary beneficiary;
    private List<AidDistribution> distributions;

    public ImpactReport(Beneficiary beneficiary, List<AidDistribution> distributions) {
        super("Impact report");
        this.beneficiary = beneficiary;
        this.distributions = distributions == null ? new ArrayList<>() : new ArrayList<>(distributions);
    }

    @Override
    protected void loadData() {
        if (beneficiary == null) throw new IllegalArgumentException("No beneficiary");
    }

    @Override
    protected void buildBody() {
        List<Need> needs = beneficiary.getNeeds();
        long fulfilled = needs.stream().filter(Need::isFulfilled).count();
        double received = 0;
        for (AidDistribution a : distributions) if (!"CANCELLED".equals(a.getStatus())) received += a.getAmount();
        line("Beneficiary", beneficiary.getFullName());
        line("National ID", beneficiary.getNationalId());
        line("Family", beneficiary.getFamilySize() + " member(s)");
        content.append(fulfilled).append(" of ").append(needs.size()).append(" needs fulfilled")
               .append(needs.isEmpty() ? "" : " (" + (fulfilled * 100 / needs.size()) + "%)").append('\n');
        line("Aid total", money(received) + " in " + distributions.size() + " distribution(s)");
        for (AidDistribution a : distributions) {
            content.append(String.format("  #%d %-8s %s  [%s]%n", a.getDistributionId(),
                    a.getNeed() == null ? "" : a.getNeed().getCategory(), money(a.getAmount()), a.getStatus()));
        }
    }
}
