package external;

/** «external» SIMULATED Facebook Graph API (JSON in, JSON out). Adapted by communication.FacebookAdapter. */
public class FacebookGraphApi {

    private int counter = 1;

    public String publishToPage(String pageId, String json) {
        System.out.println("[FACEBOOK page " + pageId + "] " + json);
        return "{\"id\":\"" + pageId + "_" + (counter++) + "\"}";
    }

    public String sendMessenger(String psid, String json) {
        if (psid == null || psid.isBlank()) return "{\"error\":\"invalid psid\"}";
        System.out.println("[FACEBOOK messenger -> " + psid + "] " + json);
        return "{\"message_id\":\"m_" + (counter++) + "\"}";
    }
}
