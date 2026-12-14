package beneficiary;

/** STATE (concrete) - handed over; the beneficiary must confirm receipt. */
public class DeliveredState extends DistributionState {

    @Override
    public void confirm(AidDistribution d) { d.setState(new ConfirmedState()); }

    @Override
    public String getName() { return "DELIVERED"; }
}
