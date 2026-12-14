package payment;

import donation.Donation;

/** ADAPTER (target interface) - what DonationService expects from any payment channel. */
public interface PaymentProcessor {
    boolean processPayment(Donation d);
    boolean refund(Donation d);
}
