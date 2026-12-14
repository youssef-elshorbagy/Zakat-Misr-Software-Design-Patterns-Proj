package communication;

import external.FacebookGraphApi;
import users.User;

/** STRATEGY (concrete) - sends a direct message through a SocialMediaGateway (ADAPTER over Facebook). */
public class SocialMediaStrategy implements CommunicationStrategy {

    private SocialMediaGateway gateway;

    public SocialMediaStrategy() {
        this(new FacebookAdapter(new FacebookGraphApi()));
    }

    public SocialMediaStrategy(SocialMediaGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public boolean sendNotification(User recipient, String message) {
        if (recipient == null || message == null || message.isEmpty()) return false;
        String handle = recipient.getFullName().replace(" ", "").toLowerCase();
        return gateway.sendDirect(handle, message);
    }

    public SocialMediaGateway getGateway() { return gateway; }
}
