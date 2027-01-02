package dev.local.jarvis;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;

/** Android owns authentication. No private content is displayed over the lock screen. */
public final class UnlockActivity extends Activity {
    private int ticket,attempt;
    private boolean active,requested,waitingForRetry;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private KeyguardManager lock;
    private TextView prompt;
    private Button retry;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        lock=getSystemService(KeyguardManager.class);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        LinearLayout panel=new LinearLayout(this);
        panel.setBackgroundColor(0xff081219);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        int pad=(int)(24*getResources().getDisplayMetrics().density);
        panel.setPadding(pad,pad,pad,pad);
        prompt=new TextView(this);
        prompt.setTextColor(0xfff1f6f6);
        prompt.setTextSize(20);
        prompt.setPadding(0,0,0,pad);
        prompt.setGravity(Gravity.CENTER);
        panel.addView(prompt);
        retry=new Button(this);
        retry.setText("Show Android unlock");
        retry.setOnClickListener(v -> {
            requested=waitingForRetry=false;
            retry.setVisibility(View.GONE);
            request();
        });
        panel.addView(retry);
        Button cancel=new Button(this);
        cancel.setText("Cancel");
        cancel.setOnClickListener(v -> finish());
        panel.addView(cancel);
        setContentView(panel);
        accept(getIntent());
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (ticket==intent.getIntExtra("ticket",-1) && valid()) {
            if (waitingForRetry) retry.performClick();
            return;
        }
        setIntent(intent);
        accept(intent);
    }
    private void accept(Intent intent) {
        ticket=intent.getIntExtra("ticket",-1);
        attempt++;
        requested=waitingForRetry=false;
        handler.removeCallbacksAndMessages(null);
        if (!valid()) { finish(); return; }
        prompt.setText("Unlock with Android to continue");
        retry.setVisibility(View.GONE);
        handler.postDelayed(this::finish,Math.max(1,Listener.live.expires-SystemClock.elapsedRealtime()));
        if (active) handler.post(this::request);
    }
    private boolean valid() {
        return !isFinishing() && !isDestroyed() && Listener.live!=null && Listener.live.valid(ticket);
    }
    @Override protected void onResume() {
        super.onResume();
        active=true;
        if (!valid()) { finish(); return; }
        Listener.live.presenting(ticket);
        // Request dismissal only after Android has attached and shown the window.
        prompt.postOnAnimation(() -> handler.postDelayed(this::request,120));
    }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus && active) handler.post(this::request);
    }
    @Override protected void onPause() {
        active=false;
        super.onPause();
    }
    private boolean locked() { return lock.isKeyguardLocked() || lock.isDeviceLocked(); }
    private void request() {
        if (!active || !valid()) return;
        if (!locked()) { complete(); return; }
        if (requested || waitingForRetry || !prompt.isAttachedToWindow()) return;
        requested=true;
        final int id=++attempt;
        prompt.setText("Use Android authentication to continue");
        try {
            lock.requestDismissKeyguard(this,new KeyguardManager.KeyguardDismissCallback() {
                @Override public void onDismissSucceeded() { settle(id,12); }
                @Override public void onDismissCancelled() { if (attempt==id && valid()) finish(); }
                @Override public void onDismissError() { offerRetry(id); }
            });
            // Some vendor builds never call the dismissal callback.
            handler.postDelayed(() -> { if (requested && hasWindowFocus()) offerRetry(id); },4000);
        } catch (RuntimeException e) { offerRetry(id); }
    }
    private void settle(int id,int remaining) {
        if (!valid() || id!=attempt) return;
        if (!locked() && active) { complete(); return; }
        if (remaining>0) handler.postDelayed(() -> settle(id,remaining-1),125);
        else offerRetry(id);
    }
    private void offerRetry(int id) {
        if (!valid() || attempt!=id) return;
        if (!locked() && active) { complete(); return; }
        waitingForRetry=true;
        requested=false;
        prompt.setText("Android hasn’t unlocked yet. Retry or unlock normally to continue.");
        retry.setVisibility(View.VISIBLE);
    }
    private void complete() {
        if (!active || !valid() || locked()) return;
        setShowWhenLocked(false);
        Listener.live.complete(this,ticket);
        finish();
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (isFinishing() && Listener.live!=null && Listener.live.valid(ticket)) Listener.live.clearPending();
        super.onDestroy();
    }
}
