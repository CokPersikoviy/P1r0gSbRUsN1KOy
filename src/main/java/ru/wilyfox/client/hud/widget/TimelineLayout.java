package ru.wilyfox.client.hud.widget;

/** Inputs are in chronological order. Only icon centers move, never the time marks. */
final class TimelineLayout {
    static final int GAP = 20;
    static final int TRACK = 320;
    static final int CAPACITY = TRACK / GAP + 1;

    static int mark(long millis, long horizon) {
        return (int) Math.round(TRACK * Math.clamp(millis, 0L, horizon) / (double) horizon);
    }

    static int[] centers(int[] marks) {
        if (marks.length > CAPACITY) throw new IllegalArgumentException("Group excess events first");
        int[] result = new int[marks.length];
        // Isotonic regression after subtracting the required spacing minimizes
        // total squared displacement, even for adjacent clusters at the edges.
        int[] sums = new int[marks.length], sizes = new int[marks.length];
        int groups = 0;
        for (int i = 0; i < marks.length; i++) {
            sums[groups] = marks[i] - i * GAP;
            sizes[groups++] = 1;
            while (groups > 1 && sums[groups-2]*sizes[groups-1] > sums[groups-1]*sizes[groups-2]) {
                groups--;
                sums[groups-1] += sums[groups];
                sizes[groups-1] += sizes[groups];
            }
        }
        int limit = TRACK - (marks.length - 1) * GAP;
        int index = 0;
        for (int i = 0; i < groups; i++) {
            int base = Math.clamp(Math.round((float) sums[i] / sizes[i]), 0, limit);
            for (int j = 0; j < sizes[i]; j++) {
                result[index] = base + index * GAP;
                index++;
            }
        }
        return result;
    }
}
