package observer;

import java.util.Date;

/** OBSERVER - the message a Subject pushes to its Observers (type + payload + time). */
public class SystemEvent {

    public static final String DONATION_RECEIVED = "DONATION_RECEIVED";
    public static final String EVENT_CREATED = "EVENT_CREATED";
    public static final String ATTENDEE_REGISTERED = "ATTENDEE_REGISTERED";
    public static final String ATTENDEE_CHECKED_IN = "ATTENDEE_CHECKED_IN";
    public static final String REGISTRATION_CANCELLED = "REGISTRATION_CANCELLED";
    public static final String REMINDERS_SENT = "REMINDERS_SENT";

    private final String eventType;
    private final Object payload;
    private final Date timestamp;

    public SystemEvent(String eventType, Object payload) {
        this.eventType = eventType;
        this.payload = payload;
        this.timestamp = new Date();
    }

    public String getMessage() {
        return eventType + (payload == null ? "" : ": " + describe(payload));
    }

    private static String describe(Object p) {
        if (p instanceof donation.Donation) return ((donation.Donation) p).getDescription();
        if (p instanceof event.EventRegistration) {
            event.EventRegistration r = (event.EventRegistration) p;
            return r.getTicketNo() + " (" + r.getUser().getFullName() + ", " + r.getEvent().getTitle() + ")";
        }
        if (p instanceof event.Event) return ((event.Event) p).getTitle();
        return String.valueOf(p);
    }

    public String getEventType() { return eventType; }
    public Object getPayload() { return payload; }
    public Date getTimestamp() { return timestamp; }
}
