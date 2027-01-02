package dev.local.jarvis;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.hardware.camera2.*;
import android.media.*;
import android.os.*;
import android.speech.tts.*;
import android.view.KeyEvent;
import java.text.DateFormat;
import java.util.*;

public final class Listener extends Service {
    private static final String LISTENING = "listening", REQUEST = "requests", TIMERS = "timer";
    private static final int SERVICE_ID = 1, REQUEST_ID = 2, TIMER_ID = 3;
    static Listener live;
    static String status = "";
    private static int sequence;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private volatile Speech speech;
    private final Runnable expire = this::clearPending;
    private final Runnable alarm = this::alarm;
    private NotificationManager notifications;
    private PowerManager.WakeLock cpu;
    private TextToSpeech tts;
    private boolean voiceReady;
    private Voice english, hindi;
    Chat chat;
    private boolean privateReply;
    private final Runnable followUp = () -> {
        if (chat != null && !chat.busy && unlocked() && speech != null && !speech.stopped)
            speech.followUp();
    };
    private boolean mixed;
    private DraftActivity dictating;
    private int draftToken;
    boolean hindiMode() { return mixed; }
    private void beep() {
        try {
            if (cue == null) cue = new ToneGenerator(AudioManager.STREAM_MUSIC,45);
            cue.startTone(ToneGenerator.TONE_PROP_BEEP,90);
        } catch (RuntimeException ignored) {}
    }
    int beginDraft(DraftActivity activity) {
        endChat();
        dictating=activity;
        tapToSpeak();
        speech.dictate(++draftToken);
        beep();
        return draftToken;
    }
    void endDraft(DraftActivity activity) {
        if (dictating!=activity) return;
        dictating=null;
        if (speech!=null) speech.dictate(0);
    }
    private boolean unlocked() {
        KeyguardManager k = getSystemService(KeyguardManager.class);
        return MainActivity.visible && !k.isDeviceLocked() && !k.isKeyguardLocked();
    }
    void endChat() {
        if (chat != null) {
            ui.removeCallbacks(followUp);
            if (speech != null) speech.wake.clear();
            chat.close();
            chat = null;
            status = "";
            if (privateReply && tts != null) {
                try { tts.stop(); } catch (RuntimeException ignored) {}
            }
            if (privateReply && speech != null) speech.quietUntil = SystemClock.elapsedRealtime()+200;
            privateReply = false;
        }
    }
    private void talk(String question) {
        boolean hi = hindiMode();
        String local = Conversation.local(question,hi);
        Chat session = chat;
        if (session != null && question.matches("end chat|stop chat|चैट बंद करो")) { endChat(); return; }
        if (local != null && session == null) { reply(local); return; }
        if (session == null || !unlocked()) {
            reply(hi ? "इस question के लिए Online chat शुरू करें।" : "For an open question, enable Online chat on the Voice screen.");
            return;
        }
        if (session.busy) return;
        if (question.matches(".*(whatsapp|what.s app|whats app|व्हाट्स|वाट्स|saying).*")) {
            reply("For a message, end chat and say WhatsApp followed by a saved name.");
            return;
        }
        session.busy = true;
        status = hi ? "सोच रहा हूँ…" : "Thinking…";
        new Thread(() -> {
            String result;
            try { result = session.ask(question,hi); }
            catch (Exception e) {
                String notice=e instanceof Chat.RequestError ? e.getMessage() : session.provider.label+" chat unavailable. Check your connection and try again.";
                ui.post(() -> {
                    if (session!=chat || live!=this) return;
                    endChat();
                    status=notice;
                });
                return;
            }
            String answer = result;
            ui.post(() -> {
                session.busy = false;
                if (chat != session || live != this || !unlocked()) return;
                status = answer;
                speak(answer,true);
                if (speech.quietUntil <= SystemClock.elapsedRealtime()) ui.postDelayed(followUp,350);
            });
        },"Chat").start();
    }
    private boolean speechChecked;
    private ToneGenerator cue;
    private long utterance;
    private boolean authenticating;
    private String publicReply;
    private String torch;
    private Directory directory;
    private Command pending;
    private int ticket;
    long expires, timerEnd;
    boolean ready;

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || "stop".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (live != null) return START_NOT_STICKY;
        live = this;
        status = "";
        notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(LISTENING, "Microphone", NotificationManager.IMPORTANCE_LOW));
        notifications.createNotificationChannel(new NotificationChannel(REQUEST, "Unlock requests", NotificationManager.IMPORTANCE_HIGH));
        notifications.createNotificationChannel(new NotificationChannel(TIMERS, "Timers", NotificationManager.IMPORTANCE_HIGH));
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                int types = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
                if (canUseTorch()) types |= ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
                try {
                    startForeground(SERVICE_ID, foreground(), types);
                } catch (SecurityException cameraDenied) {
                    if ((types & ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA) == 0) throw cameraDenied;
                    startForeground(SERVICE_ID,foreground(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
                }
            } else startForeground(SERVICE_ID, foreground());
            cpu = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Jarvis:Voice");
            cpu.acquire(); // Lifetime is explicitly tied to the user-controlled listening session.
            try { configureVoice(); } catch (RuntimeException ignored) { speechChecked = true; }
            restartAudio();
        } catch (RuntimeException e) {
            status = "Couldn’t start. Check microphone access and try again.";
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    void restartAudio() {
        if (speech != null) speech.stop();
        ready = false;
        status = "";
        publicReply = null;
        Speech next = new Speech();
        speech = next;
        next.quietUntil = SystemClock.elapsedRealtime();
        refresh();
        new Thread(() -> run(next), "LocalCommands").start();
    }

    void timeTest() {
        speech.wake.clear();
        execute(new Command(Command.Kind.TIME));
    }

    void tapToSpeak() {
        ui.removeCallbacks(followUp);
        if (!ready) return;
        if (tts != null && voiceReady) {
            try { tts.stop(); } catch (RuntimeException e) { voiceReady = false; }
        }
        utterance++;
        speech.quietUntil = 0;
        status = "";
        speech.tap();
    }

    void leaveScreen() { endChat(); if (speech != null) speech.wake.leaveScreen(); }

    String voiceState() {
        if (!MainActivity.prefs(this).getBoolean("voice",true)) return "Spoken replies are off.";
        if (speechChecked && english!=null && hindi==null) return "English voice ready. Add a Hindi voice for spoken Hinglish.";
        if (voiceReady) return getSystemService(AudioManager.class).getStreamVolume(AudioManager.STREAM_MUSIC) == 0
                ? "Media volume is muted." : english!=null && hindi!=null ? "English and Hinglish voices ready." : "System voice ready.";
        if (!speechChecked) return "Checking the English voice…";
        return "No offline English voice. Install one in Text-to-speech settings.";
    }

    String inputIssue() { return speech == null ? null : speech.problem; }
    VoiceWindow.Feedback feedback() {
        return ready ? speech.wake.feedback(SystemClock.elapsedRealtime()) : VoiceWindow.Feedback.NONE;
    }
    String inputState() {
        if (!ready) return "Loading English and Hinglish recognition…";
        if (inputIssue() != null) return inputIssue();
        long now = SystemClock.elapsedRealtime();
        if (speech.quietUntil > now) return "Speaking…";
        switch (feedback()) {
            case AWAKE: return "Say one command now, like “what time is it?”";
            case MATCHED: return "Command recognized";
            case UNKNOWN: return "I heard you but didn’t match that command. Try “battery level”.";
            case MISSED_WAKE: return "I heard speech but missed “Jarvis”. Tap the waveform and say “time”.";
            case TIMED_OUT: return "No command heard. Say “Jarvis” again or tap the waveform.";
            default:
                return now - speech.lastSound < 1300 ? "Microphone picking up sound" : "Tap the waveform to speak without “Jarvis”.";
        }
    }

    private void run(Speech engine) {
        try {
            Directory index = new Directory(this);
            List<String> grammar = Command.grammar(index.apps.keySet(), Directory.people(this).getAll().keySet());
            engine.listen(this, grammar, new Speech.Output() {
                public void ready() {
                    ui.post(() -> {
                        if (live != Listener.this || speech != engine) return;
                        directory = index;
                        ready = true;
                        refresh();
                    });
                }
                public void woke() {
                    ui.post(() -> {
                        if (live != Listener.this || speech != engine) return;
                        status = "";
                        beep();
                    });
                }
                public void draft(int id,String text) {
                    ui.post(() -> {
                        if (live==Listener.this && speech==engine && dictating!=null && id==draftToken)
                            dictating.receive(id,text);
                    });
                }
                public void command(Command c) { command(c,false); }
                public void command(Command c,boolean hinglish) {
                    ui.post(() -> {
                        if (live == Listener.this && speech == engine && dictating==null) {
                            mixed=hinglish;
                            execute(c);
                        }
                    });
                }
            });
        } catch (Exception | LinkageError e) {
            ui.post(() -> {
                if (live != this || speech != engine) return;
                if (e instanceof SecurityException) status = "Allow microphone access in Setup → App permissions.";
                else if (e instanceof LinkageError) status = "The speech library failed to load. Reinstall the full APK.";
                else if (e.getMessage() != null && e.getMessage().contains("Microphone"))
                    status = "Microphone unavailable. End calls or other recordings and try the other input in Setup.";
                else status = "Speech model unavailable. Check storage and restart listening.";
                stopSelf();
            });
        }
    }

    private Notification.Builder base(String channel) {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, channel).setContentIntent(open).setSmallIcon(R.drawable.wave)
                .setColor(0xff6fe6cc).setShowWhen(false).setVisibility(Notification.VISIBILITY_PUBLIC);
    }
    private Notification foreground() {
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, Listener.class).setAction("stop"),
                PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = base(LISTENING).setOngoing(true).setOnlyAlertOnce(true)
                .setContentTitle(ready ? "Listening for “Jarvis”" : "Starting Jarvis")
                .setContentText(publicReply == null ? "Voice recognition runs on this phone" : publicReply)
                .addAction(new Notification.Action.Builder(null, "Stop listening", stop).build());
        if (timerEnd > 0) b.setContentText("Timer running").setShowWhen(true).setUsesChronometer(true)
                .setChronometerCountDown(true).setWhen(System.currentTimeMillis() + timerEnd - SystemClock.elapsedRealtime());
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return b.build();
    }
    private void refresh() { notifications.notify(SERVICE_ID, foreground()); }

    private void configureVoice() {
        tts = new TextToSpeech(this, result -> ui.post(() -> {
            if (live != this) return;
            speechChecked = true;
            if (result != TextToSpeech.SUCCESS || tts == null) return;
            try {
                tts.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    public void onStart(String id) {}
                    public void onDone(String id) { finish(id); }
                    public void onError(String id) {
                        finish(id);
                        ui.post(() -> {
                            if (Long.toString(utterance).equals(id)) voiceReady = false;
                        });
                    }
                    private void finish(String id) {
                        ui.post(() -> {
                            if (live == Listener.this && speech != null && Long.toString(utterance).equals(id)) {
                                speech.quietUntil = SystemClock.elapsedRealtime() + 160;
                                if (privateReply && chat != null) ui.postDelayed(followUp,300);
                            }
                        });
                    }
                });
                Set<Voice> voices = tts.getVoices();
                if (voices == null) return;
                tts.setPitch(0.91f);
                tts.setSpeechRate(0.97f);
                for (Voice v : voices) {
                    if (v.isNetworkConnectionRequired()
                            || (v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))) continue;
                    if (v.getLocale().getLanguage().equals("hi")) hindi = v;
                    if (v.getLocale().getLanguage().equals("en") && (english == null || Locale.UK.equals(v.getLocale()))) english = v;
                }
                Voice selected = english!=null ? english : hindi;
                if (selected != null) voiceReady = tts.setVoice(selected) == TextToSpeech.SUCCESS;
            } catch (RuntimeException ignored) { voiceReady = false; }
        }));
    }
    private void reply(String text) {
        status = text;
        // Only generic responses go to this public notification, never a name or message.
        publicReply = text;
        refresh();
        speak(text,false);
    }
    private void speak(String text,boolean confidential) {
        ui.removeCallbacks(followUp);
        privateReply = confidential;
        Voice selected = Conversation.hindi(text) ? hindi : english;
        if (selected != null && tts != null && MainActivity.prefs(this).getBoolean("voice", true)) {
            try {
                voiceReady = tts.setVoice(selected) == TextToSpeech.SUCCESS;
                if (!voiceReady) return;
                if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, Long.toString(++utterance)) == TextToSpeech.SUCCESS)
                    speech.quietUntil = SystemClock.elapsedRealtime() + Math.min(120000, 1600 + 100L * text.length());
                else voiceReady = false;
            } catch (RuntimeException ignored) { voiceReady = false; }
        }
    }

    float level() { return speech == null ? 0 : speech.level; }
    private boolean canUseTorch() {
        return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }
    private void light(boolean on) {
        if (!canUseTorch()) { reply("Enable the flashlight in Setup first."); return; }
        try {
            CameraManager manager = getSystemService(CameraManager.class);
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics camera = manager.getCameraCharacteristics(id);
                if (Boolean.TRUE.equals(camera.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))
                        && Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK).equals(camera.get(CameraCharacteristics.LENS_FACING))) {
                    manager.setTorchMode(id, on);
                    torch = on ? id : null;
                    reply(hindiMode() ? (on ? "Flashlight on कर दी।" : "Flashlight off कर दी।") : (on ? "Flashlight on." : "Flashlight off."));
                    return;
                }
            }
        } catch (CameraAccessException | RuntimeException ignored) {}
        reply("Flashlight unavailable.");
    }
    private void media(int code, String label) {
        AudioManager audio = getSystemService(AudioManager.class);
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        status = label + " sent to your media player.";
    }
    private void execute(Command c) {
        if (c.needsUnlock()) { request(c); return; }
        try {
            switch (c.kind) {
                case TALK: talk(c.body); break;
                case LOCK:
                    if (!ScreenLock.enabled(this)) { reply("Enable Screen lock in Setup first."); break; }
                    endChat();
                    ScreenLock.lock(this);
                    status = "Lock requested.";
                    break;
                case LIGHT_ON: light(true); break;
                case LIGHT_OFF: light(false); break;
                case PLAY: media(KeyEvent.KEYCODE_MEDIA_PLAY, "Play"); break;
                case PAUSE: media(KeyEvent.KEYCODE_MEDIA_PAUSE, "Pause"); break;
                case NEXT: media(KeyEvent.KEYCODE_MEDIA_NEXT, "Next"); break;
                case PREVIOUS: media(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous"); break;
                case CHARGING:
                    reply(getSystemService(BatteryManager.class).isCharging() ? "The phone is charging." : "The phone is running on battery.");
                    break;
                case MUTE: case UNMUTE: case VOLUME:
                    AudioManager music=getSystemService(AudioManager.class);
                    if (c.kind==Command.Kind.VOLUME) {
                        int max=music.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                        music.setStreamVolume(AudioManager.STREAM_MUSIC,Math.round(max*c.seconds/100f),AudioManager.FLAG_SHOW_UI);
                    } else music.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        c.kind==Command.Kind.MUTE?AudioManager.ADJUST_MUTE:AudioManager.ADJUST_UNMUTE,AudioManager.FLAG_SHOW_UI);
                    status="Media volume changed.";
                    break;
                case LOUDER: case QUIETER:
                    AudioManager audio = getSystemService(AudioManager.class);
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, c.kind == Command.Kind.LOUDER
                            ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                    status = "Media volume " + audio.getStreamVolume(AudioManager.STREAM_MUSIC) + " of "
                            + audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) + ".";
                    break;
                case TIME: reply((hindiMode() ? "अभी time है " : "It’s ") + DateFormat.getTimeInstance(DateFormat.SHORT, Locale.US).format(new Date()) + "."); break;
                case BATTERY:
                    int charge = getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                    reply(charge >= 0 && charge <= 100 ? (hindiMode() ? "Battery " + charge + " percent है।" : "Battery at " + charge + " percent.") : "Battery level unavailable.");
                    break;
                case TIMER:
                    if (timerEnd > 0) { reply("Cancel the current timer first."); break; }
                    notifications.cancel(TIMER_ID);
                    timerEnd = SystemClock.elapsedRealtime() + c.seconds * 1000L;
                    ui.postDelayed(alarm, c.seconds * 1000L);
                    reply(hindiMode() ? Command.duration(c.seconds)+" का timer लगा दिया।" : "Timer set for " + Command.duration(c.seconds) + ".");
                    break;
                case TIMER_LEFT:
                    int left = (int)Math.max(0, (timerEnd - SystemClock.elapsedRealtime() + 999) / 1000);
                    reply(timerEnd == 0 ? "No timer running." : (left >= 60 ? Command.duration(left / 60 * 60) + " " : "")
                            + (left % 60 == 0 ? "" : Command.duration(left % 60) + " ") + "left.");
                    break;
                case CANCEL_TIMER:
                    ui.removeCallbacks(alarm);
                    boolean hadTimer = timerEnd > 0;
                    timerEnd = 0;
                    reply(hadTimer ? "Timer canceled." : "No timer running.");
                    break;
                case STOP: status = "Listening stopped."; stopSelf(); break;
                case HELP: reply("Try Wi-Fi settings, WhatsApp Mom, flashlight on or what time is it."); break;
                default: status = "Try a phrase from Commands."; break;
            }
        } catch (RuntimeException e) { reply("Android couldn’t do that right now."); }
    }
    private void alarm() {
        timerEnd = 0;
        notifications.notify(TIMER_ID, base(TIMERS).setContentTitle("Time’s up").setContentText("Your Jarvis timer has finished.")
                .setAutoCancel(true).setCategory(Notification.CATEGORY_ALARM).build());
        reply("Time’s up.");
    }

    private void request(Command c) {
        if (authenticating && valid(ticket)) { status="Finish the current Android unlock request."; return; }
        if (c.kind==Command.Kind.UNLOCK && getSystemService(PowerManager.class).isInteractive()) {
            KeyguardManager keyguard=getSystemService(KeyguardManager.class);
            if (!keyguard.isKeyguardLocked() && !keyguard.isDeviceLocked()) {
                reply("Your phone is already unlocked.");
                return;
            }
        }
        clearPending();
        pending = c;
        ticket = ++sequence;
        expires = SystemClock.elapsedRealtime() + 60000;
        ui.postDelayed(expire, 60000);
        Intent gate = gate();
        PendingIntent tap = PendingIntent.getActivity(this, ticket, gate, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_ONE_SHOT);
        notifications.notify(REQUEST_ID, base(REQUEST).setContentTitle("Continue with Jarvis")
                .setContentText("Tap to continue. Android may ask you to unlock.")
                .setContentIntent(tap).setAutoCancel(true).setTimeoutAfter(60000).build());
        if (!MainActivity.visible && Assistant.current==null && Build.VERSION.SDK_INT>=29) {
            reply("Tap the Jarvis notification to continue.");
            return;
        }
        int current=ticket;
        status="Requesting Android authentication…";
        if (!MainActivity.visible && Assistant.current!=null) {
            try { Assistant.current.present(current); }
            catch (RuntimeException e) { openGate(current); }
            ui.postDelayed(() -> openGate(current),1400);
        } else openGate(current);
        ui.postDelayed(() -> {
            if (valid(current) && !authenticating) reply("Tap the Jarvis notification to continue.");
        },3200);
    }
    Intent gate() {
        return new Intent(this,UnlockActivity.class).putExtra("ticket",ticket)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }
    void openGate(int candidate) {
        if (!valid(candidate) || authenticating) return;
        try {
            Context origin=Assistant.current==null ? this : Assistant.current;
            origin.startActivity(gate());
        } catch (RuntimeException ignored) { /* The notification remains available. */ }
    }
    boolean valid(int candidate) {
        return pending != null && ticket == candidate && SystemClock.elapsedRealtime() < expires;
    }
    void presenting(int candidate) {
        if (valid(candidate)) authenticating = true;
    }
    void clearPending() {
        if (pending != null) status = "";
        pending = null;
        authenticating = false;
        ui.removeCallbacks(expire);
        notifications.cancel(REQUEST_ID);
    }
    void complete(Activity activity, int candidate) {
        if (!valid(candidate)) return;
        KeyguardManager keyguard = getSystemService(KeyguardManager.class);
        if (keyguard.isDeviceLocked() || keyguard.isKeyguardLocked()) { clearPending(); return; }
        Command c = pending;
        clearPending();
        if (c.kind == Command.Kind.UNLOCK) { reply("Phone unlocked."); return; }
        try {
            if (c.kind==Command.Kind.WHATSAPP || c.kind==Command.Kind.WA_CHAT) {
                if (PhoneActions.whatsApp(this)==null) { reply("Install WhatsApp to use this command."); return; }
                String phone=c.target.isEmpty()?"":Directory.people(this).getString(c.target,null);
                if (phone==null) { reply("Save that contact in Setup first."); return; }
                if (!phone.isEmpty() && !phone.matches("[+][1-9][0-9]{6,14}")) {
                    reply("Save the WhatsApp number with a plus sign and country code in Setup."); return;
                }
                if (c.kind==Command.Kind.WHATSAPP && (c.body.isEmpty() || c.body.contains("[unk]"))) {
                    activity.startActivity(new Intent(this,DraftActivity.class).putExtra("name",c.target)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } else if (!PhoneActions.message(activity,phone,c.body)) reply("Could not open WhatsApp.");
                else status="Review the chat in WhatsApp.";
                return;
            }
            if (c.kind==Command.Kind.PANEL || c.kind==Command.Kind.ALARM || c.kind==Command.Kind.SEARCH) {
                if (PhoneActions.run(activity,c)) status="Check the controls on your phone.";
                else reply("There is no compatible app for this action.");
                return;
            }
            Intent target = directory.lookup(this, c);
            if (target == null) {
                reply(c.kind == Command.Kind.OPEN ? "I couldn’t match that app." : "Check your contact shortcuts in Setup.");
                return;
            }
            activity.startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            status = c.kind == Command.Kind.OPEN ? "App opened." : "Review the number before continuing.";
        } catch (RuntimeException e) { reply("No compatible app was available."); }
    }
    @Override public void onDestroy() {
        if (live == this) {
            endChat();
            if (dictating!=null) { dictating.finish(); dictating=null; }
            live = null;
            if (speech != null) speech.stop();
            if (cue != null) cue.release();
            clearPending();
            ui.removeCallbacksAndMessages(null);
            if (cpu != null && cpu.isHeld()) cpu.release();
            if (tts != null) { tts.stop(); tts.shutdown(); }
            if (torch != null) {
                try { getSystemService(CameraManager.class).setTorchMode(torch, false); }
                catch (CameraAccessException | RuntimeException ignored) {}
            }
            stopForeground(STOP_FOREGROUND_REMOVE);
        }
        super.onDestroy();
    }
}
