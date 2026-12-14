package event;

import users.User;

/** COMMAND (concrete) - registers a user for an event; undo cancels that registration. Receiver: EventService. */
public class RegisterAttendeeCommand implements Command {

    private EventService receiver;
    private int eventId;
    private int userId;
    private User user;                       // EventService has no user directory, so the user object is kept too
    private EventRegistration registration;  // result, needed for undo

    public RegisterAttendeeCommand(EventService receiver, Event event, User user) {
        this.receiver = receiver;
        this.eventId = event.getEventId();
        this.userId = user.getUserId();
        this.user = user;
    }

    @Override
    public void execute() {
        registration = receiver.registerAttendee(receiver.findEvent(eventId), user);
    }

    @Override
    public void undo() {
        if (registration != null && !registration.isCancelled()) receiver.cancelRegistration(registration);
    }

    public EventRegistration getRegistration() { return registration; }
    public int getEventId() { return eventId; }
    public int getUserId() { return userId; }

    @Override
    public String toString() { return "register user #" + userId + " for event #" + eventId; }
}
