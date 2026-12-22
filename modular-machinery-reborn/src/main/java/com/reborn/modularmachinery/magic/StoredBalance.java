package com.reborn.modularmachinery.magic;

/** Loading a balance is not an insertion. A smaller capacity limits new supply only. */
public final class StoredBalance {
    private StoredBalance() {}

    public static double saved(double value) {
        return Double.isFinite(value) ? Math.max(0, value) : 0;
    }

    public static double transfer(double current, double requestedBalance, double capacity) {
        if (!Double.isFinite(requestedBalance)) return current;
        return Math.max(0, Math.min(Math.max(current, capacity), requestedBalance));
    }
}
