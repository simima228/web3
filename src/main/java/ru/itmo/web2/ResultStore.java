package ru.itmo.web2;

import java.util.Deque;
import java.util.LinkedList;
import java.util.List;

public final class ResultStore {

    private final Deque<Result> results = new LinkedList<>();
    public synchronized void add(Result result) {
        results.addFirst(result);
    }

    public synchronized List<Result> all() {
        return List.copyOf(results);
    }

    public synchronized void clear() {
        results.clear();
    }
}
