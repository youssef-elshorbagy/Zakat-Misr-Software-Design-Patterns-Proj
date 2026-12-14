package volunteer;

import iterator.IterableCollection;
import iterator.Iterator;
import users.Volunteer;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/** ITERATOR (concrete aggregate) - the volunteer registry; hands out a plain iterator or a skill-match iterator. */
public class VolunteerCollection implements IterableCollection<Volunteer> {

    private List<Volunteer> volunteers = new ArrayList<>();

    public void add(Volunteer v) {
        if (v != null && !volunteers.contains(v)) volunteers.add(v);
    }

    @Override
    public Iterator<Volunteer> createIterator() {
        return new Iterator<Volunteer>() {
            private int position = 0;
            @Override public boolean hasNext() { return position < volunteers.size(); }
            @Override public Volunteer next() {
                if (!hasNext()) throw new NoSuchElementException();
                return volunteers.get(position++);
            }
        };
    }

    public Iterator<Volunteer> createSkillMatchIterator(VolunteerTask t) {
        return new SkillMatchIterator(this, t);
    }

    // ---- used by the iterators and the service ----
    int size() { return volunteers.size(); }
    Volunteer get(int i) { return volunteers.get(i); }
    public boolean contains(Volunteer v) { return volunteers.contains(v); }
    public boolean remove(Volunteer v) { return volunteers.remove(v); }
    public List<Volunteer> toList() { return new ArrayList<>(volunteers); }
}
