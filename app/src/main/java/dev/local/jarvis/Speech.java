package dev.local.jarvis;

import android.content.Context;
import android.media.*;
import android.os.SystemClock;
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
        void command(Command command);
    }

    volatile boolean stopped;
    volatile float level;
    volatile long quietUntil;

    private static File extract(Context context) throws IOException {
        File dir = new File(context.getNoBackupFilesDir(), MODEL);
        File marker = new File(dir, "ready");
        if (marker.isFile()) return dir;
        byte[] buffer = new byte[65536];
        try (ZipInputStream zip = new ZipInputStream(context.getAssets().open("english.zip"))) {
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

    // With no grammar, return one utterance to Android's explicit speech request.
    String listen(Context context, List<String> grammar, Output output) throws Exception {
        synchronized (MIC) {
            if (stopped) return "";
            LibVosk.vosk_set_log_level(-2);
            try (Model model = new Model(extract(context).getAbsolutePath());
                 Recognizer rec = grammar == null ? new Recognizer(model, RATE)
                         : new Recognizer(model, RATE, new JSONArray(grammar).toString())) {
                if (stopped) return "";
                rec.setWords(true);
                int size = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                if (size <= 0) throw new IOException("Audio format unavailable");
                AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,
                        RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(32000, size * 2));
                try {
                    if (mic.getState() != AudioRecord.STATE_INITIALIZED) throw new IOException("Microphone unavailable");
                    mic.startRecording();
                    if (mic.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) throw new IOException("Microphone busy");
                    output.ready();
                    return stream(mic, rec, model, output, grammar == null);
                } finally {
                    mic.release();
                }
            }
        }
    }

    private String stream(AudioRecord mic, Recognizer rec, Model model, Output output, boolean once) throws Exception {
        short[] frame = new short[1600];
        short[] clip = new short[RATE * 16];
        int count = 0;
        boolean ignoring = false;
        while (!stopped && count < clip.length) {
            int read = mic.read(frame, 0, frame.length);
            if (read <= 0) throw new IOException("Microphone disconnected");
            if (quietUntil > SystemClock.elapsedRealtime()) {
                if (!ignoring) rec.reset();
                ignoring = true;
                level = 0;
                count = 0;
                continue;
            }
            ignoring = false;
            long energy = 0;
            for (int i = 0; i < read; i++) energy += frame[i] * frame[i];
            level = (float)Math.min(1, Math.sqrt(energy / (double)read) / 2700);
            if (count + read > clip.length) {
                if (once) break;
                rec.reset();
                count = 0;
            }
            System.arraycopy(frame, 0, clip, count, read);
            count += read;
            if (rec.acceptWaveForm(frame, read)) {
                JSONObject result = new JSONObject(rec.getResult());
                if (once) {
                    if (!result.optString("text").isEmpty()) return result.optString("text");
                } else {
                    Command c = decode(result, model, clip, count);
                    if (!stopped && c != null) output.command(c);
                    count = 0;
                }
            }
            if (!once && count == clip.length) {
                rec.reset();
                count = 0;
            }
        }
        return once ? new JSONObject(rec.getFinalResult()).optString("text") : "";
    }

    static Command decode(JSONObject result, Model model, short[] clip, int count) throws Exception {
        String text = result.optString("text");
        Command c = Command.parse(text);
        if (c == null) return null;
        JSONArray words = result.optJSONArray("result");
        int wake = text.startsWith("hey ") ? 1 : 0;
        if (words == null || words.length() <= wake || words.getJSONObject(wake).optDouble("conf", 0) < 0.78) return null;
        if (c.kind != Command.Kind.TEXT || c.body.isEmpty()) return c;

        // Decode free-form words separately. Never treat the message as a second command.
        try (Recognizer free = new Recognizer(model, RATE)) {
            free.acceptWaveForm(clip, count);
            String sentence = new JSONObject(free.getFinalResult()).optString("text");
            int start = sentence.indexOf(" saying ");
            String body = start < 0 ? "" : sentence.substring(start + 8).trim();
            return new Command(Command.Kind.TEXT, c.target, 0, body);
        }
    }
}
