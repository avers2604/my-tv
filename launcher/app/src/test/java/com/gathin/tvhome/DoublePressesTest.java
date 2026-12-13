package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DoublePressesTest {
    private static final class Clock implements RemoteKeys.Presses.Timer {
        long now;
        final Map<Runnable, Long> tasks = new LinkedHashMap<>();
        public void post(Runnable task, long delay) { tasks.put(task, now + delay); }
        public void cancel(Runnable task) { tasks.remove(task); }
        void at(long time) {
            for (;;) {
                Runnable next = null; long due = Long.MAX_VALUE;
                for (Map.Entry<Runnable, Long> e : tasks.entrySet())
                    if (e.getValue() <= time && e.getValue() < due) { next = e.getKey(); due = e.getValue(); }
                if (next == null) break;
                now = due; tasks.remove(next); next.run();
            }
            now = time;
        }
    }

    private final Clock clock = new Clock();
    private final DoublePresses gestures = new DoublePresses(clock);
    private final List<String> opened = new ArrayList<>();
    private final Object owner = new Object();
    private void down(long time) { clock.at(time); gestures.down("button", time, 0, "tap", "double", "hold", owner, opened::add); }
    private void up(long time) { clock.at(time); gestures.up("button", time, false); }

    @Test public void singleWaitsOnlyForDoubleWindow() {
        down(100); up(150); clock.at(449); assertTrue(opened.isEmpty());
        clock.at(450); assertEquals(java.util.Arrays.asList("tap"), opened);
    }
    @Test public void doubleFiresOnceEvenWithDuplicateEvents() {
        down(100); up(150); gestures.up("button", 150, false);
        down(250); gestures.down("button", 250, 0, "tap", "double", "hold", new Object(), opened::add);
        up(300); gestures.up("button", 300, false); clock.at(1000);
        assertEquals(java.util.Arrays.asList("double"), opened);
    }
    @Test public void longSecondPressWinsOverPendingSingle() {
        down(100); up(150); down(250); clock.at(750); up(800);
        assertEquals(java.util.Arrays.asList("hold"), opened);
    }
    @Test public void cancelAndOwnerReleaseSuppressPendingActions() {
        down(100); up(150); gestures.release(owner); clock.at(500); assertTrue(opened.isEmpty());
        down(600); clock.at(650); gestures.up("button", 650, true);
        clock.at(1500); assertTrue(opened.isEmpty());
    }
    @Test public void longFirstPressDoesNotTriggerTap() {
        down(100); clock.at(600); up(700); clock.at(1000);
        assertEquals(java.util.Arrays.asList("hold"), opened);
    }
    @Test public void canceledSecondPressDoesNotLaunchEitherTap() {
        down(100); up(150); down(250); clock.at(300); gestures.up("button", 300, true);
        clock.at(1000); assertTrue(opened.isEmpty());
    }
    @Test public void duplicateOwnerCanKeepPendingGestureAlive() {
        down(100); Object second = new Object();
        gestures.down("button", 100, 0, "tap", "double", "hold", second, opened::add);
        up(150); gestures.release(owner); clock.at(450);
        assertEquals(java.util.Arrays.asList("tap"), opened);
    }
}
