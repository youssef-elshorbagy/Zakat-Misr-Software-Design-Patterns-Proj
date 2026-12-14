package beneficiary;

/** STATE (concrete) - approved by an admin, ready to be delivered. */
public class ApprovedState extends DistributionState {

    @Override
    public void deliver(AidDistribution d) { d.setState(new DeliveredState()); }

    @Override
    public void cancel(AidDistribution d) {
        d.releaseFunds();
        d.setState(new CancelledState());
    }

    @Override
    public String getName() { return "APPROVED"; }
}
