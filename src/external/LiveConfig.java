package external;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;

/**
 * Settings for sending REAL emails (Gmail), SMS and Facebook Page posts, read from live.properties in the project folder.
 * Without them everything stays simulated. The file holds passwords, so it must never be committed.
 */
public final class LiveConfig {

    private static final Properties SETTINGS = new Properties();

    /** Made-up contacts of the demo accounts. They may belong to real people, so nothing real is ever sent to them. */
    private static final Set<String> DEMO_CONTACTS = Set.of(
            "admin@zakatmisr.org", "ahmed@mail.com", "mona@mail.com", "sara@mail.com", "layla@mail.com", "fatma@mail.com",
            "0227777777", "01012345678", "01198765432", "01011112222", "01055556666", "01077778888");

    private LiveConfig() { }

    /** Called by Main after the data is loaded, so demo data and SelfTest never send anything real. */
    public static void load() {
        Path file = Path.of("live.properties");
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                SETTINGS.load(r);
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("[LIVE] cannot read live.properties: " + e.getMessage());
            }
        }
        System.out.println("[LIVE] email: " + (emailOn() ? "REAL" : "simulated") + ", SMS: " + (smsOn() ? "REAL" : "simulated")
                + ", Facebook posts: " + (facebookOn() ? "REAL" : "simulated"));
    }

    public static String get(String key, String fallback) {
        String v = SETTINGS.getProperty(key, "").trim();
        return v.isEmpty() ? fallback : v;
    }

    public static boolean emailOn() { return has("email.user") && has("email.appPassword"); }
    public static boolean smsOn() { return has("sms.token"); }
    public static boolean facebookOn() { return has("facebook.pageId") && has("facebook.pageToken"); }

    /** @param contact an email address or a phone number */
    public static boolean isDemo(String contact) { return contact == null || DEMO_CONTACTS.contains(contact.trim().toLowerCase()); }

    private static boolean has(String key) { return !get(key, "").isEmpty(); }
}
