package core;

import beneficiary.AidDistribution;
import beneficiary.ApprovedState;
import beneficiary.BeneficiaryService;
import beneficiary.CancelledState;
import beneficiary.ConfirmedState;
import beneficiary.DeliveredState;
import beneficiary.Need;
import donation.AnonymousDonation;
import donation.Donation;
import donation.DonationDecorator;
import donation.DonationFactory;
import donation.InKindDonation;
import donation.RecurringDonation;
import donation.SadaqahDonation;
import donation.ZakatDonation;
import event.Event;
import event.EventRegistration;
import event.EventService;
import lookup.DonationCategory;
import lookup.EventType;
import lookup.LookupItem;
import lookup.LookupService;
import lookup.NeedCategory;
import lookup.PaymentMethod;
import lookup.ResourceType;
import lookup.Skill;
import observer.DonationService;
import users.Admin;
import users.Beneficiary;
import users.Donor;
import users.User;
import users.UserService;
import users.Volunteer;
import volunteer.VolunteerAssignment;
import volunteer.VolunteerService;
import volunteer.VolunteerTask;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Saves the data of all services to the SQLite database and loads it back when the program starts.
 * All SQL goes through the DatabaseManager SINGLETON.
 */
public class DataStore {

    private static final String[] TABLES = {
        "lookup (id INTEGER PRIMARY KEY, type TEXT, code TEXT, name TEXT, description TEXT, tax_deductible INTEGER, "
                + "active INTEGER, deleted INTEGER)",
        "users (id INTEGER PRIMARY KEY, role TEXT, name TEXT, email TEXT, phone TEXT, password_hash TEXT, active INTEGER, "
                + "deleted INTEGER, role_level INTEGER, address TEXT, channel TEXT, national_id TEXT, family_size INTEGER, "
                + "monthly_income REAL)",
        "volunteer_skills (volunteer_id INTEGER, skill_id INTEGER)",
        "volunteer_availability (volunteer_id INTEGER, slot TEXT)",
        "volunteer_preferences (volunteer_id INTEGER, preference TEXT)",
        "donations (id INTEGER PRIMARY KEY, donor_id INTEGER, type TEXT, amount REAL, date TEXT, category_id INTEGER, "
                + "method TEXT, campaign TEXT, item TEXT, quantity INTEGER, anonymous INTEGER, recurring_months INTEGER)",
        "events (id INTEGER PRIMARY KEY, title TEXT, type TEXT, date TEXT, location TEXT, capacity INTEGER, status TEXT)",
        "registrations (id INTEGER PRIMARY KEY, ticket TEXT, event_id INTEGER, user_id INTEGER, attended INTEGER, "
                + "cancelled INTEGER)",
        "tasks (id INTEGER PRIMARY KEY, title TEXT, event_id INTEGER, date TEXT, max_slots INTEGER)",
        "task_skills (task_id INTEGER, skill_id INTEGER)",
        "assignments (id INTEGER PRIMARY KEY, volunteer_id INTEGER, task_id INTEGER, hours REAL, status TEXT)",
        "needs (id INTEGER PRIMARY KEY, beneficiary_id INTEGER, category TEXT, urgency TEXT, amount REAL)",
        "aid_distributions (id INTEGER PRIMARY KEY, donation_id INTEGER, need_id INTEGER, amount REAL, resource TEXT, "
                + "date TEXT, status TEXT)",
        "audit_log (type TEXT, message TEXT, date TEXT)"          // written directly by AuditLogObserver
    };

    private final DatabaseManager db = DatabaseManager.getInstance();
    private final UserService users;
    private final DonationService donations;
    private final VolunteerService volunteers;
    private final EventService events;
    private final BeneficiaryService beneficiaries;
    private final LookupService lookup;
    private String lastSaved = "";

    public DataStore(UserService users, DonationService donations, VolunteerService volunteers, EventService events,
                     BeneficiaryService beneficiaries, LookupService lookup) {
        this.users = users;
        this.donations = donations;
        this.volunteers = volunteers;
        this.events = events;
        this.beneficiaries = beneficiaries;
        this.lookup = lookup;
    }

    // ------------------------------------------------------------------ save

    /** Writes everything to the database, but only if something changed since the last save. */
    public synchronized void save() {
        if (!db.isOpen()) return;
        Map<String, List<Object[]>> tables = collect();
        StringBuilder text = new StringBuilder();
        for (List<Object[]> rows : tables.values()) for (Object[] row : rows) text.append(Arrays.toString(row));
        if (text.toString().equals(lastSaved)) return;
        if (db.saveTables(tables)) {
            lastSaved = text.toString();
            System.out.println("[DB] changes saved to zakat.db");
        }
    }

    private Map<String, List<Object[]>> collect() {
        Map<String, List<Object[]>> t = new LinkedHashMap<>();
        for (String table : TABLES) t.put(table.substring(0, table.indexOf(' ')), new ArrayList<>());
        t.remove("audit_log");

        // Deleted users, lookup values and needs are kept (deleted = 1) while a donation, ticket or aid still uses them.
        Map<Integer, User> allUsers = new LinkedHashMap<>();
        for (User u : users.getAll()) allUsers.put(u.getUserId(), u);
        Map<Integer, LookupItem> allLookup = new LinkedHashMap<>();
        for (LookupItem i : lookup.getItems()) allLookup.put(i.getId(), i);
        Map<Integer, Need> allNeeds = new LinkedHashMap<>();
        for (Need n : beneficiaries.getAllNeeds()) allNeeds.put(n.getNeedId(), n);

        for (Donation d : donations.getAllDonations()) {
            allUsers.putIfAbsent(d.getDonor().getUserId(), d.getDonor());
            if (d.getCategory() != null) allLookup.putIfAbsent(d.getCategory().getId(), d.getCategory());
            Donation real = d;                                    // look inside the DECORATORs
            boolean anonymous = false;
            Integer months = null;
            while (real instanceof DonationDecorator) {
                if (real instanceof AnonymousDonation) anonymous = true;
                if (real instanceof RecurringDonation) months = ((RecurringDonation) real).getFrequencyMonths();
                real = ((DonationDecorator) real).getWrappedDonation();
            }
            InKindDonation goods = real instanceof InKindDonation ? (InKindDonation) real : null;
            t.get("donations").add(new Object[]{d.getDonationId(), d.getDonor().getUserId(),
                    real instanceof ZakatDonation ? "zakat" : goods != null ? "inkind" : "sadaqah",
                    real.getAmount(), text(d.getDate()), d.getCategory() == null ? null : d.getCategory().getId(),
                    d.getPaymentMethod() == null ? null : d.getPaymentMethod().name(),
                    real instanceof SadaqahDonation ? ((SadaqahDonation) real).getCampaignName() : null,
                    goods == null ? null : goods.getItemName(), goods == null ? null : goods.getQuantity(),
                    bit(anonymous), months});
        }
        for (Event e : events.getEvents()) {
            t.get("events").add(new Object[]{e.getEventId(), e.getTitle(), e.getEventType().name(), text(e.getEventDate()),
                    e.getLocation(), e.getCapacity(), e.getStatus()});
        }
        for (EventRegistration r : events.getRegistrations()) {
            allUsers.putIfAbsent(r.getUser().getUserId(), r.getUser());
            t.get("registrations").add(new Object[]{r.getRegistrationId(), r.getTicketNo(), r.getEvent().getEventId(),
                    r.getUser().getUserId(), bit(r.isAttended()), bit(r.isCancelled())});
        }
        for (VolunteerTask k : volunteers.getTasks()) {
            t.get("tasks").add(new Object[]{k.getTaskId(), k.getTitle(), k.getEvent() == null ? null : k.getEvent().getEventId(),
                    text(k.getTaskDate()), k.getMaxSlots()});
            for (Skill s : k.getRequiredSkills()) {
                allLookup.putIfAbsent(s.getId(), s);
                t.get("task_skills").add(new Object[]{k.getTaskId(), s.getId()});
            }
        }
        for (VolunteerAssignment a : volunteers.getAssignments()) {
            t.get("assignments").add(new Object[]{a.getAssignmentId(), a.getVolunteer().getUserId(), a.getTask().getTaskId(),
                    a.getHoursWorked(), a.getStatus()});
        }
        for (AidDistribution a : beneficiaries.getDistributions()) {
            allNeeds.putIfAbsent(a.getNeed().getNeedId(), a.getNeed());
            t.get("aid_distributions").add(new Object[]{a.getDistributionId(), a.getDonation().getDonationId(),
                    a.getNeed().getNeedId(), a.getAmount(), a.getResourceType().name(), text(a.getDistributionDate()),
                    a.getStatus()});
        }
        for (Need n : allNeeds.values()) {
            Beneficiary owner = beneficiaries.getOwner(n);
            t.get("needs").add(new Object[]{n.getNeedId(), owner == null ? null : owner.getUserId(), n.getCategory().name(),
                    n.getUrgency(), n.getAmountRequired()});
        }
        Collection<User> current = users.getAll();
        for (User u : allUsers.values()) {
            Donor d = u instanceof Donor ? (Donor) u : null;
            Beneficiary b = u instanceof Beneficiary ? (Beneficiary) u : null;
            t.get("users").add(new Object[]{u.getUserId(), u.getRole(), u.getFullName(), u.getEmail(), u.getPhone(),
                    u.getPasswordHash(), bit(u.isActive()), bit(!current.contains(u)),
                    u instanceof Admin ? ((Admin) u).getRoleLevel() : null,
                    d == null ? null : d.getAddress(), d == null ? null : d.getPreferredChannel(),
                    b == null ? null : b.getNationalId(), b == null ? null : b.getFamilySize(),
                    b == null ? null : b.getMonthlyIncome()});
            if (u instanceof Volunteer) {
                Volunteer v = (Volunteer) u;
                for (Skill s : v.getSkills()) {
                    allLookup.putIfAbsent(s.getId(), s);
                    t.get("volunteer_skills").add(new Object[]{v.getUserId(), s.getId()});
                }
                for (String s : v.getAvailability()) t.get("volunteer_availability").add(new Object[]{v.getUserId(), s});
                for (String p : v.getPreferences()) t.get("volunteer_preferences").add(new Object[]{v.getUserId(), p});
            }
        }
        for (LookupItem i : allLookup.values()) {
            boolean skill = i instanceof Skill;
            t.get("lookup").add(new Object[]{i.getId(), skill ? "Skill" : "DonationCategory", i.getCode(), i.getName(),
                    skill ? ((Skill) i).getDescription() : null,
                    skill ? null : bit(((DonationCategory) i).isTaxDeductible()), bit(i.isActive()),
                    bit(lookup.findById(i.getId()) == null)});
        }
        return t;
    }

    // ------------------------------------------------------------------ load

    /** Fills the services from the database. Returns false when it is empty (first run). */
    public boolean load() {
        if (!db.isOpen()) return false;
        db.setQuiet(true);
        try {
            for (String table : TABLES) db.createTable("CREATE TABLE IF NOT EXISTS " + table);
            ResultSet first = db.executeQuery("SELECT id FROM users LIMIT 1");
            if (!first.next()) return false;
            loadAll();
            System.out.println("[DB] loaded " + users.getAll().size() + " users, " + donations.getAllDonations().size()
                    + " donations and " + events.getEvents().size() + " events from zakat.db");
            return true;
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot read zakat.db: " + e.getMessage(), e);
        } finally {
            db.setQuiet(false);
        }
    }

    private void loadAll() throws SQLException {
        Map<Integer, LookupItem> lookupById = new HashMap<>();
        ResultSet r = db.executeQuery("SELECT * FROM lookup ORDER BY id");
        while (r.next()) {
            LookupItem i = "Skill".equals(r.getString("type"))
                    ? new Skill(r.getInt("id"), r.getString("code"), r.getString("name"), r.getString("description"))
                    : new DonationCategory(r.getInt("id"), r.getString("code"), r.getString("name"), yes(r, "tax_deductible"));
            if (!yes(r, "active")) i.deactivate();
            lookupById.put(i.getId(), i);
            if (!yes(r, "deleted")) lookup.create(i);
        }

        Map<Integer, User> usersById = new HashMap<>();
        r = db.executeQuery("SELECT * FROM users ORDER BY id");
        while (r.next()) {
            int id = r.getInt("id");
            String name = r.getString("name"), email = r.getString("email"), phone = r.getString("phone");
            User u;
            switch (r.getString("role")) {
                case "Donor": u = new Donor(id, name, email, phone, "", r.getString("address"), r.getString("channel")); break;
                case "Volunteer": u = new Volunteer(id, name, email, phone, ""); break;
                case "Beneficiary": u = new Beneficiary(id, name, email, phone, "", r.getString("national_id"),
                        r.getInt("family_size"), r.getDouble("monthly_income")); break;
                default: u = new Admin(id, name, email, phone, "", r.getInt("role_level"));
            }
            u.restore(r.getString("password_hash"), yes(r, "active"));
            usersById.put(id, u);
            users.restore(u, yes(r, "deleted"));
        }
        r = db.executeQuery("SELECT * FROM volunteer_skills");
        while (r.next()) ((Volunteer) usersById.get(r.getInt("volunteer_id"))).addSkill((Skill) lookupById.get(r.getInt("skill_id")));
        r = db.executeQuery("SELECT * FROM volunteer_availability");
        while (r.next()) ((Volunteer) usersById.get(r.getInt("volunteer_id"))).addAvailability(r.getString("slot"));
        r = db.executeQuery("SELECT * FROM volunteer_preferences");
        while (r.next()) ((Volunteer) usersById.get(r.getInt("volunteer_id"))).addPreference(r.getString("preference"));

        Map<Integer, Donation> donationsById = new HashMap<>();
        r = db.executeQuery("SELECT * FROM donations ORDER BY id");
        while (r.next()) {
            User giver = usersById.get(r.getInt("donor_id"));
            Donor donor = giver instanceof Donor ? (Donor) giver : new Donor(giver);   // the donor's role was changed later
            Donation d = DonationFactory.createDonation(r.getString("type"), donor, r.getDouble("amount"));   // FACTORY
            d.restore(r.getInt("id"), date(r, "date"));
            if (d instanceof SadaqahDonation) ((SadaqahDonation) d).setCampaignName(r.getString("campaign"));
            if (d instanceof InKindDonation) {
                ((InKindDonation) d).setItemName(r.getString("item"));
                ((InKindDonation) d).setQuantity(r.getInt("quantity"));
            }
            d.setCategory((DonationCategory) lookupById.get(r.getInt("category_id")));
            if (r.getString("method") != null) d.setPaymentMethod(PaymentMethod.valueOf(r.getString("method")));
            if (yes(r, "anonymous")) d = new AnonymousDonation(d);                                            // DECORATOR
            if (r.getInt("recurring_months") > 0) d = new RecurringDonation(d, r.getInt("recurring_months")); // DECORATOR
            donationsById.put(d.getDonationId(), d);
            donations.restore(d);
        }

        Map<Integer, Event> eventsById = new HashMap<>();
        r = db.executeQuery("SELECT * FROM events ORDER BY id");
        while (r.next()) {
            Event e = new Event(r.getInt("id"), r.getString("title"), EventType.valueOf(r.getString("type")),
                    date(r, "date"), r.getString("location"), r.getInt("capacity"));
            if ("OPEN".equals(r.getString("status"))) e.openRegistration();
            if ("CANCELLED".equals(r.getString("status"))) e.cancelEvent();
            eventsById.put(e.getEventId(), e);
            events.restoreEvent(e);
        }
        r = db.executeQuery("SELECT * FROM registrations ORDER BY id");
        while (r.next()) {
            Event e = eventsById.get(r.getInt("event_id"));
            EventRegistration reg = new EventRegistration(r.getInt("id"), r.getString("ticket"), e, usersById.get(r.getInt("user_id")));
            e.addRegistration();
            if (yes(r, "attended")) reg.markAttended();
            if (yes(r, "cancelled")) reg.cancelRegistration();
            events.restoreRegistration(reg);
        }

        Map<Integer, List<Skill>> taskSkills = new HashMap<>();
        r = db.executeQuery("SELECT * FROM task_skills");
        while (r.next()) taskSkills.computeIfAbsent(r.getInt("task_id"), k -> new ArrayList<>()).add((Skill) lookupById.get(r.getInt("skill_id")));
        Map<Integer, VolunteerTask> tasksById = new HashMap<>();
        r = db.executeQuery("SELECT * FROM tasks ORDER BY id");
        while (r.next()) {
            VolunteerTask t = new VolunteerTask(r.getInt("id"), r.getString("title"),
                    taskSkills.getOrDefault(r.getInt("id"), new ArrayList<>()), date(r, "date"), r.getInt("max_slots"));
            t.setEvent(eventsById.get(r.getInt("event_id")));
            tasksById.put(t.getTaskId(), t);
            volunteers.restoreTask(t);
        }
        r = db.executeQuery("SELECT * FROM assignments ORDER BY id");
        while (r.next()) {
            Volunteer v = (Volunteer) usersById.get(r.getInt("volunteer_id"));
            VolunteerTask t = tasksById.get(r.getInt("task_id"));
            VolunteerAssignment a = new VolunteerAssignment(r.getInt("id"), v, t);
            t.reserveSlot();
            if ("CONFIRMED".equals(r.getString("status"))) a.confirm();
            if ("CANCELLED".equals(r.getString("status"))) a.cancel();
            if (r.getDouble("hours") > 0) v.logHours(a, r.getDouble("hours"));
            volunteers.restoreAssignment(a);
        }

        Map<Integer, Need> needsById = new HashMap<>();
        r = db.executeQuery("SELECT * FROM needs ORDER BY id");
        while (r.next()) {
            Need n = new Need(r.getInt("id"), NeedCategory.valueOf(r.getString("category")), r.getString("urgency"), r.getDouble("amount"));
            needsById.put(n.getNeedId(), n);
            beneficiaries.restoreNeed((Beneficiary) usersById.get(r.getInt("beneficiary_id")), n);
        }
        r = db.executeQuery("SELECT * FROM aid_distributions ORDER BY id");
        while (r.next()) {
            AidDistribution a = new AidDistribution(r.getInt("id"), r.getDouble("amount"), ResourceType.valueOf(r.getString("resource")));
            Need n = needsById.get(r.getInt("need_id"));
            a.link(donationsById.get(r.getInt("donation_id")), n);
            a.setDistributionDate(date(r, "date"));
            switch (r.getString("status")) {                                                                  // STATE
                case "APPROVED": a.setState(new ApprovedState()); break;
                case "DELIVERED": a.setState(new DeliveredState()); break;
                case "CONFIRMED": a.setState(new ConfirmedState()); break;
                case "CANCELLED": a.setState(new CancelledState()); break;
                default: break;                                   // a new distribution starts as PENDING
            }
            if (!a.isCancelled()) n.fund(a.getAmount());
            beneficiaries.restoreAid(a);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static int bit(boolean b) { return b ? 1 : 0; }
    private static boolean yes(ResultSet r, String column) throws SQLException { return r.getInt(column) == 1; }
    private static String text(Date d) { return new Timestamp(d.getTime()).toString(); }
    private static Date date(ResultSet r, String column) throws SQLException {
        return new Date(Timestamp.valueOf(r.getString(column)).getTime());
    }
}