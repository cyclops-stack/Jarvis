package dev.local.jarvis;

import java.util.*;
import static dev.local.jarvis.Command.Kind.*;

public final class CommandTest {
    static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }
    public static void main(String[] args) {
        List<String> grammar = Command.grammar(Arrays.asList("camera", "maps", "you tube", "chrome", "phone", "calculator", "music"), Arrays.asList("dad", "alex"));
        if (args.length > 0) { grammar.forEach(System.out::println); return; }
        for (String s : Arrays.asList("hello", "unlock my phone", "call mom", "stop listening", "tell jarvis unlock", "jarviss unlock", "jarvis", "[unk] jarvis flashlight on"))
            check(Command.parse(s) == null, s);
        for (String s : Arrays.asList("jarvis set a timer for zero minutes", "jarvis timer for twenty five hours", "jarvis timer for five minutes tomorrow", "jarvis open [unk]", "jarvis call [unk]", "jarvis unknown", "jarvis volume up down"))
            check(Command.parse(s).kind == UNKNOWN, s);
        check(Command.parse("Hey Jarvis, unlock my phone!").kind == UNLOCK, "unlock");
        check(Command.parse("Jarvis, timer for fifty nine seconds").seconds == 59, "seconds");
        check(Command.parse("Jarvis, set a timer for five minutes").seconds == 300, "minutes");
        check(Command.parse("Jarvis, start a one hour timer").seconds == 3600, "hours");
        check(Command.parse("Jarvis TEXT Alex saying on my way").body.equals("on my way"), "body");
        check(Command.parse("Jarvis text Alex").target.equals("alex"), "name");
        check(Command.parse("Jarvis call mom").kind == CALL, "call");
        check(Command.parse("Jarvis open camera").target.equals("camera"), "app");
        check(Command.parse("Jarvis stop listening").kind == STOP, "stop");
        check(Command.parse("Jarvis flashlight on").kind == LIGHT_ON, "light");
        check(Command.parse("Jarvis pause music").kind == PAUSE, "music");
        check(Command.parse("Jarvis volume up").kind == LOUDER, "volume");
        check(Command.parse("Jarvis cancel timer").kind == CANCEL_TIMER, "cancel");
        for (Command.Kind k : Command.Kind.values())
            check(new Command(k).needsUnlock() == EnumSet.of(UNLOCK, OPEN, CALL, TEXT).contains(k), "lock " + k);
        for (String p : grammar) if (p.startsWith("jarvis "))
            check(Command.parse(p).kind != UNKNOWN, p);
        System.out.println("PASS • wake phrase, actions, lock policy and " + grammar.size() + " grammar entries");
    }
}
