package donation;

public class AnonymousDonation extends DonationDecorator {

    public AnonymousDonation(Donation d) {
        super(d);
    }

    @Override
    public String getDescription() {
        String original = wrappedDonation.getDescription();
        String name = wrappedDonation.getDonor().getFullName();
        return original.replace(name, "Anonymous") + " [Anonymous]";
    }

    @Override
    public String getDonorName() {
        return "Anonymous";
    }
}