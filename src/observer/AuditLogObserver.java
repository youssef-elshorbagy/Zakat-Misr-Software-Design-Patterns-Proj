package observer;

import core.DatabaseManager;

import java.util.ArrayList;
import java.util.List;

/** OBSERVER (concrete observer) - writes every system event to the audit log through the DatabaseManager SINGLETON. */
public class AuditLogObserver implements Observer {

    private DatabaseManager db = DatabaseManager.getInstance();
    private final List<String> entries = new ArrayList<>();

    @Override
    public void update(SystemEvent e) {
        String msg = e.getMessage().replace("'", "''");
        db.executeUpdate("INSERT INTO audit_log (type, message, ts) VALUES ('" + e.getEventType() + "', '"
                + msg + "', " + e.getTimestamp().getTime() + ")");
        entries.add(e.getEventType());
    }

    /** Event types logged so far (in order). */
    public List<String> getEntries() { return new ArrayList<>(entries); }
}
