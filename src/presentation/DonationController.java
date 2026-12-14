package presentation;

import core.CharityFacade;
import donation.Donation;
import lookup.DonationCategory;
import lookup.LookupService;
import lookup.PaymentMethod;
import observer.DonationService;
import users.Donor;

import java.util.ArrayList;
import java.util.List;

/** MVC Controller - donation use cases for the logged-in donor. Donations go through the CharityFacade (FACADE). */
public class DonationController {

    private DonationService service;
    private CharityFacade facade;
    private DonationView view;
    private Donor donor;
    private LookupService lookupService;

    public DonationController(DonationService service, CharityFacade facade, DonationView view) {
        this.service = service;
        this.facade = facade;
        this.view = view;
    }

    /** Binds the screen to a donor (called after login). */
    public void start(Donor donor, LookupService lookupService) {
        this.donor = donor;
        this.lookupService = lookupService;
        view.onDonate(e -> onDonateClicked());
        view.onTaxReceipt(e -> onTaxReceiptClicked());
        refreshCampaigns();
        view.displayHistory(donor.getDonationHistory());
    }

    private void refreshCampaigns() {
        List<String> names = new ArrayList<>();
        for (DonationCategory c : lookupService.getActiveCategories()) names.add(c.getName());
        view.setCampaigns(names);
        view.setCategories(lookupService.getActiveCategories());
    }

    private void onDonateClicked() {
        try {
            String type = view.getSelectedType().toLowerCase().replace("-", "");
            double amount = Ui.parseAmount(view.getAmountText(), "Amount");
            submitDonation(type, donor, amount, view.getDetail(), view.getQuantity(),
                    view.isAnonymous(), view.getRecurringMonths(), view.getSelectedCategory(), view.getPaymentMethod());
            view.clearForm();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            view.showError(ex.getMessage());
        }
    }

    private void onTaxReceiptClicked() {
        try {
            Donation d = view.getCurrentDonation();
            if (d == null) throw new IllegalStateException("Make or select a donation first");
            view.displayTaxReceipt(d);
            view.showStatusMessage("Tax receipt issued for donation #" + d.getDonationId());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            view.showError(ex.getMessage());
        }
    }

    public void submitDonation(String type, Donor donor, double amount) {
        submitDonation(type, donor, amount, null, 1, false, 0, null, null);
    }

    public void submitDonation(String type, Donor donor, double amount, String detail, int quantity,
                               boolean anonymous, int recurringMonths, DonationCategory category, PaymentMethod method) {
        Donation d = facade.makeDonation(type, donor, amount, detail, quantity, anonymous, recurringMonths,
                category, method);                                                   // FACADE
        view.displayReceipt(d);
        view.displayHistory(donor.getDonationHistory());
        view.showStatusMessage("Thank you! Donation #" + d.getDonationId() + " paid by " + d.getPaymentMethod()
                + " - confirmation sent by " + donor.getPreferredChannel() + ".");
    }

    public List<Donation> getAllDonations() { return service.getAllDonations(); }
}
