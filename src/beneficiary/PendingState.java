package beneficiary;

/** STATE (concrete) - created, waiting for admin approval. */
public class PendingState extends DistributionState {

    @Override
    public void approve(AidDistribution d) { d.setState(new ApprovedState()); }

    @Override
    public void cancel(AidDistribution d) {
        d.releaseFunds();
        d.setState(new CancelledState());
    }

    @Override
    public String getName() { return "PENDING"; }
}
