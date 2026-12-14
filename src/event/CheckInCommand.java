package event;

/** COMMAND (concrete) - checks an attendee in; undo un-marks attendance. Receiver: EventService. */
public class CheckInCommand implements Command {

    private EventService receiver;
    private int registrationId;

    public CheckInCommand(EventService receiver, int registrationId) {
        this.receiver = receiver;
        this.registrationId = registrationId;
    }

    @Override
    public void execute() {
        receiver.checkInAttendee(receiver.findRegistration(registrationId));
    }

    @Override
    public void undo() {
        receiver.undoCheckIn(receiver.findRegistration(registrationId));
    }

    @Override
    public String toString() { return "check-in of registration #" + registrationId; }
}
