package beneficiary;

/** STATE (concrete, final) - rejected / cancelled; its money went back to the donation. No further transitions. */
public class CancelledState extends DistributionState {

    @Override
    public String getName() { return "CANCELLED"; }
}
