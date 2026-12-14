package communication;

import external.TwilioSmsApi;
import users.User;

/** STRATEGY (concrete) - sends through an SmsGateway (ADAPTER over Twilio). */
public class SMSStrategy implements CommunicationStrategy {

    private SmsGateway gateway;

    public SMSStrategy() {
        this(new TwilioSmsAdapter(new TwilioSmsApi()));
    }

    public SMSStrategy(SmsGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public boolean sendNotification(User recipient, String message) {
        if (recipient == null || message == null || message.isEmpty()) return false;
        return gateway.sendSms(recipient.getPhone(), message);
    }

    public SmsGateway getGateway() { return gateway; }
}
