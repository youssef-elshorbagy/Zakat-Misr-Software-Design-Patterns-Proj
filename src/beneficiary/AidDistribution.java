package beneficiary;

import donation.Donation;
import lookup.ResourceType;

import java.util.Date;

/** MVC Model + STATE PATTERN (context): approve / deliver / confirmReceipt / cancel delegate to the current state. */
public class AidDistribution {

    private int distributionId;
    private double amount;
    private ResourceType resourceType;
    private Date distributionDate;
    private DistributionState state;
    private Need need;         // association: satisfies
    private Donation donation; // association: funded by

    public AidDistribution(int distributionId, double amount, ResourceType resourceType) {
        this.distributionId = distributionId;
        this.amount = amount;
        this.resourceType = resourceType;
        this.distributionDate = new Date();
        this.state = new PendingState();
    }

    public void setState(DistributionState s) { this.state = s; }

    public void approve() { state.approve(this); }

    public void deliver() { state.deliver(this); }

    public void confirmReceipt() { state.confirm(this); }

    public void cancel() { state.cancel(this); }

    /** Called by a state when the distribution is cancelled: the need gets its funding back. */
    void releaseFunds() {
        if (need != null) need.release(amount);
    }

    public void link(Donation donation, Need need) { this.donation = donation; this.need = need; }
    public Need getNeed() { return need; }
    public Donation getDonation() { return donation; }

    public int getDistributionId() { return distributionId; }
    public double getAmount() { return amount; }
    public ResourceType getResourceType() { return resourceType; }
    public Date getDistributionDate() { return distributionDate; }
    public void setDistributionDate(Date distributionDate) { this.distributionDate = distributionDate; }   // used by DataStore
    public DistributionState getState() { return state; }
    public String getStatus() { return state.getName(); }
    public boolean isCancelled() { return state instanceof CancelledState; }
}