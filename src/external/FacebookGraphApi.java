package external;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * «external» Facebook Graph API (JSON in, JSON out). Adapted by communication.FacebookAdapter.
 * Page posts are REAL when facebook.pageId and facebook.pageToken are set in live.properties, otherwise simulated.
 * Messenger is always simulated: it needs a page-scoped id, which exists only after the person writes to the page.
 */
public class FacebookGraphApi {

    private int counter = 1;

    /** @return the JSON answer: it has an "id" when the post was published, an "error" otherwise */
    public String publishToPage(String pageId, String json) {
        if (LiveConfig.facebookOn()) return postReal(pageId, json);
        System.out.println("[FACEBOOK page " + pageId + "] " + json);
        return "{\"id\":\"" + pageId + "_" + (counter++) + "\"}";
    }

    /** Publishes on the page's feed. The token goes in a header, so it never shows up in a URL or a log. */
    private String postReal(String pageId, String json) {
        try {
            String version = LiveConfig.get("facebook.version", "v27.0");
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://graph.facebook.com/" + version + "/" + pageId + "/feed"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + LiveConfig.get("facebook.pageToken", ""))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
                    .send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("[FACEBOOK] answer " + response.statusCode() + ": " + response.body());
            return response.body();
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("[FACEBOOK] not posted: " + e.getClass().getSimpleName());   // the message could show the token
            return "{\"error\":\"not sent\"}";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "{\"error\":\"interrupted\"}";
        }
    }

    /** Simulated direct message. */
    public String sendMessenger(String psid, String json) {
        if (psid == null || psid.isBlank()) return "{\"error\":\"invalid psid\"}";
        System.out.println("[FACEBOOK messenger -> " + psid + "] " + json);
        return "{\"message_id\":\"m_" + (counter++) + "\"}";
    }
}
