package dev.local.jarvis;

import java.util.*;
import java.util.regex.*;

final class Command {
    enum Kind {
        LOCK, TALK, UNLOCK, OPEN, CALL, TEXT, LIGHT_ON, LIGHT_OFF, PLAY, PAUSE, NEXT, PREVIOUS,
        LOUDER, QUIETER, TIME, BATTERY, TIMER, CANCEL_TIMER, TIMER_LEFT, STOP, HELP, UNKNOWN
    }
    final Kind kind;
    final String target;
    final int seconds;
    final String body;
    Command(Kind kind) { this(kind, "", 0, ""); }
    Command(Kind kind, String target, int seconds, String body) {
        this.kind = kind;
        this.target = target;
        this.seconds = seconds;
        this.body = body;
    }
    boolean needsUnlock() {
        return kind == Kind.UNLOCK || kind == Kind.OPEN || kind == Kind.CALL || kind == Kind.TEXT;
    }

    private static final Map<String,Kind> PHRASES = new LinkedHashMap<>();
    private static final String[] SMALL = ("zero one two three four five six seven eight nine ten eleven twelve thirteen " +
            "fourteen fifteen sixteen seventeen eighteen nineteen").split(" ");
    private static final String[] TENS = "zero ten twenty thirty forty fifty sixty seventy eighty ninety".split(" ");
    private static final Pattern TIMER = Pattern.compile(
        "(?:(?:set |start )?(?:a )?timer (?:for )?|(?:set |start )(?:a )?)([a-z0-9 ]+) (seconds?|minutes?|hours?)(?: timer)?");
    static {
        add(Kind.UNLOCK, "unlock", "unlock phone", "unlock my phone", "unlock the phone", "wake my phone");
        add(Kind.LOCK,"lock phone","lock my phone","lock the phone","lock screen","lock my screen");
        add(Kind.TALK,"wake up","hello","how are you","tell me a joke","who are you","thank you","what day is it");
        add(Kind.LIGHT_ON, "turn on torch", "turn on the torch", "switch on the flashlight", "switch on torch", "turn on flash light", "flash light on", "light on", "flashlight on", "turn on the flashlight", "turn on flashlight", "turn the flashlight on", "torch on");
        add(Kind.LIGHT_OFF, "turn off torch", "turn off the torch", "switch off the flashlight", "switch off torch", "turn off flash light", "flash light off", "light off", "flashlight off", "turn off the flashlight", "turn off flashlight", "turn the flashlight off", "torch off");
        add(Kind.PLAY, "play", "play music", "resume", "resume music");
        add(Kind.PAUSE, "pause", "pause music", "stop music");
        add(Kind.NEXT, "next", "next song", "next track", "skip song");
        add(Kind.PREVIOUS, "previous", "previous song", "previous track");
        add(Kind.LOUDER, "volume up", "turn it up", "increase volume");
        add(Kind.QUIETER, "volume down", "turn it down", "decrease volume");
        add(Kind.TIME, "tell me time", "what is the time", "what is the time now", "what time is it now", "what is the current time", "current time", "what's the time", "what time is it", "tell me the time", "time");
        add(Kind.BATTERY, "battery status", "battery percentage", "what is my battery level", "battery", "battery level", "check battery", "how much battery is left");
        add(Kind.CANCEL_TIMER, "cancel timer", "cancel the timer", "stop timer", "stop the timer");
        add(Kind.TIMER_LEFT, "time left", "how much time is left", "check timer");
        add(Kind.STOP, "stop listening");
        add(Kind.HELP, "help", "what can you do");
    }
    private static void add(Kind kind, String... phrases) {
        for (String phrase : phrases) PHRASES.put(phrase, kind);
    }

    static List<String> grammar(Collection<String> apps, Collection<String> contacts) {
        List<String> list = new ArrayList<>();
        list.add("[unk]");
        for (String greeting : GREETINGS) list.add(greeting + " jarvis");
        list.add("jarvis");
        list.add("jarvis please help");
        list.add("jarvis open camera");
        for (String phrase : PHRASES.keySet()) list.add("jarvis " + phrase);
        for (String unit : new String[]{"second", "minute", "hour"}) {
            list.add("jarvis set a timer for one " + unit);
            list.add("jarvis start a timer for five " + unit + "s");
            list.add("jarvis timer for ten " + unit + "s");
        }
        for (int i = 1; i < SMALL.length; i++) list.add("for " + SMALL[i] + " minutes");
        for (int i = 2; i < TENS.length; i++) list.add("for " + TENS[i] + " seconds");
        for (String app : apps) list.add("jarvis open " + app);
        list.add("jarvis open settings");
        list.add("jarvis call mom");
        list.add("jarvis text mom saying [unk]");
        for (String name : contacts) {
            list.add("jarvis call " + name);
            list.add("jarvis text " + name);
            list.add("jarvis text " + name + " saying [unk]");
        }
        return list;
    }
    private static final String[] GREETINGS = {"hey","hi","hello","okay","ok"};
    static int wakeIndex(String normalized) {
        if (normalized.equals("jarvis") || normalized.startsWith("jarvis ")) return 0;
        for (String word : GREETINGS) {
            String wake = word + " jarvis";
            if (normalized.equals(wake) || normalized.startsWith(wake + " ")) return 1;
        }
        return -1;
    }
    static String normalize(String text) {
        return text.toLowerCase(Locale.US).replace("’", "'").replaceAll("[^a-z0-9'\\[\\]]+", " ").trim();
    }
    static Command parse(String speech) {
        String s = normalize(speech);
        if (wakeIndex(s) < 0) return null;
        s = s.substring(s.indexOf("jarvis") + 6).trim();
        if (s.isEmpty()) return null;
        if (s.startsWith("please ")) s = s.substring(7);
        if (s.endsWith(" please") && !s.startsWith("text ")) s = s.substring(0,s.length()-7);
        Kind exact = PHRASES.get(s);
        if (exact == Kind.TALK) return new Command(exact,"",0,s);
        if (exact != null) return new Command(exact);
        if (s.startsWith("text ")) {
            String[] pieces = s.substring(5).split(" saying ", 2);
            if (!pieces[0].contains("[unk]") && !pieces[0].endsWith(" saying")) {
                return new Command(Kind.TEXT, pieces[0], 0, pieces.length == 2 ? pieces[1] : "");
            }
        }
        if (!s.contains("[unk]")) {
            if (s.startsWith("open ")) return new Command(Kind.OPEN, s.substring(5), 0, "");
            if (s.startsWith("call ")) return new Command(Kind.CALL, s.substring(5), 0, "");
            Matcher m = TIMER.matcher(s);
            if (m.matches()) {
                int n = number(m.group(1));
                int scale = m.group(2).startsWith("hour") ? 3600 : m.group(2).startsWith("minute") ? 60 : 1;
                if (n > 0 && n * scale <= 86400) return new Command(Kind.TIMER, "", n * scale, "");
            }
        }
        return new Command(Kind.UNKNOWN);
    }

    private static int number(String phrase) {
        if (phrase.matches("[0-9]{1,2}")) return Integer.parseInt(phrase);
        if (phrase.equals("a")) return 1;
        for (int i = 1; i < SMALL.length; i++) if (phrase.equals(SMALL[i])) return i;
        for (int i = 2; i < TENS.length; i++) {
            if (phrase.equals(TENS[i])) return i * 10;
            for (int j = 1; j < 10; j++)
                if (phrase.equals(TENS[i] + " " + SMALL[j])) return i * 10 + j;
        }
        return -1;
    }

    static String duration(int seconds) {
        int value = seconds;
        String unit = "second";
        if (seconds >= 3600 && seconds % 3600 == 0) { value /= 3600; unit = "hour"; }
        else if (seconds >= 60 && seconds % 60 == 0) { value /= 60; unit = "minute"; }
        return value + " " + unit + (value == 1 ? "" : "s");
    }
}
