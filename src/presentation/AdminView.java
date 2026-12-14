package presentation;

import beneficiary.AidDistribution;
import lookup.DonationCategory;
import lookup.LookupItem;
import users.User;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/** MVC View - administration: users (activate / deactivate / role), aid approval (STATE), reports (TEMPLATE METHOD), lookups. */
public class AdminView extends JPanel {

    private final DefaultTableModel usersModel = Ui.model("ID", "Name", "E-mail", "Role", "Active");
    private final JTable usersTable = Ui.table(usersModel);
    private final DefaultTableModel aidModel = Ui.model("Aid #", "Need", "Amount", "Type", "Donation", "Status");
    private final JTable aidTable = Ui.table(aidModel);
    private final DefaultTableModel lookupModel = Ui.model("ID", "Table", "Code", "Name", "Active");
    private final JTable lookupTable = Ui.table(lookupModel);
    private final JTextArea report = Ui.textArea(10);
    private final JLabel status = Ui.statusLabel();

    private final JComboBox<String> role = new JComboBox<>(new String[]{"Donor", "Volunteer", "Admin"});
    private final JComboBox<String> reportType = new JComboBox<>(new String[]{"impact", "donations", "volunteers"});
    private final JButton deactivateBtn = Ui.button("Deactivate"), activateBtn = Ui.button("Activate"),
            roleBtn = Ui.button("Change role"), approveBtn = Ui.button("Approve"), rejectBtn = Ui.button("Reject"),
            deliverBtn = Ui.button("Mark delivered"), reportBtn = Ui.button("Generate report"),
            lookupOnBtn = Ui.button("Verify & activate"), lookupOffBtn = Ui.button("Deactivate");

    private List<User> shownUsers = new ArrayList<>();
    private List<AidDistribution> shownAid = new ArrayList<>();
    private List<LookupItem> shownLookups = new ArrayList<>();

    public AdminView() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        Ui.widths(usersTable, 40, 150, 190, 90, 60);
        Ui.widths(aidTable, 50, 170, 110, 60, 70, 90);

        JPanel users = new JPanel(new BorderLayout());
        users.add(Ui.scroll(usersTable, 150), BorderLayout.CENTER);
        users.add(Ui.flow(deactivateBtn, activateBtn, new JLabel("New role:"), role, roleBtn), BorderLayout.SOUTH);

        JPanel aid = new JPanel(new BorderLayout());
        aid.add(Ui.scroll(aidTable, 150), BorderLayout.CENTER);
        aid.add(Ui.flow(approveBtn, rejectBtn, deliverBtn), BorderLayout.SOUTH);

        JPanel rep = new JPanel(new BorderLayout());
        rep.add(new JScrollPane(report), BorderLayout.CENTER);
        rep.add(Ui.flow(new JLabel("Report:"), reportType, reportBtn), BorderLayout.SOUTH);

        JPanel lookups = new JPanel(new BorderLayout());
        lookups.add(Ui.scroll(lookupTable, 150), BorderLayout.CENTER);
        lookups.add(Ui.flow(lookupOnBtn, lookupOffBtn), BorderLayout.SOUTH);

        JPanel grid = new JPanel(new GridLayout(2, 2, 10, 10));
        grid.add(Ui.section("Users", users));
        grid.add(Ui.section("Aid distributions (Pending -> Approved -> Delivered -> Confirmed)", aid));
        grid.add(Ui.section("Reports", rep));
        grid.add(Ui.section("Lookup values", lookups));
        add(grid, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
    }

    // ---- diagram methods ----
    public void showUsers(List<User> users) {
        shownUsers = new ArrayList<>(users);
        usersModel.setRowCount(0);
        for (User u : users)
            usersModel.addRow(new Object[]{u.getUserId(), u.getFullName(), u.getEmail(), u.getRole(), u.isActive() ? "yes" : "no"});
    }

    public void showPendingAid(List<AidDistribution> list) {
        shownAid = new ArrayList<>(list);
        aidModel.setRowCount(0);
        for (AidDistribution a : list) {
            aidModel.addRow(new Object[]{a.getDistributionId(),
                    a.getNeed() == null ? "" : "#" + a.getNeed().getNeedId() + " " + a.getNeed().getCategory(),
                    Ui.money(a.getAmount()), a.getResourceType(),
                    a.getDonation() == null ? "" : "#" + a.getDonation().getDonationId(), a.getStatus()});
        }
    }

    public void showReport(String text) {
        report.setText(text);
        report.setCaretPosition(0);
    }

    public void showLookups(List<LookupItem> items) {
        shownLookups = new ArrayList<>(items);
        lookupModel.setRowCount(0);
        for (LookupItem i : items)
            lookupModel.addRow(new Object[]{i.getId(), i instanceof DonationCategory ? "Donation category" : "Skill",
                    i.getCode(), i.getName(), i.isActive() ? "yes" : "no"});
    }

    public void showStatusMessage(String msg) { Ui.setStatus(status, msg, false); }
    public void showError(String msg) { Ui.setStatus(status, msg, true); }
    public boolean confirm(String msg) { return Ui.confirm(this, msg); }

    // ---- getters ----
    public User getSelectedUser() { int i = Ui.selected(usersTable); return i < 0 || i >= shownUsers.size() ? null : shownUsers.get(i); }
    public AidDistribution getSelectedAid() { int i = Ui.selected(aidTable); return i < 0 || i >= shownAid.size() ? null : shownAid.get(i); }
    public LookupItem getSelectedLookup() { int i = Ui.selected(lookupTable); return i < 0 || i >= shownLookups.size() ? null : shownLookups.get(i); }
    public String getSelectedRole() { return (String) role.getSelectedItem(); }
    public String getReportType() { return (String) reportType.getSelectedItem(); }

    // ---- listeners ----
    public void onDeactivateUser(ActionListener l) { deactivateBtn.addActionListener(l); }
    public void onActivateUser(ActionListener l) { activateBtn.addActionListener(l); }
    public void onChangeRole(ActionListener l) { roleBtn.addActionListener(l); }
    public void onApprove(ActionListener l) { approveBtn.addActionListener(l); }
    public void onReject(ActionListener l) { rejectBtn.addActionListener(l); }
    public void onDeliver(ActionListener l) { deliverBtn.addActionListener(l); }
    public void onReport(ActionListener l) { reportBtn.addActionListener(l); }
    public void onLookupActivate(ActionListener l) { lookupOnBtn.addActionListener(l); }
    public void onLookupDeactivate(ActionListener l) { lookupOffBtn.addActionListener(l); }
}
