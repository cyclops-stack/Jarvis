package dev.local.jarvis;

import android.Manifest;
import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.service.voice.VoiceInteractionService;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int BG = 0xff081219, TILE = 0xff10212a,
        TEXT = 0xfff1f6f6, MUTED = 0xffa1b6bd, MINT = 0xff6fe6cc, ON_MINT = 0xff062621;
    private static final int AUDIO = 10, LIGHT = 11, PICK = 12, ROLE = 13;
    static boolean visible;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout page;
    private int tab;
    private Artwork orb;
    private TextView title, caption, toggle, timer;
    private boolean startOnResume;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("options", MODE_PRIVATE); }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private LinearLayout box(boolean horizontal) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        v.setGravity(horizontal ? Gravity.CENTER_VERTICAL : Gravity.CENTER_HORIZONTAL);
        return v;
    }
    private GradientDrawable round(int color,int corner) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(corner));
        return g;
    }
    private TextView label(String s, int size, int color, boolean medium) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif",Typeface.NORMAL));
        v.setIncludeFontPadding(false);
        v.setLineSpacing(dp(2),1);
        return v;
    }
    private void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin = dp(top);
        parent.addView(child,lp);
    }
    private void fill(LinearLayout parent, View child) {
        parent.addView(child,new LinearLayout.LayoutParams(0,-2,1));
    }
    private void press(View view, int color, int corner, View.OnClickListener action) {
        view.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33489789),
                round(color,corner),null));
        view.setOnClickListener(action);
        view.setFocusable(true);
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        tab = state == null ? 0 : state.getInt("tab");
        render();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab",tab);
        super.onSaveInstanceState(state);
    }
    @Override protected void onResume() {
        super.onResume();
        visible = true;
        if (startOnResume) { startOnResume = false; start(); }
        if (tab == 2) render();
        ui.post(tick);
    }
    @Override protected void onPause() {
        visible = false;
        ui.removeCallbacks(tick);
        super.onPause();
    }
    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (tab != 0) switchTo(0);
        else super.onBackPressed();
    }
    private void switchTo(int i) {
        tab = i;
        render();
    }
    private void render() {
        LinearLayout root = box(false);
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(true);
        ScrollView scroller = new ScrollView(this);
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setFillViewport(true);
        root.addView(scroller,new LinearLayout.LayoutParams(-1,0,1));
        page = box(false);
        int margin = Math.max(dp(22), (getResources().getDisplayMetrics().widthPixels-dp(550))/2);
        page.setPadding(margin,dp(21),margin,dp(25));
        scroller.addView(page);
        LinearLayout header = box(true);
        if (tab == 0) {
            ImageView logo = new ImageView(this);
            logo.setImageResource(R.drawable.wave);
            logo.setColorFilter(MINT);
            header.addView(logo,dp(28),dp(28));
        }
        TextView name = label(new String[]{"Jarvis","Commands","Setup"}[tab],25,TEXT,true);
        if (tab == 0) name.setPadding(dp(9),0,0,0);
        fill(header,name);
        TextView badge = label("●  Offline",12,MINT,true);
        badge.setBackground(round(0xff11312f,20));
        badge.setPadding(dp(11),dp(6),dp(11),dp(6));
        header.addView(badge);
        add(page,header,0);
        if (tab == 0) home();
        else if (tab == 1) commands();
        else setup();

        LinearLayout bar = box(true);
        bar.setBackgroundColor(0xff0f1e26);
        String[] tabs = {"Voice", "Commands", "Setup"};
        for (int i = 0; i < tabs.length; i++) {
            int selected = i;
            int color = tab == i ? MINT : MUTED;
            LinearLayout button = box(false);
            button.setPadding(dp(2),dp(11),dp(2),dp(10));
            button.addView(new Artwork(this,i+1,color),dp(23),dp(23));
            TextView text = label(tabs[i],12,color,true);
            text.setGravity(Gravity.CENTER);
            add(button,text,5);
            button.setSelected(tab == i);
            press(button,Color.TRANSPARENT,0,v -> switchTo(selected));
            fill(bar,button);
        }
        add(root,bar,0);
        setContentView(root);
        if (tab==0) update();
    }
    private void home() {
        orb = new Artwork(this, Artwork.ORB,MINT);
        page.addView(orb,new LinearLayout.LayoutParams(-1,dp(197)));
        title = label("",25,TEXT,true);
        caption = label("",15,MUTED,false);
        title.setGravity(Gravity.CENTER);
        caption.setGravity(Gravity.CENTER);
        caption.setMinLines(2);
        add(page,title,0);
        add(page,caption,9);
        toggle = label("",17,ON_MINT,true);
        toggle.setGravity(Gravity.CENTER);
        toggle.setMinHeight(dp(54));
        add(page,toggle,20);
        timer = label("",15,MINT,true);
        timer.setGravity(Gravity.CENTER);
        add(page,timer,12);
        LinearLayout row = box(true);
        fill(row,label("Try saying",18,TEXT,true));
        TextView all = label("All commands  →",14,MINT,true);
        all.setGravity(Gravity.CENTER);
        all.setMinHeight(dp(45));
        press(all,Color.TRANSPARENT,12,v -> switchTo(1));
        row.addView(all);
        add(page,row,15);
        TextView example = label("“Jarvis, what time is it?”",16,TEXT,true);
        example.setPadding(dp(17),dp(16),dp(16),dp(16));
        example.setBackground(round(TILE,16));
        add(page,example,3);
        TextView info = label("“Jarvis, unlock my phone”",16,TEXT,true);
        info.setPadding(dp(17),dp(16),dp(16),dp(16));
        press(info,TILE,16,v -> switchTo(2));
        add(page,info,8);
        note("Android checks your identity to unlock. Tap Setup for hands-free requests.",12);
    }

    private void stop() {
        Listener l = Listener.live;
        if (l != null && l.timerEnd > 0) {
            new AlertDialog.Builder(this).setTitle("Stop listening and cancel the timer?")
                .setNegativeButton("Keep listening",null)
                .setPositiveButton("Stop",(d,w) -> stopService(new Intent(this,Listener.class))).show();
        } else stopService(new Intent(this,Listener.class));
    }
    private void update() {
        Listener l = Listener.live;
        boolean on = l != null;
        boolean ready = on && l.ready;
        String txt = ready ? "Listening for “Jarvis”" : on ? "Getting ready…" : "Ready when you are";
        if (!txt.contentEquals(title.getText())) {
            title.setText(txt);
            toggle.setText(on ? "Stop listening" : "Start listening");
            toggle.setTextColor(on ? MINT : ON_MINT);
            press(toggle,on ? 0xff163934 : MINT,16,v -> { if (Listener.live == null) start(); else stop(); });
        }
        String msg = Listener.status;
        if (msg.isEmpty()) msg = ready ? "Say “Jarvis” and a command together, even with the screen off."
                : on ? "Loading the English speech model on your phone."
                : "While listening, anyone nearby can give commands, even when the screen is locked.";
        if (!msg.contentEquals(caption.getText())) caption.setText(msg);
        orb.level(ready,ready ? l.level() : 0);
        boolean running = on && l.timerEnd > 0;
        timer.setVisibility(running ? View.VISIBLE : View.GONE);
        if (running) {
            long secs = Math.max(0,(l.timerEnd - SystemClock.elapsedRealtime()+999)/1000);
            timer.setText(String.format(Locale.US,"Timer   %02d:%02d:%02d",secs/3600,(secs/60)%60,secs%60));
        }
    }
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (tab==0) update();
            ui.postDelayed(this, tab==0 && Listener.live != null ? 100 : 450);
        }
    };
    private void section(String text) {
        TextView s = label(text,14,MINT,true);
        add(page,s,22);
    }
    private void note(String text, int top) { add(page,label(text,14,MUTED,false),top); }
    private void card(String title, String sub, String action, Runnable onClick) {
        LinearLayout card = box(false);
        card.setPadding(dp(15),dp(15),dp(15),dp(15));
        card.setBackground(round(TILE,15));
        LinearLayout row = box(true);
        fill(row,label(title,16,TEXT,true));
        if (action != null) row.addView(label(action,14,MINT,true));
        add(card,row,0);
        if (sub != null) add(card,label(sub,14,MUTED,false),7);
        if (onClick != null) press(card,TILE,15,v -> onClick.run());
        add(page,card,10);
    }
    private void commands() {
        note("Speak in English. Start each phrase with “Jarvis” and say it in one breath.",15);
        section("While locked");
        card("“Jarvis, flashlight on”","Also try “flashlight off”. Allow camera access in Setup first.",null,null);
        card("“Jarvis, play music”","Pause music · Next track · Previous track\nVolume up · Volume down\nControls a compatible media player.",null,null);
        card("“Jarvis, set a timer for five minutes”","Check timer · Cancel timer\nUse 1–99 seconds or minutes, or 1–24 hours. Stopping Jarvis cancels the timer.",null,null);
        card("“Jarvis, what time is it?”","Battery level · Help · Stop listening",null,null);
        section("Android unlock required");
        card("“Jarvis, unlock my phone”","Android checks your fingerprint, face, PIN or pattern when required.",null,null);
        card("“Jarvis, open camera”","Try Settings, Maps or another installed app by its English name.",null,null);
        card("“Jarvis, call Mom”","Opens the dialer. Add a voice name in Setup.",null,null);
        card("“Jarvis, text Mom saying I’m home”","Opens a draft. Review the number and message, then tap Send.",null,null);
        note("App names and contacts depend on the offline English vocabulary. Restart listening after adding apps or names.",17);
    }
    private boolean granted(String permission) { return checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED; }
    private boolean isAssistant() {
        return VoiceInteractionService.isActiveService(this,new ComponentName(this,Assistant.class));
    }
    private void setup() {
        section("Lock screen");
        boolean selected = isAssistant();
        card("Hands-free requests",selected ? "Jarvis is your default assistant. Say “Jarvis, unlock my phone” to request Android’s unlock screen."
                : "Optional. Choose Jarvis as your default digital assistant to request the unlock screen by voice. Otherwise, tap the notification.",
                selected ? "Manage" : "Set up", this::chooseAssistant);
        note("A voice command can’t replace a secure screen lock. Anyone nearby or a recording can trigger allowed commands.",12);
        section("Voice & flashlight");
        boolean voice = prefs(this).getBoolean("voice",true);
        card("Spoken replies","Uses an installed offline English system voice.",voice ? "On" : "Off", () -> {
            prefs(this).edit().putBoolean("voice",!voice).apply();
            render();
        });
        boolean light = granted(Manifest.permission.CAMERA);
        card("Flashlight", "Android requires camera permission for the light. Jarvis takes no photos. Restart listening after changing access.",
                light ? "Allowed" : "Allow", () -> {
                    if (light) appSettings();
                    else requestPermissions(new String[]{Manifest.permission.CAMERA},LIGHT);
                });
        section("Contact shortcuts");
        card("Add a contact","Choose one phone number, then give it a short voice name like Mom or Alex.","＋",this::pickContact);
        for (String name : new TreeSet<>(Directory.people(this).getAll().keySet())) {
            card(name,Directory.people(this).getString(name,""),"Remove",() -> {
                Directory.people(this).edit().remove(name).apply();
                render();
            });
        }
        if (Listener.live != null) note("Restart listening after adding a name.",10);
        section("Privacy & battery");
        note("The microphone stays active until you stop listening. Audio is processed on this phone and discarded. Listening with the screen off uses extra battery. Android may stop the service to save power.",10);
        card("App permissions","Manage microphone, camera and notification access.","Open",this::appSettings);
        note("Jarvis 1.0   ·   English recognition by Vosk",22);
    }
    private void chooseAssistant() {
        try {
            if (Build.VERSION.SDK_INT >= 29 && !isAssistant()) {
                RoleManager roles = getSystemService(RoleManager.class);
                if (roles.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                    startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT),ROLE);
                    return;
                }
            }
            startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
        } catch (RuntimeException e) { toast("Find Default apps in Android Settings."); }
    }
    private void appSettings() {
        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:"+getPackageName()))); }
        catch (RuntimeException e) { toast("Open Jarvis in Android’s app settings."); }
    }
    private void toast(String msg) { Toast.makeText(this,msg,Toast.LENGTH_LONG).show(); }
    private void start() {
        if (Listener.live != null) return;
        List<String> missing = new ArrayList<>();
        if (!granted(Manifest.permission.RECORD_AUDIO)) missing.add(Manifest.permission.RECORD_AUDIO);
        if (Build.VERSION.SDK_INT >= 33 && !granted(Manifest.permission.POST_NOTIFICATIONS)) missing.add(Manifest.permission.POST_NOTIFICATIONS);
        if (!missing.isEmpty()) {
            requestPermissions(missing.toArray(new String[0]),AUDIO);
            return;
        }
        if (!getSystemService(NotificationManager.class).areNotificationsEnabled()) {
            toast("Allow notifications to see listening and unlock controls.");
            appSettings();
            return;
        }
        try { startForegroundService(new Intent(this,Listener.class)); }
        catch (RuntimeException e) { toast("Couldn’t start the microphone. Check app permissions."); }
    }
    @Override public void onRequestPermissionsResult(int code, String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (code==AUDIO) {
            if (granted(Manifest.permission.RECORD_AUDIO) && (Build.VERSION.SDK_INT<33 || granted(Manifest.permission.POST_NOTIFICATIONS))) {
                if (visible) start(); else startOnResume = true;
            } else toast("Allow microphone and notifications in Setup → App permissions to start.");
        } else if (code==LIGHT) {
            if (!granted(Manifest.permission.CAMERA)) toast("Camera permission is needed for the flashlight only.");
            render();
        }
    }
    private void pickContact() {
        try { startActivityForResult(new Intent(Intent.ACTION_PICK,Phone.CONTENT_URI),PICK); }
        catch (RuntimeException e) { shortcut(""); }
    }
    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if (code != PICK || result != RESULT_OK || data == null || data.getData() == null) return;
        String number = "";
        try (Cursor c = getContentResolver().query(data.getData(),new String[]{Phone.NUMBER},null,null,null)) {
            if (c!=null && c.moveToFirst()) number = c.getString(0);
        } catch (RuntimeException ignored) {}
        shortcut(number);
    }
    private void shortcut(String number) {
        LinearLayout fields = box(false);
        fields.setPadding(dp(22),dp(10),dp(22),0);
        EditText name = new EditText(this);
        name.setHint("Voice name, e.g. Mom");
        name.setSingleLine();
        EditText phone = new EditText(this);
        phone.setInputType(InputType.TYPE_CLASS_PHONE);
        phone.setHint("Phone number");
        phone.setText(number);
        add(fields,name,0);
        add(fields,phone,8);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Contact shortcut").setView(fields)
                .setPositiveButton("Save",null).setNegativeButton("Cancel",null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String alias = Command.normalize(name.getText().toString());
            String num = phone.getText().toString().replaceAll("[ .()–-]","");
            if (!alias.matches("[a-z]{1,16}( [a-z]{1,16})?") || alias.contains("saying")) {
                name.setError("Use one or two English words."); return;
            }
            if (Directory.people(this).contains(alias)) { name.setError("This name is already in use."); return; }
            if (!num.matches("[+]?[0-9]{3,18}")) { phone.setError("Check the phone number."); return; }
            Directory.people(this).edit().putString(alias,num).apply();
            dialog.dismiss();
            render();
            if (Listener.live != null) toast("Restart listening to use the new name.");
        });
    }
}
