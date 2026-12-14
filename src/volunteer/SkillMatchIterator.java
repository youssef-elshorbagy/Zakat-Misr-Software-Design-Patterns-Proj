package volunteer;

import iterator.Iterator;
import lookup.Skill;
import users.Volunteer;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.NoSuchElementException;

/**
 * ITERATOR (concrete iterator) - walks the VolunteerCollection and yields only volunteers who fit the task (CR7):
 *  - skills      : has ALL the task's required skills;
 *  - availability: one slot starts with the task's weekday (e.g. "Saturday 10:00-16:00") or says "any";
 *                  a volunteer with no slots set is treated as flexible;
 *  - preferences : one preference word appears in the task title; no preferences = open to any task.
 */
public class SkillMatchIterator implements Iterator<Volunteer> {

    private VolunteerCollection collection;
    private VolunteerTask task;
    private int position;
    private Volunteer nextMatch;

    public SkillMatchIterator(VolunteerCollection collection, VolunteerTask task) {
        this.collection = collection;
        this.task = task;
        this.position = 0;
    }

    @Override
    public boolean hasNext() {
        while (nextMatch == null && position < collection.size()) {
            Volunteer v = collection.get(position++);
            if (matches(v)) nextMatch = v;
        }
        return nextMatch != null;
    }

    @Override
    public Volunteer next() {
        if (!hasNext()) throw new NoSuchElementException();
        Volunteer v = nextMatch;
        nextMatch = null;
        return v;
    }

    private boolean matches(Volunteer v) {
        return hasSkills(v) && isAvailable(v) && likes(v);
    }

    private boolean hasSkills(Volunteer v) {
        for (Skill s : task.getRequiredSkills()) if (!v.getSkills().contains(s)) return false;
        return true;
    }

    private boolean isAvailable(Volunteer v) {
        if (v.getAvailability().isEmpty() || task.getTaskDate() == null) return true;
        String day = new SimpleDateFormat("EEEE", Locale.ENGLISH).format(task.getTaskDate()).toLowerCase();
        for (String slot : v.getAvailability()) {
            String s = slot.trim().toLowerCase();
            if (s.startsWith(day) || s.startsWith("any") || s.startsWith("every day") || s.startsWith("daily")) return true;
        }
        return false;
    }

    private boolean likes(Volunteer v) {
        if (v.getPreferences().isEmpty()) return true;
        String title = task.getTitle().toLowerCase();
        for (String p : v.getPreferences()) if (!p.isBlank() && title.contains(p.trim().toLowerCase())) return true;
        return false;
    }
}
