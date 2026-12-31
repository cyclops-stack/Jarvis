package dev.local.jarvis;

/** Match a complete phrase or one command after an explicit wake. No transcript is retained. */
final class VoiceWindow {
    enum Feedback { NONE, AWAKE, MISSED_WAKE, UNKNOWN, MATCHED, TIMED_OUT }
    static final long WAIT_MS = 8000;
    private long until;
    private boolean tapped;
    private Feedback feedback = Feedback.NONE;
    private long changedAt;

    synchronized void arm(long now, boolean byTap) {
        until = now + WAIT_MS;
        tapped = byTap;
        set(Feedback.AWAKE, now);
    }

    synchronized void leaveScreen() {
        if (tapped) clear();
    }

    synchronized void clear() {
        until = 0;
        tapped = false;
        feedback = Feedback.NONE;
    }

    synchronized Feedback feedback(long now) {
        if (until > 0 && now >= until) {
            until = 0;
            tapped = false;
            set(Feedback.TIMED_OUT, now);
        }
        if (until == 0 && now - changedAt > 4500) return Feedback.NONE;
        return feedback;
    }

    private void set(Feedback value, long now) {
        feedback = value;
        changedAt = now;
    }

    synchronized Command accept(String phrase, double wakeScore, long now) {
        String line = Command.normalize(phrase);
        if (line.isEmpty()) return null;
        boolean awake = now < until;
        if (line.equals("[unk]")) {
            if (!awake) set(Feedback.MISSED_WAKE, now);
            return null;
        }
        int index = Command.wakeIndex(line);
        if (index >= 0 && !(wakeScore >= 0.78)) {
            clear();
            set(Feedback.MISSED_WAKE, now);
            return null;
        }
        if (index < 0 && !awake) {
            set(Feedback.MISSED_WAKE, now);
            return null;
        }
        if (index >= 0 && line.endsWith("jarvis") && line.indexOf("jarvis") == line.length()-6) {
            arm(now, false);
            return null;
        }
        Command command = Command.parse(index < 0 ? "jarvis " + line : line);
        clear();
        if (command == null || command.kind == Command.Kind.UNKNOWN) {
            set(Feedback.UNKNOWN, now);
            return null;
        }
        set(Feedback.MATCHED, now);
        return command;
    }
}
