package communication;

/** ADAPTER (target interface) - what SocialMediaStrategy expects from a social network. */
public interface SocialMediaGateway {
    boolean post(String message);
    boolean sendDirect(String user, String message);
}
