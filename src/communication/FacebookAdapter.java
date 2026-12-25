package communication;

import external.FacebookGraphApi;
import external.LiveConfig;

/** ADAPTER - adapts the external FacebookGraphApi (JSON payloads, page ids, PSIDs) to SocialMediaGateway. */
public class FacebookAdapter implements SocialMediaGateway {

    /** Used only while Facebook is simulated; the real id is in live.properties. */
    private static final String PAGE_ID = "zakatmisr";
    private final FacebookGraphApi api;

    public FacebookAdapter(FacebookGraphApi api) { this.api = api; }

    @Override
    public boolean post(String message) {
        String pageId = LiveConfig.get("facebook.pageId", PAGE_ID);
        return api.publishToPage(pageId, "{\"message\":\"" + escape(message) + "\"}").contains("\"id\"");
    }

    @Override
    public boolean sendDirect(String user, String message) {
        return api.sendMessenger(user, json(message)).contains("message_id");
    }

    /** Messenger body. A page post is different: there "message" is the text itself. */
    private static String json(String message) {
        return "{\"message\":{\"text\":\"" + escape(message) + "\"}}";
    }

    /** Makes the text safe inside a JSON string. */
    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "").replace("\n", "\\n").replace("\t", " ");
    }
}
