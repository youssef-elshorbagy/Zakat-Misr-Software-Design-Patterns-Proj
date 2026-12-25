package external;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * «external» SMS API. Adapted by communication.TwilioSmsAdapter.
 * Real SMS go through the Traccar SMS Gateway app on an Android phone when sms.token is set in live.properties.
 * Without the token the Twilio API is simulated.
 */
public class TwilioSmsApi {

    private int counter = 1;

    /** @return message SID, or null when the request is rejected */
    public String createMessage(String to, String from, String body) {
        if (to == null || to.isBlank() || body == null || body.isEmpty()) return null;
        String sid = "SM" + String.format("%06d", counter++);
        if (LiveConfig.smsOn() && !LiveConfig.isDemo(to)) return sendReal(international(to), body) ? sid : null;
        System.out.println("[TWILIO " + sid + "] " + from + " -> " + to + " | " + body);
        return sid;
    }

    private boolean sendReal(String to, String body) {
        String json = "{\"to\":\"" + escape(to) + "\",\"message\":\"" + escape(body) + "\"}";
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(LiveConfig.get("sms.url", "https://www.traccar.org/sms/")))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("Authorization", LiveConfig.get("sms.token", ""))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
                    .send(request, HttpResponse.BodyHandlers.ofString());
            boolean accepted = response.statusCode() >= 200 && response.statusCode() < 300;
            System.out.println("[SMS] " + (accepted ? "accepted for " : "not sent to ") + to
                    + ", answer " + response.statusCode() + ": " + response.body());
            return accepted;
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("[SMS] not sent: " + e.getClass().getSimpleName());   // the message could show the token
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** 01012345678 becomes +201012345678 (Egypt). Numbers that already start with + are not changed. */
    private static String international(String phone) {
        String p = phone.trim().replace(" ", "");
        if (p.startsWith("+")) return p;
        if (p.startsWith("00")) return "+" + p.substring(2);
        return p.startsWith("0") ? "+20" + p.substring(1) : "+" + p;
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "").replace("\n", "\\n").replace("\t", " ");
    }
}
