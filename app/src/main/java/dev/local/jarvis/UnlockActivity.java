package dev.local.jarvis;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.TextView;

/** This window never displays private data. Android alone handles authentication. */
public final class UnlockActivity extends Activity {
    private int ticket;
    private boolean requested;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private KeyguardManager lock;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        lock = getSystemService(KeyguardManager.class);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        TextView prompt = new TextView(this);
        prompt.setText("Unlock with Android to continue");
        prompt.setGravity(Gravity.CENTER);
        prompt.setTextSize(18);
        setContentView(prompt);
        accept(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        accept(intent);
    }

    private void accept(Intent intent) {
        ticket = intent.getIntExtra("ticket", -1);
        handler.removeCallbacksAndMessages(null);
        if (!valid()) { finish(); return; }
        Listener.live.presenting(ticket);
        handler.postDelayed(this::finish, Math.max(1, Listener.live.expires - SystemClock.elapsedRealtime()));
    }
    private boolean valid() {
        return !isFinishing() && !isDestroyed() && Listener.live != null && Listener.live.valid(ticket);
    }
    @Override protected void onResume() {
        super.onResume();
        if (!valid()) { finish(); return; }
        if (!lock.isKeyguardLocked() && !lock.isDeviceLocked()) { complete(); return; }
        if (requested) return;
        requested = true;
        lock.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override public void onDismissSucceeded() { complete(); }
            @Override public void onDismissCancelled() { cancel(); }
            @Override public void onDismissError() { cancel(); }
        });
    }
    private void complete() {
        if (!valid()) { finish(); return; }
        if (lock.isDeviceLocked() || lock.isKeyguardLocked()) { cancel(); return; }
        setShowWhenLocked(false);
        Listener.live.complete(this, ticket);
        finish();
    }
    private void cancel() {
        if (valid()) Listener.live.clearPending();
        finish();
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (isFinishing() && Listener.live != null && Listener.live.valid(ticket)) Listener.live.clearPending();
        super.onDestroy();
    }
}
