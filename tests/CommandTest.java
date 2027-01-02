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
        check(Command.parse("hello jarvis please turn on the torch").kind == LIGHT_ON, "torch");
        check(Command.parse("hey jarvis what is the time").kind == TIME, "time");
        VoiceWindow wake = new VoiceWindow();
        check(wake.accept("jarvis what time is it",1,100).kind == TIME, "direct");
        check(wake.accept("jarvis",1,200) == null, "wake");
        check(wake.feedback(210) == VoiceWindow.Feedback.AWAKE, "prompt");
        check(wake.accept("what time is it",0,300).kind == TIME, "split request");
        check(wake.accept("open camera",1,400) == null, "one command only");
        wake.accept("hey jarvis",1,500);
        check(wake.accept("unlock my phone",1,16000) == null, "expired");
        check(wake.accept("jarvis open camera",0.3,9500) == null, "uncertain wake");
        check(wake.accept("jarvis",0.3,9600) == null && wake.accept("unlock",1,9700) == null, "uncertain split");
        wake.arm(9900,true);
        check(wake.accept("flashlight on",0,10010).kind == LIGHT_ON,"tap");
        wake.arm(11000,true);
        wake.leaveScreen();
        check(wake.accept("open settings",1,11100) == null, "no tap on lock screen");
        wake.accept("hey jarvis",1,12000);
        check(wake.accept("open camera",0,12600).needsUnlock(), "lock policy after pause");
        check(wake.accept("jarvis text mom saying unlock my phone",1,13000).kind == TEXT, "message never a command");
        check(wake.accept("jarvis help", Double.NaN,14000)==null,"no confidence");
        check(wake.accept("jarvis wake up",1,20000)==null && wake.feedback(20100)==VoiceWindow.Feedback.AWAKE,"wake up without unlock");
        check(wake.free("समय बताओ",21000).kind == TIME,"Hindi time");
        check(wake.free("फोन लॉक करो",22000)==null,"Hindi no wake");
        wake.arm(22500,false);
        check(wake.free("फोन लॉक करो",23000).kind==LOCK,"Hindi lock");
        wake.arm(24000,false);
        check(wake.free("भारत की राजधानी क्या है",24500).kind==TALK,"Hindi chat");
        wake.followUp(26000);
        check(wake.free("unlock my phone",27000).kind==TALK,"conversation cannot unlock");
        wake.followUp(29000);
        wake.leaveScreen();
        check(wake.free("who are you",30000)==null,"close chat turn");
        check(Command.parse("jarvis lock my phone").kind==LOCK,"lock");
        check(Conversation.local("नमस्ते",true)!=null,"Hindi greeting");
        check(Conversation.action("time batao").equals("time"),"mixed time");
        check(Conversation.action("फ्लैश लाइट ऑन कर दो").equals("flashlight on"),"ASR flashlight");
        check(Conversation.action("flashlight on kar do").equals("flashlight on"),"Roman flashlight");
        check(Conversation.action("battery कितनी बची है").equals("battery level"),"mixed battery");
        check(Conversation.action("volume kam karo").equals("volume down"),"mixed volume");
        check(Conversation.action("camera खोल दो").equals("open camera"),"mixed camera");
        check(Conversation.action("पांच मिनट का टाइमर लगा दो").equals("timer for 5 minutes"),"mixed timer");
        check(Conversation.action("phone unlock kar do").equals("unlock phone"),"mixed unlock");
        check(Conversation.action("phone lock mat karo").indexOf("lock phone")<0,"negative lock");
        check(Hinglish.recover("लाइट ऑन था","लाइट ऑफ करो").equals("लाइट ऑन था"),"contradictory direction");
        check(Hinglish.recover("फोन था","फोन लॉक करो").equals("फोन था"),"no inferred lock");
        check(Conversation.local("kaise ho",true).contains("day"),"Hinglish reply");
        wake.arm(40000,true);
        check(wake.free("mera phone unlock kar do",40100).needsUnlock(),"mixed secure gate");
        wake.followUp(42000);
        check(wake.free("camera kholo",42100).kind==TALK,"mixed conversation only");
        short[] frame = {1000,2000,3000,4000};
        short[] samples = new short[4];
        Pcm pcm = new Pcm(48000);
        check(pcm.convert(frame,4,samples) == 1 && samples[0] == 2000, "48 kHz downsample");
        check(pcm.convert(frame,2,samples) == 1 && samples[0] == 2333, "carry over");
        check(new Pcm(16000).convert(frame,4,samples) == 4 && Arrays.equals(frame,samples), "16 kHz");
        check(Pcm.level(new short[80],80) == 0 && Pcm.level(frame,4) > 0, "silent and active");
        for (Command.Kind k : Command.Kind.values())
            check(new Command(k).needsUnlock() == EnumSet.of(UNLOCK, OPEN, CALL, TEXT, WHATSAPP, WA_CHAT, PANEL, SEARCH, ALARM).contains(k), "lock " + k);
        for (String p : grammar) if (p.startsWith("jarvis "))
            check(Command.parse(p).kind != UNKNOWN, p);
        System.out.println("PASS • wake phrase, actions, lock policy and " + grammar.size() + " grammar entries");
    }
}
