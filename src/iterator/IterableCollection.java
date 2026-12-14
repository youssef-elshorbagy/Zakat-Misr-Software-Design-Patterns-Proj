package iterator;

/** ITERATOR PATTERN (aggregate interface). */
public interface IterableCollection<T> {
    Iterator<T> createIterator();
}
