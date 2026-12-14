package document;

import users.Volunteer;

/** TEMPLATE METHOD (concrete) - certificate of appreciation; overrides the footer hook. */
public class VolunteerCertificate extends DocumentGenerator {

    private Volunteer volunteer;

    public VolunteerCertificate(Volunteer volunteer) {
        super("Certificate of appreciation");
        this.volunteer = volunteer;
    }

    @Override
    protected void loadData() {
        if (volunteer == null) throw new IllegalArgumentException("No volunteer");
        if (volunteer.getTotalHours() <= 0) throw new IllegalStateException(volunteer.getFullName()
                + " has no logged volunteer hours yet");
    }

    @Override
    protected void buildBody() {
        content.append("Awarded to ").append(volunteer.getFullName()).append('\n')
               .append("for ").append(volunteer.getTotalHours()).append(" volunteer hours at Zakat Misr\n");
        if (!volunteer.getCertificates().isEmpty()) {
            content.append("\nMilestones:\n");
            for (String c : volunteer.getCertificates()) content.append(" - ").append(c).append('\n');
        }
    }

    @Override
    protected void buildFooter() {
        content.append(LINE).append('\n').append("With gratitude - Zakat Misr volunteer office, ").append(fmt(new java.util.Date()));
    }
}
