package communication;

/** ADAPTER (target interface) - what SMSStrategy expects from an SMS provider. */
public interface SmsGateway {
    boolean sendSms(String phone, String text);
}
