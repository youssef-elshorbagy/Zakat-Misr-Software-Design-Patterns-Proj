package presentation;

import core.CharityFacade;
import event.Event;
import lookup.LookupService;
import lookup.Skill;
import users.Admin;
import users.User;
import users.Volunteer;
import volunteer.VolunteerAssignment;
import volunteer.VolunteerService;
import volunteer.VolunteerTask;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * MVC Controller - volunteer use cases (volunteer: apply / hours / certificate; admin: create tasks, match, auto-staff).
 * Matching uses the ITERATOR from VolunteerService; auto-staffing goes through the CharityFacade (FACADE).
 */
public class VolunteerController {

    private VolunteerService service;
    private CharityFacade facade;
    private VolunteerView view;
    private LookupService lookupService;
    private Supplier<List<Event>> events;   // events a task can be created for
    private User currentUser;

    public VolunteerController(VolunteerService service, CharityFacade facade, VolunteerView view) {
        this.service = service;
        this.facade = facade;
        this.view = view;
    }

    public void start(User user, LookupService lookupService, Supplier<List<Event>> events) {
        this.currentUser = user;
        this.lookupService = lookupService;
        this.events = events;
        view.onAddSkill(e -> run(this::addSkill));
        view.onAddAvailability(e -> run(this::addAvailability));
        view.onApply(e -> run(() -> applyForTask(volunteer(), requireTask())));
        view.onRecordHours(e -> run(() -> recordHours(requireAssignment(), view.getHours())));
        view.onCancelAssignment(e -> run(this::cancelSelectedAssignment));
        view.onCertificate(e -> run(() -> requestCertificate(volunteer())));
        view.onCreateTask(e -> run(this::createTask));
        view.onMatch(e -> run(() -> view.displayMatches(requireTask(), service.matchVolunteers(requireTask()))));
        view.onStaff(e -> run(this::staffSelected));
        view.onAddPreference(e -> run(this::addPreference));
        refresh();
    }

    private void run(Runnable r) {
        try {
            r.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            view.showError(ex.getMessage());
        }
    }

    private boolean isAdmin() { return currentUser instanceof Admin; }

    private Volunteer volunteer() {
        if (!(currentUser instanceof Volunteer)) throw new IllegalStateException("Only volunteers can do this");
        return (Volunteer) currentUser;
    }

    private VolunteerTask requireTask() {
        VolunteerTask t = view.getSelectedTask();
        if (t == null) throw new IllegalStateException("Select a task first");
        return t;
    }

    private VolunteerAssignment requireAssignment() {
        VolunteerAssignment a = view.getSelectedAssignment();
        if (a == null) throw new IllegalStateException("Select an assignment first");
        return a;
    }

    public void refresh() {
        view.setSkillChoices(lookupService.getActiveSkills());
        view.displayAvailableTasks(service.getTasks());
        if (isAdmin()) {
            List<Event> choices = new ArrayList<>();
            for (Event e : events.get()) if (!"CANCELLED".equals(e.getStatus())) choices.add(e);
            view.setEventChoices(choices);
            view.displayAssignments(service.getAssignments());
        } else {
            view.displayAssignments(service.getAssignmentsFor(volunteer()));
            view.displayProfile(volunteer());
        }
    }

    private void addSkill() {
        Skill s = view.getChosenSkill();
        if (s == null) throw new IllegalStateException("No skill selected");
        volunteer().addSkill(s);
        refresh();
        view.showStatusMessage("Skill added: " + s.getName());
    }

    private void addAvailability() {
        String slot = view.getAvailabilityInput();
        if (slot.isEmpty()) throw new IllegalArgumentException("Enter an availability slot first");
        volunteer().addAvailability(slot);
        view.clearAvailability();
        refresh();
        view.showStatusMessage("Availability added");
    }

    private void addPreference() {
        String p = view.getPreferenceInput();
        if (p.isEmpty()) throw new IllegalArgumentException("Enter a preference first");
        volunteer().addPreference(p);
        view.clearPreference();
        refresh();
        view.showStatusMessage("Preference added");
    }

    private void staffSelected() {
        if (!isAdmin()) throw new IllegalStateException("Only an admin can staff tasks");
        VolunteerTask t = requireTask();
        List<VolunteerAssignment> made = facade.staffTask(t);                       // FACADE
        refresh();
        StringBuilder sb = new StringBuilder("Auto-staffed '" + t.getTitle() + "': " + made.size() + " new assignment(s)\n");
        for (VolunteerAssignment a : made) sb.append(" - ").append(a.getVolunteer().getFullName()).append("\n");
        view.displayText(sb.toString());
        view.showStatusMessage(made.size() + " volunteer(s) assigned - slots " + t.getFilledSlots() + "/" + t.getMaxSlots());
    }

    private void createTask() {
        if (!isAdmin()) throw new IllegalStateException("Only an admin can create tasks");
        VolunteerTask t = service.createTask(view.getTaskTitleInput(), view.getSelectedSkills(),
                Ui.parseDate(view.getTaskDateInput()), view.getSlotsInput());
        t.setEvent(view.getSelectedEventInput());                                   // null = not for an event
        view.clearCreateForm();
        refresh();
        view.showStatusMessage("Task created: " + t.getTitle()
                + (t.getEvent() == null ? "" : " (for " + t.getEvent().getTitle() + ")"));
    }

    public void applyForTask(Volunteer v, VolunteerTask t) {
        v.applyForTask(t);
        VolunteerAssignment a = service.assign(v, t);
        a.confirm();
        refresh();
        view.showStatusMessage("Assignment #" + a.getAssignmentId() + " confirmed for '" + t.getTitle() + "'");
    }

    public void recordHours(VolunteerAssignment a, double hrs) {
        if (!"CONFIRMED".equals(a.getStatus())) throw new IllegalStateException("Only confirmed assignments can log hours");
        a.getVolunteer().logHours(a, hrs);
        refresh();
        view.showStatusMessage(hrs + " hours recorded (total " + a.getVolunteer().getTotalHours() + ")");
    }

    private void cancelSelectedAssignment() {
        VolunteerAssignment a = requireAssignment();
        if ("CANCELLED".equals(a.getStatus())) throw new IllegalStateException("Already cancelled");
        if (!isAdmin() && a.getVolunteer() != currentUser) throw new IllegalStateException("Not your assignment");
        if (!view.confirm("Cancel this assignment?")) return;
        a.cancel();
        refresh();
        view.showStatusMessage("Assignment cancelled - the slot is free again");
    }

    public void requestCertificate(Volunteer v) {
        view.displayCertificate(service.issueCertificate(v));                       // TEMPLATE METHOD inside
    }
}