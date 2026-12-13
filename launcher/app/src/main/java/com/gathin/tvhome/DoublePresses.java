package com.gathin.tvhome;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Opt-in double press state machine; all calls and timers are serialized by the main looper. */
final class DoublePresses {
    static final long WINDOW_MS = 300;
    private static final int LIMIT = 64;
    private final RemoteKeys.Presses.Timer timer;
    private final Map<String, State> states = new LinkedHashMap<>();
    private static final class State {
        long down = -1, up = -1;
        boolean active, second, fired;
        String tap, twice, hold;
        Runnable pending, longPress;
        final Map<Object, Consumer<String>> owners = new LinkedHashMap<>();
    }

    DoublePresses(RemoteKeys.Presses.Timer timer) { this.timer = timer; }

    private State state(String button) {
        State existing = states.get(button);
        if (existing != null) return existing;
        if (states.size() >= LIMIT) {
            String oldest = states.keySet().iterator().next();
            cancel(states.remove(oldest));
        }
        State s = new State(); states.put(button, s); return s;
    }

    void down(String button, long time, int repeat, String tap, String twice, String hold,
              Object owner, Consumer<String> open) {
        if (repeat != 0) return;
        State s = state(button);
        if (s.down == time) {
            if (s.active) s.owners.putIfAbsent(owner, open);
            return;
        }
        boolean second = s.pending != null && time >= s.up && time - s.up < WINDOW_MS
                && tap.equals(s.tap) && twice.equals(s.twice)
                && java.util.Objects.equals(hold, s.hold);
        // A second DOWN commits to the second gesture; a long second press wins over both taps.
        cancel(s);
        s.down = time; s.active = true; s.second = second; s.fired = false;
        s.tap = tap; s.twice = twice; s.hold = hold;
        s.owners.put(owner, open);
        if (hold != null) {
            s.longPress = () -> {
                s.longPress = null;
                if (!s.active || s.owners.isEmpty()) return;
                s.fired = true;
                emit(s, s.hold);
            };
            timer.post(s.longPress, RemoteKeys.HOLD_MS);
        }
    }

    void up(String button, long time, boolean canceled) {
        State s = states.get(button);
        if (s == null || s.up == time || !s.active) return;
        s.up = time; s.active = false;
        if (s.longPress != null) { timer.cancel(s.longPress); s.longPress = null; }
        if (canceled || s.fired || s.owners.isEmpty()) { cancel(s); return; }
        if (s.hold != null && time - s.down >= RemoteKeys.HOLD_MS) {
            emit(s, s.hold); return;
        }
        if (s.second) { emit(s, s.twice); return; }
        s.pending = () -> { s.pending = null; emit(s, s.tap); };
        timer.post(s.pending, WINDOW_MS);
    }

    private void emit(State s, String target) {
        Consumer<String> open = s.owners.isEmpty() ? null : s.owners.values().iterator().next();
        s.owners.clear();
        if (open != null) open.accept(target);
    }

    private void cancel(State s) {
        if (s.pending != null) timer.cancel(s.pending);
        if (s.longPress != null) timer.cancel(s.longPress);
        s.pending = null; s.longPress = null; s.active = false; s.owners.clear();
    }

    void release(Object owner) {
        for (State s : states.values())
            if (s.owners.remove(owner) != null && s.owners.isEmpty()) cancel(s);
    }

    void cancelAll() {
        // Retain last event stamps to reject duplicate events already in delivery.
        for (State s : states.values()) cancel(s);
    }
}
