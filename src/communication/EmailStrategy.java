package communication;

import external.GmailServer;
import external.LiveConfig;
import users.User;

/** STRATEGY (concrete) - prints the email, and sends it for real through Gmail when live.properties is filled in. */
public class EmailStrategy implements CommunicationStrategy {

    private String smtpHost;

    public EmailStrategy() {
        this.smtpHost = "smtp.gmail.com";
    }

    @Override
    public boolean sendNotification(User recipient, String message) {
        if (recipient == null || message == null || message.isEmpty()) return false;
        System.out.println("[EMAIL via " + smtpHost + "] To: " + recipient.getEmail() + " | " + message);
        if (!LiveConfig.emailOn() || LiveConfig.isDemo(recipient.getEmail())) return true;      // simulated
        String text = "Dear " + recipient.getFullName() + ",\n\n" + message + "\n\nZakat Misr";
        return new GmailServer().send(recipient.getEmail(), "Zakat Misr", text);
    }

    public String getSmtpHost() { return smtpHost; }
}
