package dev.local.jarvis;

import java.util.*;
import java.util.regex.*;

final class Command {
    enum Kind {
        LOCK, TALK, UNLOCK, OPEN, CALL, TEXT, WHATSAPP, WA_CHAT, PANEL, SEARCH, ALARM,
        MUTE, UNMUTE, VOLUME, CHARGING, LIGHT_ON, LIGHT_OFF, PLAY, PAUSE, NEXT, PREVIOUS,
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
        switch (kind) {
            case UNLOCK: case OPEN: case CALL: case TEXT: case WHATSAPP: case WA_CHAT:
            case PANEL: case SEARCH: case ALARM: return true;
            default: return false;
        }
    }

    private static final Map<String,String> PANELS = new LinkedHashMap<>();
    private static final Map<String,Kind> PHRASES = new LinkedHashMap<>();
    private static final String[] SMALL = ("zero one two three four five six seven eight nine ten eleven twelve thirteen " +
            "fourteen fifteen sixteen seventeen eighteen nineteen").split(" ");
    private static final String[] TENS = "zero ten twenty thirty forty fifty sixty seventy eighty ninety".split(" ");
    private static final Pattern TIMER = Pattern.compile(
        "(?:(?:set |start )?(?:a )?timer (?:for )?|(?:set |start )(?:a )?)([a-z0-9 ]+) (seconds?|minutes?|hours?)(?: timer)?");
    static {
        for (String radio : new String[]{"wifi","bluetooth","mobile data","airplane mode","hotspot","location","nfc","battery saver","do not disturb"}) {
            panel(radio,"open "+radio,"open "+radio+" settings",radio+" settings");
            for (String state : new String[]{"on","off"}) {
                panel(radio+" "+state,"turn "+state+" "+radio,"turn "+radio+" "+state,
                    "switch "+state+" "+radio, "switch "+radio+" "+state,(state.equals("on")?"enable ":"disable ")+radio);
            }
        }
        panel("wifi","wi fi","open wi fi","internet settings","wireless settings");
        panel("wifi on","turn on wi fi","wi fi on","turn on why fi");
        panel("wifi off","turn off wi fi","wi fi off","turn off why fi");
        panel("bluetooth","blue tooth","pair bluetooth","pair a device");
        panel("bluetooth on","blue tooth on","turn on blue tooth");
        panel("bluetooth off","blue tooth off","turn off blue tooth");
        panel("display settings","brightness settings","change brightness","increase brightness","decrease brightness","open display settings","dark mode");
        panel("sound settings","change ringtone","open sound settings");
        panel("storage settings","check storage","open storage");
        panel("battery settings","open battery settings");
        panel("app settings","manage apps","open app settings");
        panel("notifications","notification settings","open notification settings");
        panel("privacy settings","open privacy settings");
        panel("security settings","open security settings");
        panel("date settings","date and time settings");
        panel("network settings","sim settings","open network settings");
        panel("alarms","show alarms","open alarms","show my alarms","open alarm clock");
        panel("calendar","show calendar","open calendar","show my calendar");
        panel("new event","add calendar event","create calendar event","new calendar event");
        panel("dial pad","open dialer","open dial pad");
        panel("contacts","open contacts","show contacts");
        panel("photos","open gallery","show photos","open photos");
        panel("video camera","open video camera","record video");
        panel("camera","open camera","take a picture","take a photo");
        panel("calculator","open calculator");
        panel("maps","open maps");
        panel("browser","open browser");
        panel("email","open email");
        panel("new email","write an email","compose email");
        panel("files","open files","open file manager");
        add(Kind.UNLOCK, "unlock screen","unlock my screen","unlock the screen","unlock device","unlock my device","unlock", "unlock phone", "unlock my phone", "unlock the phone", "wake my phone");
        add(Kind.LOCK,"lock phone","lock my phone","lock the phone","lock screen","lock my screen");
        add(Kind.TALK,"wake up","hello","how are you","tell me a joke","who are you","thank you","what day is it");
        add(Kind.LIGHT_ON, "turn on torch", "turn on the torch", "switch on the flashlight", "switch on torch", "turn on flash light", "flash light on", "light on", "flashlight on", "turn on the flashlight", "turn on flashlight", "turn the flashlight on", "torch on");
        add(Kind.LIGHT_OFF, "turn off torch", "turn off the torch", "switch off the flashlight", "switch off torch", "turn off flash light", "flash light off", "light off", "flashlight off", "turn off the flashlight", "turn off flashlight", "turn the flashlight off", "torch off");
        add(Kind.PLAY, "play", "play music", "resume", "resume music");
        add(Kind.PAUSE, "pause", "pause music", "stop music");
        add(Kind.NEXT, "next", "next song", "next track", "skip song");
        add(Kind.PREVIOUS, "previous", "previous song", "previous track");
        add(Kind.MUTE,"mute music","mute media","mute volume","mute");
        add(Kind.UNMUTE,"unmute music","unmute media","unmute volume","unmute");
        add(Kind.CHARGING,"charging status","am i charging","is my phone charging","is the phone charging");
        add(Kind.LOUDER, "volume up", "turn it up", "increase volume");
        add(Kind.QUIETER, "volume down", "turn it down", "decrease volume");
        add(Kind.TIME, "tell me time", "what is the time", "what is the time now", "what time is it now", "what is the current time", "current time", "what's the time", "what time is it", "tell me the time", "time");
        add(Kind.BATTERY, "battery status", "battery percentage", "what is my battery level", "battery", "battery level", "check battery", "how much battery is left");
        add(Kind.CANCEL_TIMER, "cancel timer", "cancel the timer", "stop timer", "stop the timer");
        add(Kind.TIMER_LEFT, "time left", "how much time is left", "check timer");
        add(Kind.STOP, "stop listening");
        add(Kind.HELP, "help", "what can you do");
    }
    private static void panel(String key,String... aliases) {
        PANELS.put(key,key);
        for (String alias:aliases) PANELS.put(alias,key);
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
        for (String phrase : PANELS.keySet()) list.add("jarvis " + phrase);
        list.add("jarvis type a whatsapp message");
        list.add("jarvis write a what's app message");
        list.add("jarvis open whats app");
        list.add("jarvis set volume to fifty percent");
        list.add("jarvis set an alarm for seven a m");
        list.add("jarvis set alarm for six p m");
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
            list.add("jarvis whatsapp " + name);
            list.add("jarvis what's app " + name + " saying [unk]");
            list.add("jarvis open whatsapp chat with " + name);
            list.add("jarvis message " + name + " on whats app");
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
    static Command fromRequest(String raw) {
        String phrase = Conversation.action(raw);
        if (phrase.isEmpty()) return null;
        return parse(phrase.startsWith("jarvis ") ? phrase : "jarvis " + phrase);
    }

    private static final Pattern WA = Pattern.compile("(?:send (?:a )?)?(?:whatsapp|whats app|what's app)(?: message)?(?: to)? (.+)");
    private static final Pattern ALARM = Pattern.compile("(?:set |create )?(?:an )?alarm (?:at |for )?([a-z0-9 ]+?) ?([ap]) ?m");
    private static final Pattern VOLUME = Pattern.compile("(?:set )?(?:media )?volume (?:to )?([a-z0-9 ]+) percent");
    private static final String[][] SEARCHES = {
        {"maps","directions to ","navigate to ","search maps for "},
        {"youtube","search youtube for ","youtube search "},
        {"web","search for ","search the web for ","google search ","look up "}
    };

    private static Command extended(String s) {
        String normalized = s.replace("what's app","whatsapp").replace("whats app","whatsapp");
        if (normalized.equals("open whatsapp") || normalized.equals("whatsapp") || normalized.equals("open whatsapp chat"))
            return new Command(Kind.OPEN,"whatsapp",0,"");
        if (normalized.matches("(?:(?:write|type|send|compose|draft) (?:a )?)?(?:whatsapp message|message on whatsapp)"))
            return new Command(Kind.WHATSAPP);
        if (normalized.startsWith("open whatsapp chat with ") && !normalized.contains("[unk]"))
            return new Command(Kind.WA_CHAT,normalized.substring("open whatsapp chat with ".length()),0,"");
        if (normalized.matches("(?:message|text) .+ on whatsapp(?: saying .+)?"))
            normalized = normalized.replaceFirst("^(?:message|text) (.+?) on whatsapp","whatsapp $1");
        Matcher wa=WA.matcher(normalized);
        if (wa.matches()) {
            String[] parts=wa.group(1).split(" saying ",2);
            if (!parts[0].matches("[a-z]{1,16}( [a-z]{1,16})?") || parts[0].endsWith(" saying")) return new Command(Kind.UNKNOWN);
            return new Command(Kind.WHATSAPP,parts[0],0,parts.length>1?parts[1]:"");
        }
        if (s.contains("[unk]")) return null;
        String key=PANELS.get(s.replace("wi fi","wifi").replace("blue tooth","bluetooth"));
        if (key!=null) return new Command(Kind.PANEL,key,0,"");
        for (String[] search:SEARCHES) {
            for (int i=1;i<search.length;i++) if (s.startsWith(search[i]))
                return new Command(Kind.SEARCH,search[0],0,s.substring(search[i].length()));
        }
        Matcher vol=VOLUME.matcher(s);
        if (vol.matches()) {
            String value=vol.group(1);
            int n=value.equals("one hundred") || value.equals("100") ? 100 : value.equals("zero") ? 0 : number(value);
            if (n>=0 && n<=100) return new Command(Kind.VOLUME,"",n,"");
        }
        Matcher alarm=ALARM.matcher(s);
        if (alarm.matches()) {
            String[] parts=alarm.group(1).trim().split(" ",2);
            int hour=number(parts[0]);
            int minute=parts.length==1 ? 0 : number(parts[1]);
            if (hour>=1 && hour<=12 && minute>=0 && minute<60)
                return new Command(Kind.ALARM,"",(hour%12+(alarm.group(2).equals("p")?12:0))*60+minute,"");
        }
        return null;
    }

    static Command parse(String speech) {
        String s = normalize(speech);
        if (wakeIndex(s) < 0) return null;
        s = s.substring(s.indexOf("jarvis") + 6).trim();
        if (s.isEmpty()) return null;
        if (s.startsWith("please ")) s = s.substring(7);
        if (s.endsWith(" please") && !s.contains(" saying ") && !s.startsWith("text ")) s = s.substring(0,s.length()-7);
        Kind exact = PHRASES.get(s);
        if (exact == Kind.TALK) return new Command(exact,"",0,s);
        if (exact != null) return new Command(exact);
        Command special=extended(s);
        if (special!=null) return special;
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
