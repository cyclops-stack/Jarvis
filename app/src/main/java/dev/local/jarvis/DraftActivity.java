package dev.local.jarvis;

import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;

/** One visible, unlocked dictation. Text is handed to WhatsApp for review, never to chat. */
public final class DraftActivity extends Activity {
    private final Handler ui=new Handler(Looper.getMainLooper());
    private TextView prompt;
    private Listener owner;
    private String number;
    private int session;

    private boolean allowed() {
        KeyguardManager keyguard=getSystemService(KeyguardManager.class);
        return owner!=null && owner==Listener.live && owner.ready && !keyguard.isKeyguardLocked()
                && !keyguard.isDeviceLocked() && !isFinishing();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        owner=Listener.live;
        if (!allowed() || state!=null) { finish(); return; }
        String name=getIntent().getStringExtra("name");
        if (name==null) { finish(); return; }
        number=name.isEmpty()?"":Directory.people(this).getString(name,null);
        if (number==null) { finish(); return; }
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(0xff081219);
        int pad=(int)(24*getResources().getDisplayMetrics().density);
        layout.setPadding(pad,pad,pad,pad);
        TextView title=new TextView(this);
        title.setText(name.isEmpty()?"WhatsApp message":"WhatsApp to "+name);
        title.setTextColor(0xff6fe6cc);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);
        prompt=new TextView(this);
        prompt.setGravity(Gravity.CENTER);
        prompt.setTextColor(0xfff1f6f6);
        prompt.setTextSize(18);
        prompt.setPadding(0,pad,0,pad);
        prompt.setText("Dictate your message after the beep. Say “cancel” to stop. Review the draft in WhatsApp before sending.");
        layout.addView(prompt);
        Button cancel=new Button(this);
        cancel.setText("Cancel");
        cancel.setOnClickListener(v -> finish());
        layout.addView(cancel);
        setContentView(layout);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!allowed()) { finish(); return; }
        session=owner.beginDraft(this);
        ui.postDelayed(() -> {
            if (allowed()) Toast.makeText(this,"Dictation expired. No message sent.",Toast.LENGTH_SHORT).show();
            finish();
        },VoiceWindow.WAIT_MS+300);
    }
    void receive(int id,String text) {
        if (session!=id || !allowed()) { finish(); return; }
        owner.endDraft(this);
        if (!text.matches("cancel|cancel message|never mind|stop|कैंसल|रद्द करो|बंद करो|\\[unk\\]") && !text.trim().isEmpty()) {
            if (!PhoneActions.message(this,number,text))
                Toast.makeText(this,"Couldn’t open the WhatsApp draft.",Toast.LENGTH_LONG).show();
        }
        finish();
    }
    @Override protected void onPause() {
        ui.removeCallbacksAndMessages(null);
        if (owner!=null) owner.endDraft(this);
        super.onPause();
        if (!isFinishing()) finish();
    }
}
