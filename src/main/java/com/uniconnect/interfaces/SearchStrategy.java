package com.uniconnect.interfaces;

/**
 * A replaceable rule that decides whether an item matches a search.
 *
 * @param <T> type of the tested items
 */
@FunctionalInterface
// OOP[Design Patterns]: Strategy pattern - the matching rule is passed in as an object or lambda
public interface SearchStrategy<T> {

    /**
     * Tests one item.
     *
     * @param item the item
     * @return {@code true} when it matches
     */
    boolean matches(T item);

    /**
     * Combines this rule with another one (both must match).
     *
     * @param other the second rule
     * @return the combined rule
     */
    // OOP[Lambdas and Streams]: lambda built inside a default method of a functional interface
    default SearchStrategy<T> and(SearchStrategy<T> other) {
        return item -> matches(item) && other.matches(item);
    }
}
