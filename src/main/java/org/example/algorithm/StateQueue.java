package org.example.algorithm;

import java.util.Arrays;

/** Min-heap de estados em arrays primitivos. O custo desempatado favorece estados mais adiantados. */
final class StateQueue {
    private int[] states = new int[128];
    private long[] costs = new long[128];
    private long[] priorities = new long[128];
    private int size;
    private int removedState;
    private long removedCost;
    private long removedPriority;

    int size() { return size; }
    int state() { return removedState; }
    long cost() { return removedCost; }
    long priority() { return removedPriority; }
    long approximateBytes() { return states.length * 20L; }

    void add(int state, long cost, long priority) {
        if (size == states.length) {
            int next = Math.multiplyExact(size, 2);
            states = Arrays.copyOf(states, next);
            costs = Arrays.copyOf(costs, next);
            priorities = Arrays.copyOf(priorities, next);
        }
        int index = size++;
        while (index > 0) {
            int parent = (index - 1) >>> 1;
            if (!before(state, cost, priority, parent)) break;
            copy(parent, index);
            index = parent;
        }
        set(index, state, cost, priority);
    }

    void remove() {
        removedState = states[0];
        removedCost = costs[0];
        removedPriority = priorities[0];
        int end = --size;
        int state = states[end];
        long cost = costs[end];
        long priority = priorities[end];
        int index = 0;
        while (index < (size >>> 1)) {
            int child = index * 2 + 1;
            int right = child + 1;
            if (right < size && before(states[right], costs[right], priorities[right], child)) child = right;
            if (!before(states[child], costs[child], priorities[child], state, cost, priority)) break;
            copy(child, index);
            index = child;
        }
        set(index, state, cost, priority);
    }

    private void set(int index, int state, long cost, long priority) {
        states[index] = state;
        costs[index] = cost;
        priorities[index] = priority;
    }

    private void copy(int from, int to) { set(to, states[from], costs[from], priorities[from]); }

    private boolean before(int state, long cost, long priority, int index) {
        return before(state, cost, priority, states[index], costs[index], priorities[index]);
    }

    private boolean before(int left, long leftCost, long leftPriority, int right, long rightCost, long rightPriority) {
        if (leftPriority != rightPriority) return leftPriority < rightPriority;
        if (leftCost != rightCost) return leftCost > rightCost;
        return left < right;
    }
}
