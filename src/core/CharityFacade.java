package core;

import beneficiary.AidDistribution;
import beneficiary.IBeneficiaryService;
import beneficiary.Need;
import communication.CommunicationService;
import communication.EmailStrategy;
import donation.Donation;
import iterator.Iterator;
import lookup.DonationCategory;
import lookup.PaymentMethod;
import observer.DonationService;
import users.Beneficiary;
import users.Donor;
import users.Volunteer;
import volunteer.VolunteerAssignment;
import volunteer.VolunteerService;
import volunteer.VolunteerTask;

import java.util.ArrayList;
import java.util.List;

/**
 * FACADE PATTERN - one simple entry point for the three big charity workflows.
 * Hides DonationService, IBeneficiaryService (PROXY), VolunteerService and CommunicationService from the controllers.
 */
public class CharityFacade {

    private DonationService donationService;
    private IBeneficiaryService beneficiaryService;
    private VolunteerService volunteerService;
    private CommunicationService commService;

    public CharityFacade(DonationService donationService, IBeneficiaryService beneficiaryService,
                         VolunteerService volunteerService, CommunicationService commService) {
        this.donationService = donationService;
        this.beneficiaryService = beneficiaryService;
        this.volunteerService = volunteerService;
        this.commService = commService;
    }

    public Donation makeDonation(String type, Donor donor, double amount) {
        return donationService.processDonation(type, donor, amount);
    }

    /** Full form: details, decorators, category and payment method. */
    public Donation makeDonation(String type, Donor donor, double amount, String detail, int quantity,
                                 boolean anonymous, int recurringMonths, DonationCategory category, PaymentMethod method) {
        return donationService.processDonation(type, donor, amount, detail, quantity, anonymous, recurringMonths,
                category, method);
    }

    /** Gives (part of) a donation to a need and tells the beneficiary. */
    public AidDistribution fulfilNeed(Donation d, Need n) {
        AidDistribution aid = beneficiaryService.distributeAid(d, n);
        Beneficiary owner = beneficiaryService.getOwner(n);
        if (owner != null) {
            commService.setStrategy(new EmailStrategy());
            commService.notifyUser(owner, String.format("Aid of %,.2f EGP was allocated to your %s need #%d (status %s).",
                    aid.getAmount(), n.getCategory(), n.getNeedId(), aid.getStatus()));
        }
        return aid;
    }

    /** Fills a task's free slots with matching volunteers (ITERATOR) and tells each of them. */
    public List<VolunteerAssignment> staffTask(VolunteerTask t) {
        List<VolunteerAssignment> made = new ArrayList<>();
        Iterator<Volunteer> it = volunteerService.matchVolunteers(t);
        while (it.hasNext() && !t.isFull()) {
            Volunteer v = it.next();
            try {
                VolunteerAssignment a = volunteerService.assign(v, t);
                a.confirm();
                made.add(a);
                commService.setStrategy(new EmailStrategy());
                commService.notifyUser(v, "You were assigned to '" + t.getTitle() + "'.");
            } catch (IllegalStateException alreadyAssigned) {
                // skip volunteers already on this task
            }
        }
        return made;
    }
}
