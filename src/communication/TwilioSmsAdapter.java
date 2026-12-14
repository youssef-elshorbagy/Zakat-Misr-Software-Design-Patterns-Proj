package communication;

import external.TwilioSmsApi;

/** ADAPTER - adapts the external TwilioSmsApi.createMessage(to, from, body) to SmsGateway. */
public class TwilioSmsAdapter implements SmsGateway {

    private static final String SENDER = "ZakatMisr";
    private final TwilioSmsApi api;

    public TwilioSmsAdapter(TwilioSmsApi api) { this.api = api; }

    @Override
    public boolean sendSms(String phone, String text) {
        return api.createMessage(phone, SENDER, text) != null;
    }
}
