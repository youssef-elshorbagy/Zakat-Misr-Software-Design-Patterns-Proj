package event;

/** COMMAND PATTERN (command interface). */
public interface Command {
    void execute();
    void undo();
}
