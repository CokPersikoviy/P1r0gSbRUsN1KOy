package ru.wilyfox.client.hud.widget;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static ru.wilyfox.client.hud.widget.TimelineLayout.*;

class TimelineLayoutTest {
    @Test void positionsStayInsideTrackAndInOrder() {
        var random = new Random(136);
        for (int count = 0; count <= CAPACITY; count++) {
            for (int i = 0; i < 100; i++) {
                int[] input = random.ints(count, 0, TRACK + 1).sorted().toArray();
                int previous = -GAP;
                for (int x : centers(input)) {
                    assertTrue(x >= previous + GAP && x <= TRACK);
                    previous = x;
                }
            }
        }
        assertArrayEquals(new int[]{0, 20, 40}, centers(new int[]{0, 0, 0}));
        assertArrayEquals(new int[]{280, 300, 320}, centers(new int[]{320, 320, 320}));
        assertArrayEquals(new int[]{79, 99, 119}, centers(new int[]{97, 99, 101}));
    }

    @Test void scaleUsesWholeHorizon() {
        assertEquals(0, mark(-1, 60000));
        assertEquals(160, mark(30000, 60000));
        assertEquals(16, mark(30000, 600000));
        assertEquals(320, mark(3600001, 3600000));
    }
}
