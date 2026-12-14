package presentation;

import document.DonationReceipt;
import document.TaxReceipt;
import donation.Donation;
import lookup.DonationCategory;
import lookup.PaymentMethod;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/** MVC View - donor screen: donation form, receipt and history. Only displays, no business logic. */
public class DonationView extends JPanel {

    private final JComboBox<String> type = new JComboBox<>(new String[]{"Zakat", "Sadaqah", "In-kind"});
    private final JTextField amount = new JTextField(12);
    private final JComboBox<String> campaign = new JComboBox<>();
    private final JTextField itemName = new JTextField(14);
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 10000, 1));
    private final JCheckBox anonymous = new JCheckBox("Donate anonymously");
    private final JCheckBox recurring = new JCheckBox("Repeat every n months");
    private final JSpinner months = new JSpinner(new SpinnerNumberModel(1, 1, 12, 1));
    private final JButton donateBtn = Ui.button("Donate");
    private final JComboBox<PaymentMethod> payment = new JComboBox<>(new PaymentMethod[]{PaymentMethod.ONLINE, PaymentMethod.CHEQUE});
    private final JComboBox<Object> category = new JComboBox<>();
    private final JButton taxBtn = Ui.button("Tax receipt");
    private Donation current;
    private final JTextArea receipt = Ui.textArea(8);
    private final DefaultTableModel historyModel = Ui.model("Receipt", "Date", "Type", "Amount", "Details");
    private final JTable history = Ui.table(historyModel);
    private final JLabel status = Ui.statusLabel();
    private List<Donation> shown = new ArrayList<>();
    private final CardLayout detailCards = new CardLayout();
    private final JPanel detailPanel = new JPanel(detailCards);

    public DonationView() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        campaign.setEditable(true);
        Ui.widths(history, 60, 130, 70, 110, 420);
        months.setEnabled(false);
        recurring.addActionListener(e -> months.setEnabled(recurring.isSelected()));

        JPanel zakatInfo = new JPanel(new FlowLayout(FlowLayout.LEFT));
        zakatInfo.add(new JLabel("Zakat is verified against the nisab automatically."));
        JPanel sadaqah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sadaqah.add(new JLabel("Campaign / category:"));
        sadaqah.add(campaign);
        JPanel inkind = new JPanel(new FlowLayout(FlowLayout.LEFT));
        inkind.add(new JLabel("Item:"));
        inkind.add(itemName);
        inkind.add(new JLabel("Quantity:"));
        inkind.add(quantity);
        detailPanel.add(zakatInfo, "Zakat");
        detailPanel.add(sadaqah, "Sadaqah");
        detailPanel.add(inkind, "In-kind");
        type.addActionListener(e -> {
            detailCards.show(detailPanel, (String) type.getSelectedItem());
            payment.setEnabled(!"In-kind".equals(type.getSelectedItem()));   // goods go through the warehouse adapter
        });
        category.addItem("(no category)");
        category.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Object shown = v instanceof DonationCategory ? ((DonationCategory) v).getName()
                        + (((DonationCategory) v).isTaxDeductible() ? " (tax deductible)" : "") : v;
                return super.getListCellRendererComponent(l, shown, i, s, f);
            }
        });

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.flow(new JLabel("Type:"), type, new JLabel("Amount / value (EGP):"), amount));
        form.add(detailPanel);
        form.add(Ui.flow(new JLabel("Category:"), category, new JLabel("Pay by:"), payment));
        form.add(Ui.flow(anonymous, recurring, months, new JLabel("month(s)")));
        form.add(Ui.flow(donateBtn, taxBtn));

        JPanel top = new JPanel(new GridLayout(1, 2, 10, 0));
        top.add(Ui.section("New donation", form));
        top.add(Ui.section("Receipt", new JScrollPane(receipt)));
        top.setPreferredSize(new Dimension(800, 250));

        history.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int i = Ui.selected(history);
            if (i >= 0 && i < shown.size()) displayReceipt(shown.get(i));
        });

        add(top, BorderLayout.NORTH);
        add(Ui.section("My donation history (select a row to see its receipt)", Ui.scroll(history, 200)), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
    }

    // ---- diagram methods ----
    public void displayReceipt(Donation d) {
        current = d;
        receipt.setText(new DonationReceipt(d).generate());                        // TEMPLATE METHOD
        receipt.setCaretPosition(0);
    }

    /** CR4 - throws IllegalStateException when the donation's category is not tax deductible. */
    public void displayTaxReceipt(Donation d) {
        receipt.setText(new TaxReceipt(d).generate());                              // TEMPLATE METHOD
        receipt.setCaretPosition(0);
    }

    public void displayHistory(List<Donation> list) {
        shown = new ArrayList<>(list);
        historyModel.setRowCount(0);
        for (Donation d : list) {
            historyModel.addRow(new Object[]{d.getDonationId(), Ui.fmt(d.getDate()), typeOf(d),
                    Ui.money(d.getAmount()), d.getDescription()});
        }
    }

    private String typeOf(Donation d) {
        String desc = d.getDescription();
        if (desc.startsWith("Zakat")) return "Zakat";
        if (desc.startsWith("Sadaqah")) return "Sadaqah";
        return "In-kind";
    }

    public void showStatusMessage(String msg) { Ui.setStatus(status, msg, false); }
    public void showError(String msg) { Ui.setStatus(status, msg, true); }

    public void setCampaigns(List<String> names) {
        campaign.removeAllItems();
        campaign.addItem("General Fund");
        for (String n : names) campaign.addItem(n);
    }

    public void setCategories(List<DonationCategory> cats) {
        category.removeAllItems();
        category.addItem("(no category)");
        for (DonationCategory c : cats) category.addItem(c);
    }

    public void clearForm() { amount.setText(""); anonymous.setSelected(false); recurring.setSelected(false); months.setEnabled(false); }

    // ---- getters ----
    public String getSelectedType() { return (String) type.getSelectedItem(); }
    public String getAmountText() { return amount.getText(); }
    public String getDetail() {
        return "Sadaqah".equals(type.getSelectedItem()) ? String.valueOf(campaign.getSelectedItem()) : itemName.getText();
    }
    public DonationCategory getSelectedCategory() {
        Object o = category.getSelectedItem();
        return o instanceof DonationCategory ? (DonationCategory) o : null;
    }
    /** null for in-kind donations (they always use the warehouse). */
    public PaymentMethod getPaymentMethod() {
        return "In-kind".equals(type.getSelectedItem()) ? null : (PaymentMethod) payment.getSelectedItem();
    }
    public Donation getCurrentDonation() { return current; }
    public int getQuantity() { return (Integer) quantity.getValue(); }
    public boolean isAnonymous() { return anonymous.isSelected(); }
    public int getRecurringMonths() { return recurring.isSelected() ? (Integer) months.getValue() : 0; }

    public void onDonate(ActionListener l) { donateBtn.addActionListener(l); }
    public void onTaxReceipt(ActionListener l) { taxBtn.addActionListener(l); }
}
