package com.uniconnect.interfaces;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A collection of things that can be searched by free text.
 *
 * @param <T> type of the found items
 */
// OOP[Generics]: generic interface, T is chosen by the implementing class
public interface Searchable<T> {

    /**
     * Searches by free text.
     *
     * @param query the text typed by the user
     * @return matching items
     */
    List<T> search(String query);

    /**
     * Runs several searches and merges the results without duplicates.
     *
     * @param queries the search texts
     * @return the merged result in first-found order
     */
    default List<T> searchAll(Collection<String> queries) {
        Set<T> merged = new LinkedHashSet<>();
        for (String query : queries) {
            merged.addAll(search(query));
        }
        return new ArrayList<>(merged);
    }
}
