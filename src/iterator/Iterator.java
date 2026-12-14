package iterator;

/** ITERATOR PATTERN (iterator interface) - the diagram's own Iterator, not java.util.Iterator. */
public interface Iterator<T> {
    boolean hasNext();
    T next();
}
