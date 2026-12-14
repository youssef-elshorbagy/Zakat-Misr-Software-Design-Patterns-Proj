package document;

import donation.Donation;

/** TEMPLATE METHOD (concrete) - plain donation receipt; uses the default footer. */
public class DonationReceipt extends DocumentGenerator {

    private Donation donation;

    public DonationReceipt(Donation donation) {
        super("Donation receipt");
        this.donation = donation;
    }

    @Override
    protected void loadData() {
        if (donation == null) throw new IllegalArgumentException("No donation to print");
    }

    @Override
    protected void buildBody() {
        line("Receipt No", donation.getDonationId());
        line("Date", fmt(donation.getDate()));
        line("Amount", money(donation.getAmount()));
        if (donation.getPaymentMethod() != null) line("Paid by", donation.getPaymentMethod());
        if (donation.getCategory() != null) line("Category", donation.getCategory().getName());
        line("Details", donation.getDescription());
    }
}
