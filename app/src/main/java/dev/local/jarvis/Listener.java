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
    private final Speech speech = new Speech();
    private final Runnable expire = this::clearPending;
    private final Runnable alarm = this::alarm;
    private NotificationManager notifications;
    private PowerManager.WakeLock cpu;
    private TextToSpeech tts;
    private boolean voiceReady;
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
                startForeground(SERVICE_ID, foreground(), types);
            } else startForeground(SERVICE_ID, foreground());
            cpu = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Jarvis:Voice");
            cpu.acquire(); // Lifetime is explicitly tied to the user-controlled listening session.
            configureVoice();
            new Thread(this::run, "LocalCommands").start();
        } catch (RuntimeException e) {
            status = "Couldn’t start. Check microphone access and try again.";
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private void run() {
        try {
            Directory index = new Directory(this);
            List<String> grammar = Command.grammar(index.apps.keySet(), Directory.people(this).getAll().keySet());
            speech.listen(this, grammar, new Speech.Output() {
                public void ready() {
                    ui.post(() -> {
                        if (live != Listener.this) return;
                        directory = index;
                        ready = true;
                        refresh();
                    });
                }
                public void command(Command c) {
                    ui.post(() -> {
                        if (live == Listener.this) execute(c);
                    });
                }
            });
        } catch (Exception | LinkageError e) {
            ui.post(() -> {
                if (live != this) return;
                status = "Voice stopped. Check free space and microphone access, then retry.";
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
            if (live != this || result != TextToSpeech.SUCCESS || tts == null) return;
            Set<Voice> voices = tts.getVoices();
            if (voices == null) return;
            Voice selected = null;
            for (Voice v : voices) {
                if (!"en".equals(v.getLocale().getLanguage()) || v.isNetworkConnectionRequired()
                        || (v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))) continue;
                selected = v;
                if (Locale.US.equals(v.getLocale())) break;
            }
            if (selected != null) voiceReady = tts.setVoice(selected) == TextToSpeech.SUCCESS;
        }));
    }
    private void reply(String text) {
        status = text;
        // Only generic responses go to this public notification, never a name or message.
        publicReply = text;
        refresh();
        if (voiceReady && MainActivity.prefs(this).getBoolean("voice", true)
                && tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reply") == TextToSpeech.SUCCESS) {
            speech.quietUntil = SystemClock.elapsedRealtime() + Math.min(4400, 600 + 58L * text.length());
        }
    }

    float level() { return speech.level; }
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
                    reply(on ? "Flashlight on." : "Flashlight off.");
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
                case LIGHT_ON: light(true); break;
                case LIGHT_OFF: light(false); break;
                case PLAY: media(KeyEvent.KEYCODE_MEDIA_PLAY, "Play"); break;
                case PAUSE: media(KeyEvent.KEYCODE_MEDIA_PAUSE, "Pause"); break;
                case NEXT: media(KeyEvent.KEYCODE_MEDIA_NEXT, "Next"); break;
                case PREVIOUS: media(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous"); break;
                case LOUDER: case QUIETER:
                    AudioManager audio = getSystemService(AudioManager.class);
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, c.kind == Command.Kind.LOUDER
                            ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                    status = "Media volume " + audio.getStreamVolume(AudioManager.STREAM_MUSIC) + " of "
                            + audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) + ".";
                    break;
                case TIME: reply("It’s " + DateFormat.getTimeInstance(DateFormat.SHORT, Locale.US).format(new Date()) + "."); break;
                case BATTERY:
                    int charge = getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                    reply(charge >= 0 && charge <= 100 ? "Battery at " + charge + " percent." : "Battery level unavailable.");
                    break;
                case TIMER:
                    if (timerEnd > 0) { reply("Cancel the current timer first."); break; }
                    notifications.cancel(TIMER_ID);
                    timerEnd = SystemClock.elapsedRealtime() + c.seconds * 1000L;
                    ui.postDelayed(alarm, c.seconds * 1000L);
                    reply("Timer set for " + Command.duration(c.seconds) + ".");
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
                case HELP: reply("Try flashlight on, volume up, or set a timer for five minutes."); break;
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
        if (authenticating && valid(ticket)) return;
        clearPending();
        pending = c;
        ticket = ++sequence;
        expires = SystemClock.elapsedRealtime() + 60000;
        ui.postDelayed(expire, 60000);
        Intent gate = new Intent(this, UnlockActivity.class).putExtra("ticket", ticket).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent tap = PendingIntent.getActivity(this, ticket, gate, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_ONE_SHOT);
        notifications.notify(REQUEST_ID, base(REQUEST).setContentTitle("Continue with Jarvis")
                .setContentText("Tap to continue. Android may ask you to unlock.")
                .setContentIntent(tap).setAutoCancel(true).setTimeoutAfter(60000).build());
        if (Assistant.current != null || MainActivity.visible || Build.VERSION.SDK_INT < 29) {
            try {
                Context origin = Assistant.current == null ? this : Assistant.current;
                origin.startActivity(gate);
                status = "Waiting for Android.";
                return;
            } catch (RuntimeException ignored) {}
        }
        reply("Tap the Jarvis notification to continue.");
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
        if (c.kind == Command.Kind.UNLOCK) { status = "Phone unlocked."; return; }
        try {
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
            live = null;
            speech.stopped = true;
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
