package event;

/** COMMAND (concrete) - sends reminders to all attendees. A sent message cannot be recalled: undo only logs. */
public class SendReminderCommand implements Command {

    private EventService receiver;
    private int eventId;

    public SendReminderCommand(EventService receiver, int eventId) {
        this.receiver = receiver;
        this.eventId = eventId;
    }

    @Override
    public void execute() {
        receiver.sendReminders(receiver.findEvent(eventId));
    }

    @Override
    public void undo() {
        System.out.println("[COMMAND] reminders for event #" + eventId + " were already sent - nothing to undo");
    }

    @Override
    public String toString() { return "reminders for event #" + eventId; }
}
