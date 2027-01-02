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
    private static final int AUDIO = 10, LIGHT = 11, PICK = 12;
    static boolean visible;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout page;
    private int tab;
    private Artwork orb;
    private TextView title, caption, toggle, timer, badge, inputInfo, replyTest, voiceInfo;
    private TextView setupState, setupToggle, chatButton;
    private String badgeValue = "";
    private String setupMessage = "";
    private long nextVoiceCheck;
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
        if (Listener.live != null && Listener.live.chat != null && caption != null) caption.setText("");
        visible = false;
        if (Listener.live != null) Listener.live.leaveScreen();
        ui.removeCallbacks(tick);
        super.onPause();
    }
    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (tab != 0) switchTo(0);
        else super.onBackPressed();
    }
    private void switchTo(int i) {
        if (i != 0 && Listener.live != null) Listener.live.endChat();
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
        badge = label("",12,MINT,true);
        badgeValue = "";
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
        update();
    }
    private void home() {
        orb = new Artwork(this, Artwork.ORB,MINT);
        page.addView(orb,new LinearLayout.LayoutParams(-1,dp(180)));
        orb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        orb.setContentDescription("Speak a command");
        orb.setOnClickListener(v -> {
            Listener l = Listener.live;
            if (l == null) start();
            else if (l.ready) { l.tapToSpeak(); update(); }
            else toast("Wait for the microphone to start.");
        });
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
        inputInfo = label("",14,MINT,false);
        inputInfo.setGravity(Gravity.CENTER);
        add(page,inputInfo,10);
        add(page,toggle,16);
        replyTest = label("Test reply",15,MINT,true);
        replyTest.setMinHeight(dp(46));
        replyTest.setGravity(Gravity.CENTER);
        press(replyTest,TILE,14,v -> {
            Listener l = Listener.live;
            if (l != null && l.ready) {
                l.timeTest();
                update();
            }
        });
        add(page,replyTest,8);
        chatButton = label("",15,MINT,true);
        chatButton.setGravity(Gravity.CENTER);
        chatButton.setMinHeight(dp(48));
        press(chatButton,TILE,14,v -> chat());
        add(page,chatButton,8);
        voiceInfo = label("",13,MUTED,false);
        voiceInfo.setGravity(Gravity.CENTER);
        add(page,voiceInfo,8);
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
        press(example,TILE,16,v -> {
            if (Listener.live == null) start();
            else if (Listener.live.ready) { Listener.live.tapToSpeak(); update(); }
        });
        add(page,example,3);
        TextView info = label("“Jarvis, unlock my phone”",16,TEXT,true);
        info.setPadding(dp(17),dp(16),dp(16),dp(16));
        press(info,TILE,16,v -> switchTo(2));
        add(page,info,8);
        note("Android checks your identity to unlock. Tap Setup for hands-free requests.",12);
    }

    private void chat() {
        Listener l = Listener.live;
        if (l == null || !l.ready) return;
        if (l.chat != null) { l.endChat(); update(); return; }
        new AlertDialog.Builder(this).setTitle("Choose a chat provider")
            .setItems(new String[]{"Groq · Free plan available", "OpenAI · Separate API billing"},
                (d,i) -> enterKey(l,i==0?Chat.Provider.GROQ:Chat.Provider.OPENAI))
            .setNegativeButton("Cancel",null).show();
    }

    private void enterKey(Listener l,Chat.Provider provider) {
        EditText field = new EditText(this);
        field.setHint(provider.label+" API key ("+provider.prefix+"…)");
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setSaveEnabled(false);
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        String cost=provider==Chat.Provider.GROQ
                ? "Use a Groq Free account to avoid charges. Usage limits apply. Jarvis never switches to a paid provider."
                : "OpenAI API usage costs extra, even with a ChatGPT subscription.";
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(provider.label+" chat")
            .setMessage(cost+"\n\nQuestions and recent text go to "+provider.label+". Audio stays on this phone. Anyone nearby may ask a question, including during 15-second follow-ups. Leaving Voice ends chat and clears the session key.")
            .setView(field).setNegativeButton("Cancel",null)
            .setNeutralButton("Get API key",(d,w) -> {
                field.setText("");
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(provider.keyPage))); }
                catch (RuntimeException e) { toast("Open "+provider.keyPage+" in a browser."); }
            })
            .setPositiveButton("Start chat",(d,w) -> {
                String key = field.getText().toString().trim();
                field.setText("");
                if (!provider.accepts(key)) { toast("Use a "+provider.label+" key starting with "+provider.prefix); return; }
                if (Listener.live == l && visible) {
                    l.chat = new Chat(provider,key);
                    l.tapToSpeak();
                    update();
                }
            }).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.show();
    }
    private void lockSetup() {
        android.app.admin.DevicePolicyManager manager = getSystemService(android.app.admin.DevicePolicyManager.class);
        if (manager == null) { toast("Device administration unavailable."); return; }
        if (ScreenLock.enabled(this)) {
            manager.removeActiveAdmin(ScreenLock.component(this));
            toast("Turning off voice lock.");
            ui.postDelayed(this::render,800);
            return;
        }
        try {
            startActivity(new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN,ScreenLock.component(this))
                .putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,"Allows Jarvis to lock the screen when asked. Anyone nearby can trigger it. Disable this before uninstalling."));
        } catch (RuntimeException e) { toast("Screen lock control unavailable on this phone."); }
    }

    private void stop() {
        Listener l = Listener.live;
        if (l != null && l.timerEnd > 0) {
            new AlertDialog.Builder(this).setTitle("Stop listening and cancel the timer?")
                .setNegativeButton("Keep listening",null)
                .setPositiveButton("Stop",(d,w) -> stopService(new Intent(this,Listener.class))).show();
        } else stopService(new Intent(this,Listener.class));
    }
    private static void change(TextView view, String text) {
        if (!text.contentEquals(view.getText())) view.setText(text);
    }
    private void update() {
        Listener l = Listener.live;
        boolean on = l != null;
        boolean ready = on && l.ready;
        boolean issue = ready && l.inputIssue() != null;
        boolean armed = ready && l.feedback() == VoiceWindow.Feedback.AWAKE;
        String state = issue ? "Mic issue" : armed ? "Speak now" : ready ? "Listening" : on ? "Starting" : "Mic off";
        if (!badgeValue.equals(state)) {
            badgeValue = state;
            badge.setText("●  " + state);
            badge.setTextColor(issue ? 0xffffc688 : ready ? MINT : MUTED);
            badge.setBackground(round(issue ? 0xff392a23 : ready ? 0xff11312f : TILE,20));
            badge.setPadding(dp(11),dp(6),dp(11),dp(6));
        }
        if (tab == 2) {
            change(setupState, ready ? (issue ? l.inputIssue() : "Listening on this phone. Try “Jarvis, what time is it?”")
                    : on ? "Preparing microphone…" : "Start listening first. You don’t need to change your default assistant for voice commands.");
            change(setupToggle, on ? "Go to Voice" : "Start listening");
            return;
        }
        if (tab != 0) return;
        String txt = issue ? "Check microphone" : armed ? "Go ahead…" : ready ? "Listening for “Jarvis”" : on ? "Getting ready…" : "Ready when you are";
        if (!txt.contentEquals(title.getText())) {
            title.setText(txt);
            toggle.setText(on ? "Stop listening" : "Start listening");
            toggle.setTextColor(on ? MINT : ON_MINT);
            press(toggle,on ? 0xff163934 : MINT,16,v -> { if (Listener.live == null) start(); else stop(); });
        }
        String msg = armed ? "Speak English or Hinglish. Try “what time is it?” or “time batao”." : Listener.status;
        if (armed && l.chat != null && !Listener.status.isEmpty()) msg = Listener.status;
        if (msg.isEmpty()) msg = ready ? "Say “Jarvis, wake up”, wait for the beep, then speak. English and Hinglish are both on."
                : on ? "Loading both offline speech models. This may take a moment."
                : "While listening, anyone nearby can give commands, even when the screen is locked.";
        change(caption,msg);
        inputInfo.setVisibility((ready && !armed) || issue ? View.VISIBLE : View.GONE);
        chatButton.setVisibility(ready ? View.VISIBLE : View.GONE);
        if (ready) change(chatButton,l.chat == null ? "Online chat  ·  Optional" : "End "+l.chat.provider.label+" chat");
        replyTest.setVisibility(ready ? View.VISIBLE : View.GONE);
        voiceInfo.setVisibility(ready ? View.VISIBLE : View.GONE);
        if (ready) {
            change(inputInfo,l.inputState());
            inputInfo.setTextColor(issue ? 0xffffc688 : MINT);
            if (SystemClock.elapsedRealtime() >= nextVoiceCheck || voiceInfo.length() == 0) {
                change(voiceInfo,l.voiceState());
                nextVoiceCheck = SystemClock.elapsedRealtime() + 1000;
            }
        }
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
            update();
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
        note("Say “Jarvis”, wait for the beep and speak English or Hinglish within 15 seconds. You can also say short English commands in one phrase.",15);
        card("“Jarvis, wake up”","Wait for the beep. Try “how are you?”, “time batao” or “camera kholo”. For open questions, start Online chat and wait for Speak now. Say Jarvis again after a pause.",null,null);
        card("“Jarvis, lock my phone”","Requires optional Screen lock permission in Setup.",null,null);
        section("While locked");
        card("“Jarvis, flashlight on”","Also try “flashlight off”. Allow camera access in Setup first.",null,null);
        card("“Jarvis, play music”","Pause music · Next track · Previous track\nVolume up · Volume down\nControls a compatible media player.",null,null);
        card("“Jarvis, set a timer for five minutes”","Check timer · Cancel timer\nUse 1–99 seconds or minutes, or 1–24 hours. Stopping Jarvis cancels the timer.",null,null);
        card("“Jarvis, what time is it?”","Battery level · Help · Stop listening",null,null);
        card("“Mute media” or “unmute media”","Try “set volume to fifty percent”, “volume kam karo” or “charging status”.",null,null);
        section("Connections & settings");
        card("“Turn on Wi-Fi” · “Bluetooth off”","Also try “Wi-Fi band karo” or “Bluetooth on karo”. Use the switch in Android’s controls when prompted.",null,null);
        card("“Open hotspot settings”","Try mobile data, airplane mode, NFC, location, battery saver or do not disturb. Android controls each switch.",null,null);
        card("“Display settings”","Sound, privacy, storage, notifications, security, date, network and app settings are supported too.",null,null);
        section("After Android authentication");
        card("“Jarvis, unlock my phone”","Android checks your fingerprint, face, PIN or pattern when required.",null,null);
        card("“Jarvis, open camera”","Try Settings, Maps or another installed app by its English name.",null,null);
        card("“Jarvis, call Mom”","Opens the dialer. Add a voice name in Setup.",null,null);
        card("“Jarvis, text Mom saying I’m home”","Opens a draft. Review the number and message, then tap Send.",null,null);
        card("“WhatsApp Mom”","Add Mom with a +country code in Setup. Dictate after the second beep. Check the draft in WhatsApp and tap Send. Say “open WhatsApp chat with Mom” to skip dictation.",null,null);
        card("“Type a WhatsApp message”","Dictate a message and pick the recipient in WhatsApp. Say “cancel” to stop dictating.",null,null);
        card("“Set an alarm for seven A M”","Opens Clock. Try “show alarms”, “new calendar event” or “show calendar”.",null,null);
        card("“Search for coffee shops”","After the beep, try “search YouTube for jazz” or “directions to Delhi”. A search opens in the appropriate app.",null,null);
        card("“Open calculator”","Try dial pad, contacts, photos, video camera, maps, files, browser or email.",null,null);
        note("App names and contacts depend on the offline English vocabulary. Restart listening after installing new apps.",17);
    }
    private boolean granted(String permission) { return checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED; }
    private boolean isAssistant() {
        try {
            if (VoiceInteractionService.isActiveService(this,new ComponentName(this,Assistant.class))) return true;
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager roles = getSystemService(RoleManager.class);
                if (roles != null && roles.isRoleHeld(RoleManager.ROLE_ASSISTANT)) return true;
            }
        } catch (RuntimeException ignored) {}
        return false;
    }
    private void setup() {
        setupState = label("",15,MUTED,false);
        add(page,setupState,15);
        setupToggle = label("",16,ON_MINT,true);
        setupToggle.setGravity(Gravity.CENTER);
        setupToggle.setMinHeight(dp(48));
        press(setupToggle,MINT,14,v -> {
            switchTo(0);
            if (Listener.live == null) start();
        });
        add(page,setupToggle,12);
        section("Lock screen");
        boolean selected = isAssistant();
        card("Hands-free requests",selected ? "Jarvis is your default assistant. Say “Jarvis, unlock my phone” to request Android’s unlock screen."
                : "Optional. Choose Jarvis as your default digital assistant to request the unlock screen by voice. Otherwise, tap the notification.",
                selected ? "Manage" : "Set up", this::chooseAssistant);
        if (!setupMessage.isEmpty() && !selected) note(setupMessage,10);
        note("Android handles authentication. Anyone nearby can trigger voice commands. If the prompt does not appear, tap Continue with Jarvis in notifications.",12);
        card("Screen lock","Optional device administrator permission for “lock my phone”. Anyone nearby can lock it. Turn off here before uninstalling.",
            ScreenLock.enabled(this) ? "Disable" : "Enable",this::lockSetup);
        section("Voice & flashlight");
        card("English + Hinglish","Both languages are active. Say Jarvis, wait for the beep and try “light on karo” or “what time is it?”.","Auto",null);
        boolean alt = prefs(this).getBoolean("alternate",false);
        card("Microphone input", alt ? "Voice recognition input. Tap to switch back to the standard microphone."
                : "Standard microphone. If Jarvis hears nothing, tap to try the voice recognition input.",
                alt ? "Alternate" : "Standard", () -> {
                    prefs(this).edit().putBoolean("alternate",!alt).apply();
                    if (Listener.live != null) Listener.live.restartAudio();
                    render();
                    toast("Microphone input changed.");
                });
        boolean voice = prefs(this).getBoolean("voice",true);
        card("Spoken replies","Prefers an offline British English voice. Install a Hindi voice for Hinglish replies.",voice ? "On" : "Off", () -> {
            prefs(this).edit().putBoolean("voice",!voice).apply();
            render();
        });
        card("System voice","Install offline English and Hindi voices. Check media volume if replies are silent.","Open",
                () -> trySettings("com.android.settings.TTS_SETTINGS", Settings.ACTION_ACCESSIBILITY_SETTINGS, Settings.ACTION_SETTINGS));
        boolean light = granted(Manifest.permission.CAMERA);
        card("Flashlight", "Android requires camera permission for the light. Jarvis takes no photos. Restart listening after changing access.",
                light ? "Allowed" : "Allow", () -> {
                    if (light) appSettings();
                    else requestPermissions(new String[]{Manifest.permission.CAMERA},LIGHT);
                });
        section("Contact shortcuts");
        card("Add a contact","Use a short voice name like Mom or Alex. For WhatsApp, save the full number with + and country code.","＋",this::pickContact);
        for (String name : new TreeSet<>(Directory.people(this).getAll().keySet())) {
            card(name,Directory.people(this).getString(name,""),"Remove",() -> {
                Directory.people(this).edit().remove(name).apply();
                if (Listener.live != null) Listener.live.restartAudio();
                render();
            });
        }
        if (Listener.live != null) note("Adding a name refreshes the microphone automatically.",10);
        section("Privacy & battery");
        note("The microphone stays active until you stop listening. Audio stays on this phone. Optional online chat sends questions and recent conversation text to your selected provider. Listening with the screen off uses extra battery. Android may stop the service to save power.",10);
        card("App permissions","Manage microphone, camera and notification access.","Open",this::appSettings);
        note("On HyperOS, if the mic stops after locking, check Jarvis → Battery saver in App info. Allow background use if you want to keep listening.",12);
        note("Jarvis 1.1.1   ·   Build 5   ·   English + Hinglish",22);
    }
    private void trySettings(String... actions) {
        for (String action : actions) {
            try { startActivity(new Intent(action)); return; }
            catch (RuntimeException ignored) {}
        }
        toast("Open your phone’s Settings app manually.");
    }
    private void chooseAssistant() {
        boolean selected = isAssistant();
        String guide = "In Settings, choose Default apps → Digital assistant app → Jarvis. Some phones call it Assist & voice input."
                + "\n\nOn HyperOS, search Settings for “Default apps” or open Apps → Manage apps → ⋮ → Other settings → Default apps."
                + "\n\nIf Jarvis isn’t listed, keep your current assistant and use the Jarvis notification. Start listening still works.";
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(selected ? "Manage default assistant" : "Choose Jarvis as assistant")
                .setMessage(guide)
                .setPositiveButton("Default apps",(d,w) -> openDefaults())
                .setNegativeButton("Close",null)
                .setNeutralButton("Voice input",(d,w) -> trySettings(Settings.ACTION_VOICE_INPUT_SETTINGS,
                        Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,Settings.ACTION_SETTINGS));
        dialog.show();
    }
    private void openDefaults() {
        setupMessage = "If the picker closes, open Settings and search for “Default apps”. Choose Digital assistant app, then Jarvis.";
        // The assistant role request may silently finish on OEM builds. Always offer Settings directly.
        trySettings(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,Settings.ACTION_VOICE_INPUT_SETTINGS,Settings.ACTION_SETTINGS);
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
            } else {
                Listener.status = "Allow microphone and notification access to start listening.";
                new AlertDialog.Builder(this).setTitle("Permission needed")
                    .setMessage("Jarvis uses the microphone for commands and notifications for listening controls. Enable both in App permissions.")
                    .setPositiveButton("App permissions",(d,w) -> appSettings()).setNegativeButton("Close",null).show();
            }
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
        phone.setHint("WhatsApp needs + and country code");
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
            if (Listener.live != null) Listener.live.restartAudio();
        });
    }
}
