package communication;

import external.FacebookGraphApi;

/** ADAPTER - adapts the external FacebookGraphApi (JSON payloads, page ids, PSIDs) to SocialMediaGateway. */
public class FacebookAdapter implements SocialMediaGateway {

    private static final String PAGE_ID = "zakatmisr";
    private final FacebookGraphApi api;

    public FacebookAdapter(FacebookGraphApi api) { this.api = api; }

    @Override
    public boolean post(String message) {
        return api.publishToPage(PAGE_ID, json(message)).contains("\"id\"");
    }

    @Override
    public boolean sendDirect(String user, String message) {
        return api.sendMessenger(user, json(message)).contains("message_id");
    }

    private static String json(String message) {
        return "{\"message\":{\"text\":\"" + message.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}}";
    }
}
