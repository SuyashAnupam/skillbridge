package com.skillbridge.service;

import com.skillbridge.interfaces.Searchable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Filters any collection of {@link Searchable} objects - students, skills or anything added later. */
public class SearchService {

    /** Bounded generic method: T can be any type that implements Searchable. */
    public <T extends Searchable> List<T> search(Collection<T> items, String query) {
        if (query == null || query.isBlank()) {
            return new ArrayList<>(items);
        }
        String normalized = query.trim().toLowerCase();
        List<T> result = new ArrayList<>();
        for (T item : items) {
            if (item.matchesQuery(normalized)) { // dynamic dispatch to Student/Skill.matchesQuery
                result.add(item);
            }
        }
        return result;
    }
}
