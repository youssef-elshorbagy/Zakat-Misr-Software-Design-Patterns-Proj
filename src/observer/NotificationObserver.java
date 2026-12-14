package observer;

import communication.CommunicationService;
import communication.EmailStrategy;
import communication.SMSStrategy;
import communication.SocialMediaStrategy;
import donation.Donation;
import users.Donor;

/**
 * OBSERVER (concrete observer) - thanks the donor when a donation is received.
 * Picks a STRATEGY from the donor's preferredChannel (CR5).
 */
public class NotificationObserver implements Observer {

    private CommunicationService commService;

    public NotificationObserver() {
        this(new CommunicationService());
    }

    public NotificationObserver(CommunicationService commService) {
        this.commService = commService;
    }

    @Override
    public void update(SystemEvent e) {
        if (!SystemEvent.DONATION_RECEIVED.equals(e.getEventType()) || !(e.getPayload() instanceof Donation)) return;
        Donation d = (Donation) e.getPayload();
        Donor donor = d.getDonor();
        String channel = donor.getPreferredChannel() == null ? "email" : donor.getPreferredChannel().toLowerCase();

        switch (channel) {
            case "sms":
                commService.setStrategy(new SMSStrategy());
                break;
            case "social":
            case "socialmedia":
                commService.setStrategy(new SocialMediaStrategy());
                break;
            default:
                commService.setStrategy(new EmailStrategy());
        }
        commService.notifyUser(donor, "Thank you for your donation! " + d.getDescription());
    }
}
