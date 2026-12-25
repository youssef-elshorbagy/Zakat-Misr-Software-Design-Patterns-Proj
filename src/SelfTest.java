import beneficiary.AidDistribution;
import beneficiary.BeneficiaryService;
import beneficiary.BeneficiaryServiceProxy;
import beneficiary.IBeneficiaryService;
import beneficiary.Need;
import communication.CommunicationService;
import communication.FacebookAdapter;
import communication.SMSStrategy;
import communication.SocialMediaStrategy;
import core.CharityFacade;
import document.DocumentGenerator;
import document.TaxReceipt;
import document.VolunteerCertificate;
import donation.Donation;
import event.CheckInCommand;
import event.Event;
import event.EventCommandInvoker;
import event.EventRegistration;
import event.EventService;
import event.RegisterAttendeeCommand;
import event.SendReminderCommand;
import external.FacebookGraphApi;
import iterator.Iterator;
import lookup.DonationCategory;
import lookup.EventType;
import lookup.LookupService;
import lookup.NeedCategory;
import lookup.PaymentMethod;
import lookup.ResourceType;
import lookup.Skill;
import observer.AuditLogObserver;
import observer.DonationService;
import observer.NotificationObserver;
import payment.ChequeAdapter;
import payment.InKindAdapter;
import payment.OnlineGatewayAdapter;
import presentation.AdminController;
import presentation.AdminView;
import users.Admin;
import users.Beneficiary;
import users.Donor;
import users.Registration;
import users.User;
import users.UserService;
import users.Volunteer;
import volunteer.VolunteerAssignment;
import volunteer.VolunteerCollection;
import volunteer.VolunteerService;
import volunteer.VolunteerTask;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/** Headless checks of the business rules and design patterns (no UI). Run:  java SelfTest */
public class SelfTest {

    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name);
    }

    static boolean throwsIllegal(Runnable r) {
        try { r.run(); return false; } catch (IllegalArgumentException | IllegalStateException e) { return true; }
    }

    static boolean denied(Runnable r) {
        try { r.run(); return false; } catch (SecurityException e) { return true; }
    }

    static Registration reg(String role, String email) {
        Registration r = new Registration();
        r.role = role; r.fullName = "Test " + role; r.email = email; r.phone = "01000000000"; r.password = "secret1";
        r.address = "Cairo"; r.preferredChannel = "sms";
        r.nationalId = "29001011234567"; r.familySize = 4; r.monthlyIncome = 2000;
        return r;
    }

    static Date nextDay(int calendarDay) {
        Calendar c = Calendar.getInstance();
        do { c.add(Calendar.DAY_OF_MONTH, 1); } while (c.get(Calendar.DAY_OF_WEEK) != calendarDay);
        return c.getTime();
    }

    static int count(Iterator<?> it) {
        int n = 0;
        while (it.hasNext()) { it.next(); n++; }
        return n;
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        VolunteerService vs = new VolunteerService();
        BeneficiaryService bs = new BeneficiaryService();
        UserService users = new UserService(vs, bs);
        DonationService ds = new DonationService();
        EventService es = new EventService();
        LookupService lookup = new LookupService();
        AuditLogObserver audit = new AuditLogObserver();
        ds.attach(new NotificationObserver());
        ds.attach(audit);
        es.attach(audit);

        System.out.println("\n== User CRUD ==");
        User donor = users.createAccount(reg("Donor", "d@x.com"));
        check("create donor", users.getAll().size() == 1);
        check("duplicate e-mail rejected", throwsIllegal(() -> users.createAccount(reg("Donor", "D@X.com"))));
        Registration bad = reg("Donor", "bad");
        check("invalid e-mail rejected", throwsIllegal(() -> users.createAccount(bad)));
        check("login ok", users.authenticate("d@x.com", "secret1") == donor);
        check("login wrong password", users.authenticate("d@x.com", "nope") == null);
        donor.updateProfile("New Name", "01111111111");
        users.update(donor);
        check("update profile", donor.getFullName().equals("New Name"));
        check("short password rejected", throwsIllegal(() -> donor.changePassword("123")));
        donor.changePassword("newpass1");
        check("new password works", users.authenticate("d@x.com", "newpass1") == donor);
        User tmp = users.createAccount(reg("Volunteer", "v@x.com"));
        users.delete(tmp);
        check("delete user (also from volunteer registry)", users.getAll().size() == 1 && vs.getVolunteers().isEmpty());

        System.out.println("\n== Lookup CRUD ==");
        DonationCategory zakatCat = new DonationCategory(1, "ZKT", "Zakat", true);
        lookup.create(zakatCat);
        Skill teach = new Skill(2, "TCH", "Teaching", "tutoring");
        lookup.create(teach);
        check("create + read", lookup.readAll().size() == 2);
        check("duplicate id rejected", throwsIllegal(() -> lookup.create(new Skill(2, "X", "X", "x"))));
        lookup.update(new Skill(2, "TCH", "Teaching & Tutoring", "tutoring"));
        check("update in place (same object)", teach.getName().equals("Teaching & Tutoring"));
        lookup.delete(1);
        check("delete", lookup.readAll().size() == 1);
        check("delete missing rejected", throwsIllegal(() -> lookup.delete(99)));
        DonationCategory sadaqahCat = new DonationCategory(3, "SDQ", "Sadaqah", false);

        System.out.println("\n== Donations (Factory / Decorator / Observer / Strategy) ==");
        Donor d = (Donor) donor;
        Donation z = ds.processDonation("zakat", d, 5000);
        Donation s = ds.processDonation("sadaqah", d, 300, "Ramadan", 1, true, 3);
        Donation k = ds.processDonation("inkind", d, 800, "Blankets", 10, false, 0);
        check("history has 3", d.getDonationHistory().size() == 3);
        check("anonymous hides name", !s.getDescription().contains(d.getFullName()) && s.getDescription().contains("Anonymous"));
        check("recurring in description", s.getDescription().contains("Recurring every 3"));
        check("in-kind item and quantity", k.getDescription().contains("10 x Blankets"));
        check("negative amount rejected", throwsIllegal(() -> ds.processDonation("zakat", d, -5)));
        check("unknown type rejected", throwsIllegal(() -> ds.processDonation("gold", d, 5)));
        check("observer: audit log got DONATION_RECEIVED", audit.getEntries().contains("DONATION_RECEIVED"));

        System.out.println("\n== ADAPTER (payments + messaging) ==");
        ds.processDonation("zakat", d, 100);
        check("ONLINE routed to OnlineGatewayAdapter (Paymob)", ds.getPaymentProcessor() instanceof OnlineGatewayAdapter);
        Donation chq = ds.processDonation("sadaqah", d, 250, null, 1, false, 0, sadaqahCat, PaymentMethod.CHEQUE);
        check("CHEQUE routed to ChequeAdapter (bank)", ds.getPaymentProcessor() instanceof ChequeAdapter
                && chq.getPaymentMethod() == PaymentMethod.CHEQUE);
        ds.processDonation("inkind", d, 400, "Rice", 20, false, 0);
        check("in-kind routed to InKindAdapter (warehouse)", ds.getPaymentProcessor() instanceof InKindAdapter);
        check("decorated donation keeps payment method", s.getPaymentMethod() == PaymentMethod.ONLINE);
        check("in-kind paid ONLINE rejected", throwsIllegal(() ->
                ds.processDonation("inkind", d, 50, "Rice", 1, false, 0, null, PaymentMethod.ONLINE)));
        check("money donation as IN_KIND rejected", throwsIllegal(() ->
                ds.processDonation("zakat", d, 50, null, 1, false, 0, null, PaymentMethod.IN_KIND)));
        int before = d.getDonationHistory().size();
        check("declined card (over Paymob limit) not recorded",
                throwsIllegal(() -> ds.processDonation("sadaqah", d, 2_000_000)) && d.getDonationHistory().size() == before);
        check("online refund through adapter", ds.getProcessorFor(PaymentMethod.ONLINE).refund(z)
                && !ds.getProcessorFor(PaymentMethod.ONLINE).refund(z));
        check("cheque refund (reversal) through adapter", ds.getProcessorFor(PaymentMethod.CHEQUE).refund(chq));
        check("in-kind refund returns goods", ds.getProcessorFor(PaymentMethod.IN_KIND).refund(k));
        List<String> smsCalls = new ArrayList<>();
        new SMSStrategy((phone, text) -> smsCalls.add(phone)).sendNotification(d, "hi");
        check("SMSStrategy sends through its SmsGateway", smsCalls.equals(Arrays.asList(d.getPhone())));
        check("default SMS gateway = TwilioSmsAdapter", new SMSStrategy().sendNotification(d, "hello"));
        check("FacebookAdapter adapts Graph API", new FacebookAdapter(new FacebookGraphApi()).post("Ramadan campaign")
                && new SocialMediaStrategy().sendNotification(d, "hello"));
        List<String> posts = new ArrayList<>();
        FacebookGraphApi recorder = new FacebookGraphApi() {
            @Override public String publishToPage(String pageId, String json) { posts.add(json); return "{\"error\":{}}"; }
        };
        check("Facebook post is JSON text, and an error answer is a failure",
                !new FacebookAdapter(recorder).post("Say \"hi\"\nnow") && posts.equals(Arrays.asList("{\"message\":\"Say \\\"hi\\\"\\nnow\"}")));

        System.out.println("\n== Volunteers (ITERATOR) ==");
        Volunteer sara = (Volunteer) users.createAccount(reg("Volunteer", "s@x.com"));
        Volunteer hany = (Volunteer) users.createAccount(reg("Volunteer", "h@x.com"));
        sara.addSkill(teach);
        VolunteerTask t = vs.createTask("Teach", Arrays.asList(teach), new Date(), 1);
        check("match by skill", count(vs.matchVolunteers(t)) == 1);
        VolunteerAssignment a = vs.assign(sara, t);
        a.confirm();
        check("task full after assignment", t.isFull());
        check("full task rejected", throwsIllegal(() -> vs.assign(sara, t)));
        a.cancel();
        check("cancel frees the slot", !t.isFull());
        check("missing skill rejected", throwsIllegal(() -> vs.assign(hany, t)));
        VolunteerAssignment a2 = vs.assign(sara, t);
        a2.confirm();
        check("duplicate application rejected", throwsIllegal(() -> vs.assign(sara, t)));
        sara.logHours(a2, 12);
        check("certificate after 10h", sara.getCertificates().size() == 1);
        check("invalid hours rejected", throwsIllegal(() -> sara.logHours(a2, 0)));

        VolunteerService vs2 = new VolunteerService();
        Volunteer satOnly = new Volunteer(901, "Sat Only", "a@x.com", "0100", "secret1");
        Volunteer monOnly = new Volunteer(902, "Mon Only", "b@x.com", "0100", "secret1");
        Volunteer cook = new Volunteer(903, "Cook", "c@x.com", "0100", "secret1");
        Volunteer noSkill = new Volunteer(904, "No Skill", "e@x.com", "0100", "secret1");
        for (Volunteer v : Arrays.asList(satOnly, monOnly, cook)) v.addSkill(teach);
        satOnly.addAvailability("Saturday 10:00-16:00");
        monOnly.addAvailability("Monday 09:00-12:00");
        cook.addPreference("cooking");
        for (Volunteer v : Arrays.asList(satOnly, monOnly, cook, noSkill)) vs2.registerVolunteer(v);
        VolunteerTask satTask = vs2.createTask("Teach kids", Arrays.asList(teach), nextDay(Calendar.SATURDAY), 5);
        Iterator<Volunteer> it = vs2.matchVolunteers(satTask);
        check("skill-match iterator: skills + availability + preferences (CR7)", it.hasNext() && it.next() == satOnly && !it.hasNext());
        cook.addPreference("teach");
        check("iterator picks up a matching preference", count(vs2.matchVolunteers(satTask)) == 2);
        VolunteerCollection coll = new VolunteerCollection();
        coll.add(satOnly); coll.add(noSkill);
        check("plain createIterator() walks all", count(coll.createIterator()) == 2);
        check("iterator next() past the end throws", throwsNoSuch(coll.createSkillMatchIterator(satTask)));

        System.out.println("\n== TEMPLATE METHOD ==");
        List<String> calls = new ArrayList<>();
        DocumentGenerator probe = new DocumentGenerator("probe") {
            @Override protected void loadData() { calls.add("loadData"); }
            @Override protected void buildHeader() { calls.add("buildHeader"); }
            @Override protected void buildBody() { calls.add("buildBody"); }
            @Override protected void buildFooter() { calls.add("buildFooter"); }
            @Override protected String export() { calls.add("export"); return "x"; }
        };
        probe.generate();
        check("generate() runs the steps in order",
                calls.equals(Arrays.asList("loadData", "buildHeader", "buildBody", "buildFooter", "export")));
        Donation taxable = ds.processDonation("zakat", d, 1000, null, 1, false, 0, zakatCat, PaymentMethod.ONLINE);
        String tax = new TaxReceipt(taxable).generate();
        check("TaxReceipt for tax-deductible category (CR4)", tax.contains("TAX-" + taxable.getDonationId()) && tax.contains("tax deductible"));
        check("TaxReceipt rejected for non-deductible category", throwsIllegal(() -> new TaxReceipt(chq).generate()));
        check("TaxReceipt rejected without category", throwsIllegal(() -> new TaxReceipt(s).generate()));
        check("VolunteerCertificate overrides footer hook", new VolunteerCertificate(sara).generate().contains("volunteer office"));
        check("VolunteerCertificate needs hours", throwsIllegal(() -> new VolunteerCertificate(hany).generate()));
        check("issueCertificate uses the template", vs.issueCertificate(sara).contains("CERTIFICATE OF APPRECIATION"));

        System.out.println("\n== Events (COMMAND) ==");
        Event e = new Event(es.nextEventId(), "Iftar", EventType.FUNDRAISER, new Date(), "Cairo", 1);
        es.createEvent(e);
        check("register before open rejected", throwsIllegal(() -> es.registerAttendee(e, donor)));
        es.openRegistration(e);
        EventRegistration r1 = es.registerAttendee(e, donor);
        check("duplicate registration rejected", throwsIllegal(() -> es.registerAttendee(e, donor)));
        check("full event rejected", throwsIllegal(() -> es.registerAttendee(e, sara)));
        es.checkInAttendee(r1);
        check("check-in", r1.isAttended());
        es.cancelRegistration(r1);
        check("cancel registration frees seat", !e.isFull());
        check("check-in after cancel rejected", throwsIllegal(() -> es.checkInAttendee(r1)));
        es.cancelEvent(e);
        check("cancelled event cannot open", throwsIllegal(() -> es.openRegistration(e)));

        EventCommandInvoker inv = new EventCommandInvoker();
        Event w = new Event(es.nextEventId(), "Workshop", EventType.WORKSHOP, new Date(), "Giza", 1);
        es.createEvent(w);
        es.openRegistration(w);
        RegisterAttendeeCommand regCmd = new RegisterAttendeeCommand(es, w, sara);
        inv.run(regCmd);
        check("RegisterAttendeeCommand registers", regCmd.getRegistration() != null && w.isFull());
        check("observer: audit log got ATTENDEE_REGISTERED", audit.getEntries().contains("ATTENDEE_REGISTERED"));
        inv.run(new CheckInCommand(es, regCmd.getRegistration().getRegistrationId()));
        check("CheckInCommand marks attended", regCmd.getRegistration().isAttended());
        inv.undoLast();
        check("undoLast reverses check-in", !regCmd.getRegistration().isAttended());
        inv.undoLast();
        check("undoLast reverses registration (cancelled, seat free)", regCmd.getRegistration().isCancelled() && !w.isFull());
        check("undo with empty history rejected", throwsIllegal(inv::undoLast));
        RegisterAttendeeCommand full = new RegisterAttendeeCommand(es, w, hany);
        inv.run(full);
        check("failed command is not added to history",
                throwsIllegal(() -> inv.run(new RegisterAttendeeCommand(es, w, donor))) && inv.getHistorySize() == 1);
        inv.run(new SendReminderCommand(es, w.getEventId()));
        inv.undoLast();
        check("SendReminderCommand undo is a harmless no-op", inv.getHistorySize() == 1);
        inv.schedule(new SendReminderCommand(es, w.getEventId()), new Date(System.currentTimeMillis() - 1000));
        for (int i = 0; i < 40 && inv.getHistorySize() < 2; i++) Thread.sleep(50);
        check("scheduled command runs at its time", inv.getHistorySize() == 2 && inv.getScheduled().isEmpty());

        System.out.println("\n== Beneficiaries & aid ==");
        Beneficiary fatma = (Beneficiary) users.createAccount(reg("Beneficiary", "f@x.com"));
        Registration rich = reg("Beneficiary", "r@x.com"); rich.monthlyIncome = 50000;
        Beneficiary rb = (Beneficiary) users.createAccount(rich);
        check("eligible", bs.verifyEligibility(fatma));
        check("not eligible", !bs.verifyEligibility(rb));
        Need medical = new Need(bs.nextNeedId(), NeedCategory.MEDICAL, "HIGH", 4000);
        Need food = new Need(bs.nextNeedId(), NeedCategory.FOOD, "LOW", 1500);
        bs.registerNeed(fatma, medical);
        bs.registerNeed(fatma, food);
        check("ineligible cannot submit", throwsIllegal(() -> bs.registerNeed(rb, new Need(99, NeedCategory.FOOD, "LOW", 10))));
        Donation z2 = ds.processDonation("zakat", d, 5000);
        Donation k2 = ds.processDonation("inkind", d, 800, "Blankets", 10, false, 0);
        AidDistribution aid1 = bs.distributeAid(z2, medical);
        check("need fully funded", medical.isFulfilled() && aid1.getAmount() == 4000);
        check("donation remainder tracked", bs.getAvailable(z2) == 1000);
        AidDistribution aid2 = bs.distributeAid(z2, food);
        check("remainder used for partial aid", aid2.getAmount() == 1000 && !food.isFulfilled() && food.getRemaining() == 500);
        check("donation cannot be reused", throwsIllegal(() -> bs.distributeAid(z2, food)));
        AidDistribution aid3 = bs.distributeAid(k2, food);
        check("second donation completes need", food.isFulfilled());
        check("goods donation -> ResourceType.GOODS", aid3.getResourceType() == ResourceType.GOODS
                && aid1.getResourceType() == ResourceType.CASH);
        check("fulfilled need rejected", throwsIllegal(() -> bs.distributeAid(s, food)));
        check("impact report", bs.evaluateImpact(fatma).contains("2 of 2"));

        System.out.println("\n== STATE (aid distribution) ==");
        check("new aid is PENDING", "PENDING".equals(aid1.getStatus()));
        check("Pending: confirm receipt illegal", throwsIllegal(aid1::confirmReceipt));
        check("Pending: deliver illegal", throwsIllegal(aid1::deliver));
        aid1.approve();
        check("Pending -> Approved", "APPROVED".equals(aid1.getStatus()));
        check("Approved: approve again illegal", throwsIllegal(aid1::approve));
        aid1.deliver();
        check("Approved -> Delivered", "DELIVERED".equals(aid1.getStatus()));
        check("Delivered: cancel illegal", throwsIllegal(aid1::cancel));
        aid1.confirmReceipt();
        check("Delivered -> Confirmed", "CONFIRMED".equals(aid1.getStatus()));
        check("Confirmed: every transition illegal", throwsIllegal(aid1::cancel) && throwsIllegal(aid1::approve)
                && throwsIllegal(aid1::deliver) && throwsIllegal(aid1::confirmReceipt));
        aid3.cancel();
        check("Pending -> Cancelled releases funds", "CANCELLED".equals(aid3.getStatus()) && !food.isFulfilled()
                && food.getRemaining() == 500 && bs.getAvailable(k2) == 800);
        check("Cancelled: every transition illegal", throwsIllegal(aid3::approve) && throwsIllegal(aid3::cancel));
        aid2.approve();
        aid2.cancel();
        check("Approved -> Cancelled", "CANCELLED".equals(aid2.getStatus()) && bs.getAvailable(z2) == 1000);

        System.out.println("\n== PROXY ==");
        Admin admin = (Admin) users.createAccount(reg("Admin", "admin@x.com"));
        IBeneficiaryService asDonor = new BeneficiaryServiceProxy(bs, donor);
        IBeneficiaryService asVolunteer = new BeneficiaryServiceProxy(bs, sara);
        IBeneficiaryService asFatma = new BeneficiaryServiceProxy(bs, fatma);
        IBeneficiaryService asAdmin = new BeneficiaryServiceProxy(bs, admin);
        check("proxy denies a Donor", denied(() -> asDonor.verifyEligibility(fatma)) && denied(() -> asDonor.evaluateImpact(fatma)));
        check("proxy denies a Volunteer", denied(() -> asVolunteer.getAllNeeds()));
        check("proxy denies nobody logged in", denied(() -> new BeneficiaryServiceProxy(bs, null).evaluateImpact(fatma)));
        check("beneficiary may act on herself", asFatma.verifyEligibility(fatma));
        check("beneficiary may not act on others", denied(() -> asFatma.evaluateImpact(rb)));
        check("beneficiary may not distribute aid", denied(() -> asFatma.distributeAid(k2, food)));
        String own = asFatma.evaluateImpact(fatma);
        check("non-admin sees masked national id", own.contains("**********4567") && !own.contains("29001011234567"));
        check("admin sees real national id", asAdmin.evaluateImpact(fatma).contains("29001011234567"));
        check("admin may distribute through proxy", asAdmin.distributeAid(k2, food).getAmount() == 800);

        System.out.println("\n== FACADE ==");
        CharityFacade facade = new CharityFacade(ds, asAdmin, vs2, new CommunicationService());
        Donation viaFacade = facade.makeDonation("sadaqah", d, 700);
        check("makeDonation goes through DonationService", d.getDonationHistory().contains(viaFacade));
        Need edu = new Need(bs.nextNeedId(), NeedCategory.EDUCATION, "MEDIUM", 300);
        bs.registerNeed(fatma, edu);
        AidDistribution viaFacadeAid = facade.fulfilNeed(viaFacade, edu);
        check("fulfilNeed distributes via (proxied) service", edu.isFulfilled() && viaFacadeAid.getAmount() == 300);
        check("fulfilNeed denied for a donor's facade", denied(() ->
                new CharityFacade(ds, asDonor, vs2, new CommunicationService()).fulfilNeed(viaFacade, edu)));
        VolunteerTask oneSlot = vs2.createTask("Teach adults", Arrays.asList(teach), nextDay(Calendar.SATURDAY), 1);
        List<VolunteerAssignment> staffed = facade.staffTask(oneSlot);
        check("staffTask fills the free slots from the matches", staffed.size() == 1 && oneSlot.isFull()
                && "CONFIRMED".equals(staffed.get(0).getStatus()));

        System.out.println("\n== Admin (UserService + AdminController) ==");
        users.deactivate(donor.getUserId());
        check("deactivated user cannot log in", users.authenticate("d@x.com", "newpass1") == null);
        users.activate(donor.getUserId());
        check("re-activated user can log in", users.authenticate("d@x.com", "newpass1") == donor);
        User asVol = users.changeRole(hany.getUserId(), "Donor");
        check("changeRole Volunteer -> Donor keeps login", asVol instanceof Donor
                && users.authenticate("h@x.com", "secret1") == asVol && !vs.getVolunteers().contains(hany));
        check("changeRole to Beneficiary rejected", throwsIllegal(() -> users.changeRole(asVol.getUserId(), "Beneficiary")));
        check("cannot deactivate the last admin", throwsIllegal(() -> users.deactivate(admin.getUserId())));
        AdminView av = new AdminView();
        AdminController ac = new AdminController(admin, av, users, asAdmin, lookup);
        ac.approveAid(viaFacadeAid);
        check("AdminController.approveAid uses the state machine", "APPROVED".equals(viaFacadeAid.getStatus()));
        ac.generateReport("impact");
        check("AdminController.generateReport runs", true);

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
        System.exit(0);
    }

    static boolean throwsNoSuch(Iterator<?> it) {
        while (it.hasNext()) it.next();
        try { it.next(); return false; } catch (java.util.NoSuchElementException e) { return true; }
    }
}
