package beneficiary;

/**
 * STATE PATTERN (abstract state) for AidDistribution.
 * Every transition is illegal by default; each concrete state overrides only the transitions it allows:
 *   Pending  --approve--> Approved --deliver--> Delivered --confirm--> Confirmed
 *   Pending / Approved --cancel--> Cancelled
 */
public abstract class DistributionState {

    public void approve(AidDistribution d) { throw illegal("approve"); }
    public void deliver(AidDistribution d) { throw illegal("deliver"); }
    public void confirm(AidDistribution d) { throw illegal("confirm receipt of"); }
    public void cancel(AidDistribution d) { throw illegal("cancel"); }

    public abstract String getName();

    protected IllegalStateException illegal(String action) {
        return new IllegalStateException("Cannot " + action + " an aid distribution that is " + getName());
    }
}
