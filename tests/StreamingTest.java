package dev.local.jarvis;

import java.nio.*;
import java.nio.file.*;
import java.util.*;
import org.vosk.*;
import org.json.JSONArray;

public final class StreamingTest {
    private static final List<Command.Kind> commands = new ArrayList<>();
    private static long now = 200000;
    private static int cues;

    // Use audio time, independent of how fast the test machine is.
    private static void play(Speech.Decoder decoder, String name, Command.Kind expected) throws Exception {
        int before = commands.size();
        byte[] pcm = Files.readAllBytes(Paths.get(name + ".raw"));
        ShortBuffer data = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        short[] frame = new short[1600];
        while (data.hasRemaining()) {
            int count = Math.min(frame.length, data.remaining());
            data.get(frame, 0, count);
            now += count / 16;
            decoder.feed(frame, count, now);
        }
        if (expected == null ? commands.size() != before :
                commands.size() != before + 1 || commands.get(before) != expected)
            throw new AssertionError(name + " expected " + expected + " got " + commands);
        System.out.println("PASS " + name + " → " + (expected == null ? "no action" : expected));
    }

    public static void main(String[] args) throws Exception {
        LibVosk.vosk_set_log_level(-1);
        List<String> grammar = Command.grammar(Arrays.asList("camera","settings","maps","you tube","app","phone"),
                Arrays.asList("alex", "dad"));
        try (Model model = new Model("vosk-model-small-en-us-0.15");
             Recognizer free = new Recognizer(model,16000);
             Recognizer rec = new Recognizer(model, 16000, new JSONArray(grammar).toString())) {
            Speech speech = new Speech();
            rec.setWords(true);
            Speech.Decoder decoder = speech.new Decoder(rec, model, new Speech.Output() {
                public void ready() {}
                public void command(Command c) { commands.add(c.kind); }
                public void woke() { cues++; }
            }, false, free);
            play(decoder, "direct", Command.Kind.TIME);
            play(decoder, "wake", null);
            play(decoder, "time", Command.Kind.TIME);
            play(decoder, "time", null);
            speech.wake.arm(now, true);
            play(decoder, "torch", Command.Kind.LIGHT_ON);
            play(decoder, "hey", null);
            play(decoder, "check", Command.Kind.TIME);
            play(decoder, "unlock", Command.Kind.UNLOCK);
            play(decoder, "status", Command.Kind.BATTERY);
            play(decoder, "stop", Command.Kind.STOP);
            play(decoder, "wakeUp", null);
            play(decoder, "question", Command.Kind.TALK);
            if (cues != 3) throw new AssertionError("Expected three wake cues, got " + cues);
        }
    }
}
