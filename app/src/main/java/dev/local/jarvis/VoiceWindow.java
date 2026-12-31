package dev.local.jarvis;

/** Match a complete phrase or one command after an explicit wake. No transcript is retained. */
final class VoiceWindow {
    enum Feedback { NONE, AWAKE, MISSED_WAKE, UNKNOWN, MATCHED, TIMED_OUT }
    static final long WAIT_MS = 15000;
    private long until;
    private boolean tapped;
    private boolean conversationOnly;

    synchronized void followUp(long now) {
        arm(now,true);
        conversationOnly = true;
    }
    private Feedback feedback = Feedback.NONE;
    private long changedAt;

    synchronized void arm(long now, boolean byTap) {
        until = now + WAIT_MS;
        tapped = byTap;
        conversationOnly = false;
        set(Feedback.AWAKE, now);
    }

    synchronized void leaveScreen() {
        if (tapped) clear();
    }

    synchronized void clear() {
        until = 0;
        tapped = false;
        conversationOnly = false;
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

    synchronized Command free(String raw, long now) {
        if (now >= until || raw.trim().isEmpty()) return null;
        if (conversationOnly) {
            clear();
            set(Feedback.MATCHED,now);
            return new Command(Command.Kind.TALK,"",0,raw.trim());
        }
        String phrase = Conversation.action(raw);
        Command c = Command.parse(phrase.startsWith("jarvis ") ? phrase : "jarvis " + phrase);
        clear();
        set(Feedback.MATCHED, now);
        if (c == null || c.kind == Command.Kind.UNKNOWN || c.kind == Command.Kind.TALK)
            return new Command(Command.Kind.TALK,"",0,raw.trim());
        return c;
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
        if (index >= 0 && line.substring(line.indexOf("jarvis")).matches("jarvis( wake up)?")) {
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
