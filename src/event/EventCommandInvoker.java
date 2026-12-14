package event;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Stack;
import java.util.Timer;
import java.util.TimerTask;

/**
 * COMMAND PATTERN (invoker). Runs commands now or at a given time, keeps a history and undoes the last one.
 */
public class EventCommandInvoker {

    private final Stack<Command> history = new Stack<>();
    private final List<Command> scheduled = new ArrayList<>();
    private Timer timer;   // created lazily, daemon thread

    public synchronized void run(Command c) {
        c.execute();          // if it throws, nothing is pushed
        history.push(c);
    }

    /** Runs c at the given time (immediately if the time has passed). */
    public synchronized void schedule(Command c, Date at) {
        scheduled.add(c);
        if (timer == null) timer = new Timer("event-commands", true);
        long delay = Math.max(0, at.getTime() - System.currentTimeMillis());
        timer.schedule(new TimerTask() {
            @Override public void run() { runScheduled(c); }
        }, delay);
    }

    private synchronized void runScheduled(Command c) {
        if (!scheduled.remove(c)) return;
        try {
            run(c);
        } catch (RuntimeException ex) {
            System.out.println("[COMMAND] scheduled " + c + " failed: " + ex.getMessage());
        }
    }

    /** @return the command that was undone */
    public synchronized Command undoLast() {
        if (history.isEmpty()) throw new IllegalStateException("Nothing to undo");
        Command c = history.pop();
        c.undo();
        return c;
    }

    public synchronized List<Command> getScheduled() { return new ArrayList<>(scheduled); }
    public synchronized int getHistorySize() { return history.size(); }
}
