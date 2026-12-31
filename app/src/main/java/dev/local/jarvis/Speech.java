package dev.local.jarvis;

import android.content.Context;
import android.media.*;
import android.os.SystemClock;
import android.os.Build;
import org.json.*;
import org.vosk.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** One worker owns the microphone, model and recognizer. No audio is saved to disk. */
final class Speech {
    private static final int RATE = 16000;
    private static final String MODEL = "vosk-model-small-en-us-0.15";
    private static final Object MIC = new Object();

    interface Output {
        void ready();
        default void woke() {}
        void command(Command command);
    }

    volatile boolean stopped;
    volatile float level;
    volatile long quietUntil;

    private static File extract(Context context,boolean hi) throws IOException {
        File dir = new File(context.getNoBackupFilesDir(), hi ? "vosk-model-small-hi-0.22" : MODEL);
        File marker = new File(dir, "ready");
        if (marker.isFile()) return dir;
        byte[] buffer = new byte[65536];
        try (ZipInputStream zip = new ZipInputStream(context.getAssets().open(hi ? "hindi.zip" : "english.zip"))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                File out = new File(context.getNoBackupFilesDir(), entry.getName());
                if (!out.getCanonicalPath().startsWith(dir.getCanonicalPath() + File.separator))
                    throw new IOException("Unexpected file in speech model");
                File parent = out.getParentFile();
                if (!parent.mkdirs() && !parent.isDirectory()) throw new IOException("Storage unavailable");
                try (FileOutputStream file = new FileOutputStream(out)) {
                    int n;
                    while ((n = zip.read(buffer)) > 0) file.write(buffer, 0, n);
                }
            }
        }
        if (!new File(dir, "am/final.mdl").isFile() || !marker.createNewFile())
            throw new IOException("Incomplete speech model");
        return dir;
    }

    final VoiceWindow wake = new VoiceWindow();
    volatile String problem;
    volatile long lastSound;
    private volatile AudioRecord recording;
    private volatile boolean resetRequested;
    private Recognizer unrestricted;
    private boolean hi;

    void stop() {
        stopped = true;
        AudioRecord current = recording;
        if (current != null) {
            try { current.stop(); } catch (IllegalStateException ignored) {}
        }
    }

    void followUp() {
        wake.followUp(SystemClock.elapsedRealtime());
        resetRequested = true;
    }

    void tap() {
        wake.arm(SystemClock.elapsedRealtime(), true);
        resetRequested = true;
    }

    private static AudioRecord open(int source, int rate) {
        AudioRecord mic = null;
        try {
            int size = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (size <= 0) return null;
            mic = new AudioRecord(source, rate, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, Math.max(rate * 2, size * 2));
            if (mic.getState() == AudioRecord.STATE_INITIALIZED) {
                mic.startRecording();
                if (mic.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) return mic;
            }
        } catch (IllegalArgumentException | IllegalStateException ignored) {}
        if (mic != null) mic.release();
        return null;
    }

    // With no grammar, return one utterance to Android's explicit speech request.
    String listen(Context context, List<String> grammar, Output output) throws Exception {
        synchronized (MIC) {
            if (stopped) return "";
            LibVosk.vosk_set_log_level(-2);
            hi = grammar != null && MainActivity.prefs(context).getBoolean("hindi",false);
            try (Model model = new Model(extract(context,false).getAbsolutePath());
                 Model hindi = hi ? new Model(extract(context,true).getAbsolutePath()) : null;
                 Recognizer openSpeech = grammar == null ? null : new Recognizer(hi ? hindi : model, RATE);
                 Recognizer rec = grammar == null ? new Recognizer(model, RATE)
                         : new Recognizer(model, RATE, new JSONArray(grammar).toString())) {
                if (stopped) return "";
                unrestricted = openSpeech;
                rec.setWords(true);
                boolean alternate = MainActivity.prefs(context).getBoolean("alternate", false);
                int standard = MediaRecorder.AudioSource.MIC;
                int recognition = MediaRecorder.AudioSource.VOICE_RECOGNITION;
                int first = alternate ? recognition : standard;
                int second = alternate ? standard : recognition;
                int[] sources = {first,first,second,second};
                int[] rates = {16000,48000,16000,48000};
                boolean announced = false;
                for (int i=0; i<sources.length && !stopped; i++) {
                    AudioRecord mic = open(sources[i], rates[i]);
                    if (mic == null) continue;
                    recording = mic;
                    try {
                        if (!announced) { output.ready(); announced = true; }
                        String value = stream(context, mic, rec, model, output, grammar == null, i < 2);
                        if (value != null || stopped) return value == null ? "" : value;
                        rec.reset();
                        if (i < 2) i = 1; // The first source delivered no audio. Try the other one.
                    } finally {
                        recording = null;
                        mic.release();
                    }
                }
                if (stopped) return "";
                throw new IOException("Microphone unavailable");
            }
        }
    }

    private static boolean silenced(AudioRecord mic, AudioManager audio) {
        if (audio.isMicrophoneMute()) return true;
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                AudioRecordingConfiguration config = mic.getActiveRecordingConfiguration();
                return config != null && config.isClientSilenced();
            } catch (IllegalStateException | SecurityException unsupported) {
                // Some devices restrict this query. The quiet-buffer check still runs.
            }
        }
        return false;
    }

    private String stream(Context context, AudioRecord mic, Recognizer rec, Model model, Output output,
                          boolean once, boolean retrySilence) throws Exception {
        AudioManager audio = context.getSystemService(AudioManager.class);
        Pcm pcm = new Pcm(mic.getSampleRate());
        short[] raw = new short[mic.getSampleRate()/10];
        short[] frame = new short[RATE/10];
        Decoder decoder = new Decoder(rec,model,output,once);
        int silentSamples = 0;
        boolean ignoring = false;
        long checkAt = 0;
        boolean blocked = false;
        while (!stopped) {
            int n = mic.read(raw, 0, raw.length);
            if (n <= 0) {
                if (stopped) break;
                if (n == AudioRecord.ERROR_DEAD_OBJECT || retrySilence) return null;
                throw new IOException("Microphone disconnected");
            }
            long now = SystemClock.elapsedRealtime();
            int read = pcm.convert(raw,n,frame);
            if (read == 0) continue;
            if (now >= checkAt) {
                blocked = silenced(mic,audio);
                checkAt = now + 900;
            }
            if (blocked || now < quietUntil) {
                if (!ignoring) decoder.reset();
                ignoring = true;
                level = 0;
                silentSamples = 0;
                if (blocked) {
                    wake.clear();
                    problem = "Microphone muted or in use. Check Mic access in Quick Settings and close other recording apps.";
                    if (once) return "";
                }
                continue;
            }
            ignoring = false;
            if (resetRequested) { resetRequested = false; decoder.reset(); }
            level = Pcm.level(frame,read);
            if (level > 0.01f) lastSound = now;
            silentSamples = level == 0 ? silentSamples + read : 0;
            problem = silentSamples >= 3 * RATE ? "No microphone signal. Check Mic access in Quick Settings or change Microphone input in Setup." : null;
            if (retrySilence && !once && silentSamples >= 5*RATE) return null;
            String result = decoder.feed(frame, read, now);
            if (once && result != null) return result;
        }
        return once ? new JSONObject(rec.getFinalResult()).optString("text") : "";
    }

    /** Used by both the live stream and the device speech regression tests. */
    final class Decoder {
        private final Recognizer rec;
        private final Model model;
        private final Output output;
        private final boolean once;
        private final short[] clip = new short[RATE * 16];
        private int count;
        Decoder(Recognizer rec, Model model, Output output, boolean once, Recognizer openSpeech) {
            this(rec,model,output,once);
            unrestricted = openSpeech;
        }
        Decoder(Recognizer rec, Model model, Output output, boolean once) {
            this.rec = rec;
            this.model = model;
            this.output = output;
            this.once = once;
        }
        private boolean freeMode;
        void reset() {
            rec.reset();
            if (unrestricted != null) unrestricted.reset();
            count = 0;
        }

        String feed(short[] frame, int read, long now) throws Exception {
            boolean free = unrestricted != null && wake.feedback(now) == VoiceWindow.Feedback.AWAKE;
            if (free != freeMode) { reset(); freeMode = free; }
            Recognizer active = free ? unrestricted : rec;
            System.arraycopy(frame, 0, clip, count, read);
            count += read;
            boolean end = active.acceptWaveForm(frame, read);
            boolean limit = count + RATE/10 > clip.length;
            if (!end && !limit) return null;
            JSONObject result = new JSONObject(end ? active.getResult() : active.getFinalResult());
            String text = result.optString("text");
            if (once) return limit || !text.isEmpty() ? text : null;
            if (free) {
                count = 0;
                if (!resetRequested && !stopped) {
                    Command spoken = wake.free(text,now);
                    if (spoken != null) output.command(spoken);
                }
                return null;
            }
            JSONArray words = result.optJSONArray("result");
            int index = Command.wakeIndex(Command.normalize(text));
            double score = 0;
            if (index >= 0 && words != null && words.length() > index)
                score = words.getJSONObject(index).optDouble("conf", 0);
            if (resetRequested || stopped) { count = 0; return null; }
            Command c = wake.accept(text, score, now);
            if (!stopped && index >= 0 && wake.feedback(now) == VoiceWindow.Feedback.AWAKE) output.woke();
            if (c != null && c.kind == Command.Kind.TEXT && !c.body.isEmpty()) {
                // Dictation is data, never a second command.
                try (Recognizer dictation = new Recognizer(model, RATE)) {
                    dictation.acceptWaveForm(clip, count);
                    String sentence = new JSONObject(dictation.getFinalResult()).optString("text");
                    int start = sentence.indexOf(" saying ");
                    String body = start < 0 ? "" : sentence.substring(start + 8).trim();
                    c = new Command(Command.Kind.TEXT, c.target, 0, body);
                }
            }
            if (!stopped && c != null) output.command(c);
            count = 0;
            return null;
        }
    }
}
