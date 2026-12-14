package document;

import donation.Donation;
import lookup.DonationCategory;

/**
 * TEMPLATE METHOD (concrete) - tax receipt (CR4).
 * Only allowed when the donation's DonationCategory is tax deductible; overrides the footer hook.
 */
public class TaxReceipt extends DocumentGenerator {

    private Donation donation;
    private DonationCategory category;

    public TaxReceipt(Donation donation) {
        super("Tax receipt");
        this.donation = donation;
        this.category = donation == null ? null : donation.getCategory();
    }

    @Override
    protected void loadData() {
        if (donation == null) throw new IllegalArgumentException("No donation to print");
        if (category == null) throw new IllegalStateException("Donation #" + donation.getDonationId()
                + " has no category - no tax receipt");
        if (!category.isTaxDeductible()) throw new IllegalStateException("Category '" + category.getName()
                + "' is not tax deductible - no tax receipt");
    }

    @Override
    protected void buildBody() {
        line("Receipt No", "TAX-" + donation.getDonationId());
        line("Date", fmt(donation.getDate()));
        line("Donor", donation.getDonor().getFullName());
        line("Category", category.getName() + " (" + category.getCode() + ")");
        line("Deductible", money(donation.getAmount()));
    }

    @Override
    protected void buildFooter() {
        content.append(LINE).append('\n')
               .append("This amount is tax deductible. Keep this receipt for your annual tax return.\n")
               .append("Authorised signatory: Zakat Misr finance office");
    }
}
