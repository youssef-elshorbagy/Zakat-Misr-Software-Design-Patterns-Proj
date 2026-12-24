package presentation;

import beneficiary.AidDistribution;
import beneficiary.IBeneficiaryService;
import document.DonationReceipt;
import document.VolunteerCertificate;
import donation.Donation;
import lookup.LookupItem;
import lookup.LookupService;
import users.Admin;
import users.Beneficiary;
import users.Donor;
import users.User;
import users.UserService;
import users.Volunteer;

/**
 * MVC Controller - administration use cases.
 * approveAid / rejectAid drive the AidDistribution STATE machine; generateReport uses the TEMPLATE METHOD documents;
 * beneficiary data is read through IBeneficiaryService (PROXY).
 */
public class AdminController {

    private AdminView view;
    private UserService userService;
    private IBeneficiaryService beneficiaryService;
    private LookupService lookupService;
    private Admin admin;

    public AdminController(Admin admin, AdminView view, UserService userService,
                           IBeneficiaryService beneficiaryService, LookupService lookupService) {
        this.admin = admin;
        this.view = view;
        this.userService = userService;
        this.beneficiaryService = beneficiaryService;
        this.lookupService = lookupService;
        bind();
        refresh();
    }

    private void bind() {
        view.onDeactivateUser(e -> run(() -> deactivateUser(requireUser().getUserId())));
        view.onActivateUser(e -> run(() -> activateUser(requireUser().getUserId())));
        view.onChangeRole(e -> run(() -> changeRole(requireUser().getUserId(), view.getSelectedRole())));
        view.onApprove(e -> run(() -> approveAid(requireAid())));
        view.onReject(e -> run(() -> rejectAid(requireAid())));
        view.onDeliver(e -> run(() -> deliverAid(requireAid())));
        view.onReport(e -> run(() -> generateReport(view.getReportType())));
        view.onLookupActivate(e -> run(() -> manageLookup(requireLookup(), "activate")));
        view.onLookupDeactivate(e -> run(() -> manageLookup(requireLookup(), "deactivate")));
    }

    private void run(Runnable r) {
        try {
            r.run();
        } catch (IllegalArgumentException | IllegalStateException | SecurityException ex) {
            view.showError(ex.getMessage());
        }
    }

    public void refresh() {
        listUsers();
        view.showPendingAid(beneficiaryService.getDistributions());
        view.showLookups(lookupService.readAll());
    }

    private User requireUser() {
        User u = view.getSelectedUser();
        if (u == null) throw new IllegalStateException("Select a user first");
        return u;
    }

    private AidDistribution requireAid() {
        AidDistribution a = view.getSelectedAid();
        if (a == null) throw new IllegalStateException("Select an aid distribution first");
        return a;
    }

    private LookupItem requireLookup() {
        LookupItem i = view.getSelectedLookup();
        if (i == null) throw new IllegalStateException("Select a lookup value first");
        return i;
    }

    // ---- users ----
    public void listUsers() {
        view.showUsers(userService.findAll());
    }

    public void deactivateUser(int userId) {
        if (userId == admin.getUserId()) throw new IllegalStateException("You cannot deactivate yourself");
        userService.deactivate(userId);
        listUsers();
        view.showStatusMessage("User #" + userId + " deactivated - they can no longer log in");
    }

    public void activateUser(int userId) {
        userService.activate(userId);
        listUsers();
        view.showStatusMessage("User #" + userId + " activated");
    }

    public void changeRole(int userId, String role) {
        if (userId == admin.getUserId()) throw new IllegalStateException("You cannot change your own role");
        User u = userService.changeRole(userId, role);
        listUsers();
        view.showStatusMessage(u.getFullName() + " is now a " + u.getRole());
    }

    // ---- aid (PROXY checks the role, then STATE checks the move) ----
    public void approveAid(AidDistribution a) {
        beneficiaryService.approveAid(a);
        view.showPendingAid(beneficiaryService.getDistributions());
        view.showStatusMessage("Aid #" + a.getDistributionId() + " approved");
    }

    public void rejectAid(AidDistribution a) {
        if (!view.confirm("Reject aid #" + a.getDistributionId() + "? Its money goes back to the donation.")) return;
        beneficiaryService.rejectAid(a);
        view.showPendingAid(beneficiaryService.getDistributions());
        view.showStatusMessage("Aid #" + a.getDistributionId() + " rejected - funds released");
    }

    public void deliverAid(AidDistribution a) {
        beneficiaryService.deliverAid(a);
        view.showPendingAid(beneficiaryService.getDistributions());
        view.showStatusMessage("Aid #" + a.getDistributionId() + " delivered - waiting for the beneficiary to confirm");
    }

    // ---- reports (TEMPLATE METHOD) ----
    public void generateReport(String type) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (User u : userService.findAll()) {
            if ("impact".equals(type) && u instanceof Beneficiary) {
                sb.append(beneficiaryService.evaluateImpact((Beneficiary) u)).append("\n\n");
                n++;
            } else if ("donations".equals(type) && u instanceof Donor) {
                for (Donation d : ((Donor) u).getDonationHistory()) {
                    sb.append(new DonationReceipt(d).generate()).append("\n\n");
                    n++;
                }
            } else if ("volunteers".equals(type) && u instanceof Volunteer && ((Volunteer) u).getTotalHours() > 0) {
                sb.append(new VolunteerCertificate((Volunteer) u).generate()).append("\n\n");
                n++;
            }
        }
        if (!type.equals("impact") && !type.equals("donations") && !type.equals("volunteers"))
            throw new IllegalArgumentException("Unknown report type: " + type);
        view.showReport(n == 0 ? "(nothing to report)" : sb.toString());
        view.showStatusMessage(type + " report: " + n + " document(s)");
    }

    // ---- lookups ----
    public void manageLookup(LookupItem item, String action) {
        switch (action) {
            case "activate":
                admin.verifySystemLookup(item);
                break;
            case "deactivate":
                item.deactivate();
                break;
            default:
                throw new IllegalArgumentException("Unknown lookup action: " + action);
        }
        lookupService.update(item);
        view.showLookups(lookupService.readAll());
        view.showStatusMessage(item.getName() + (item.isActive() ? " activated" : " deactivated"));
    }
}