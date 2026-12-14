package beneficiary;

/** STATE (concrete, final) - the beneficiary confirmed receipt. No further transitions. */
public class ConfirmedState extends DistributionState {

    @Override
    public String getName() { return "CONFIRMED"; }
}
