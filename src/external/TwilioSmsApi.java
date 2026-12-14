package external;

/** «external» SIMULATED Twilio SMS REST API. Adapted by communication.TwilioSmsAdapter. */
public class TwilioSmsApi {

    private int counter = 1;

    /** @return message SID, or null when the request is rejected */
    public String createMessage(String to, String from, String body) {
        if (to == null || to.isBlank() || body == null || body.isEmpty()) return null;
        String sid = "SM" + String.format("%06d", counter++);
        System.out.println("[TWILIO " + sid + "] " + from + " -> " + to + " | " + body);
        return sid;
    }
}
