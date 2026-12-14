package external;

import java.util.HashMap;
import java.util.Map;

/** «external» SIMULATED warehouse / inventory system. Adapted by payment.InKindAdapter. */
public class WarehouseSystem {

    private final Map<Integer, String> receipts = new HashMap<>();
    private int counter = 1000;

    /** @return a goods-receipt number, or -1 if nothing was received */
    public int receiveItems(String item, int qty) {
        if (item == null || item.isBlank() || qty <= 0) return -1;
        int no = ++counter;
        receipts.put(no, qty + " x " + item);
        System.out.println("[WAREHOUSE] received " + qty + " x " + item + " (receipt " + no + ")");
        return no;
    }

    public void returnItems(int receiptNo) {
        String what = receipts.remove(receiptNo);
        if (what == null) throw new IllegalStateException("Unknown warehouse receipt " + receiptNo);
        System.out.println("[WAREHOUSE] returned " + what + " (receipt " + receiptNo + ")");
    }
}
