package communication;

import external.FacebookGraphApi;
import users.User;

/** STRATEGY PATTERN (context). */
public class CommunicationService {

    private CommunicationStrategy strategy;

    public void setStrategy(CommunicationStrategy s) {
        this.strategy = s;
    }

    public boolean notifyUser(User user, String message) {
        if (strategy == null) {
            System.out.println("[COMM] No communication strategy selected");
            return false;
        }
        return strategy.sendNotification(user, message);
    }

    /** Public post on the charity's page (outreach). notifyUser() is for one person, this is for everyone. */
    public boolean postToSocialMedia(String message) {
        if (message == null || message.isBlank()) return false;
        SocialMediaGateway gateway = new FacebookAdapter(new FacebookGraphApi());    // ADAPTER
        return gateway.post(message);
    }
}