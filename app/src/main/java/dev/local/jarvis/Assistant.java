package dev.local.jarvis;

import android.content.*;
import android.os.*;
import android.service.voice.*;
import android.speech.*;
import java.util.*;

/** Optional Android assistant role. Does not request screenshots or screen contents. */
public final class Assistant extends VoiceInteractionService {
    static Assistant current;
    @Override public void onReady() {
        super.onReady();
        current = this;
        setDisabledShowContext(VoiceInteractionSession.SHOW_WITH_ASSIST | VoiceInteractionSession.SHOW_WITH_SCREENSHOT);
    }
    @Override public void onShutdown() {
        if (current == this) current = null;
        super.onShutdown();
    }
    @Override public void onDestroy() {
        if (current == this) current = null;
        super.onDestroy();
    }
    private static final String REQUEST="dev.local.jarvis.REQUEST";
    void present(int ticket) {
        Bundle args=new Bundle();
        args.putInt(REQUEST,ticket);
        showSession(args,0);
    }
    @Override public void onLaunchVoiceAssistFromKeyguard() { openPanel(); }
    private void openPanel() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
    }

    public static final class Session extends VoiceInteractionSessionService {
        @Override public VoiceInteractionSession onNewSession(Bundle args) {
            return new VoiceInteractionSession(this) {
                @Override public void onShow(Bundle args, int flags) {
                    super.onShow(args, flags);
                    try {
                        if (args!=null && args.containsKey(REQUEST)) {
                            Listener l=Listener.live;
                            int ticket=args.getInt(REQUEST,-1);
                            if (l!=null && l.valid(ticket)) {
                                try { startAssistantActivity(l.gate()); }
                                catch (RuntimeException ignored) { l.openGate(ticket); }
                            }
                        } else if (current!=null) current.openPanel();
                    } finally { hide(); }
                }
            };
        }
    }

    /** Some versions of Android select a speech service alongside the assistant. */
    public static final class Dictation extends RecognitionService {
        private final Handler ui = new Handler(Looper.getMainLooper());
        private Speech active;
        @Override protected void onStartListening(Intent request, Callback cb) {
            if (active != null || Listener.live != null) {
                error(cb, SpeechRecognizer.ERROR_RECOGNIZER_BUSY);
                return;
            }
            Speech speech = new Speech();
            active = speech;
            new Thread(() -> {
                try {
                    String result = speech.listen(this, null, new Speech.Output() {
                        public void ready() {
                            try { cb.readyForSpeech(new Bundle()); } catch (RemoteException e) { speech.stopped = true; }
                        }
                        public void command(Command c) {}
                    });
                    ui.post(() -> {
                        if (active != speech) return;
                        active = null;
                        if (result.isEmpty()) { error(cb, SpeechRecognizer.ERROR_NO_MATCH); return; }
                        Bundle data = new Bundle();
                        data.putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, new ArrayList<>(Collections.singleton(result)));
                        try { cb.results(data); } catch (RemoteException ignored) {}
                    });
                } catch (Exception | LinkageError e) {
                    ui.post(() -> {
                        if (active == speech) {
                            active = null;
                            error(cb, SpeechRecognizer.ERROR_AUDIO);
                        }
                    });
                }
            }, "OneShotSpeech").start();
        }
        private void error(Callback cb, int code) {
            try { cb.error(code); } catch (RemoteException ignored) {}
        }
        @Override protected void onStopListening(Callback cb) {
            if (active != null) active.stop();
        }
        @Override protected void onCancel(Callback cb) {
            if (active != null) active.stop();
            active = null;
        }
        @Override public void onDestroy() { onCancel(null); super.onDestroy(); }
    }
}
