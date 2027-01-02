package dev.local.jarvis;

import android.app.*;
import android.bluetooth.BluetoothAdapter;
import android.content.*;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.provider.*;
import android.widget.Toast;

/** Invoked only after Android reports that both the device and keyguard are unlocked. */
final class PhoneActions {
    static boolean launch(Activity activity,Intent... intents) {
        for (Intent i : intents) {
            if (i == null) continue;
            try {
                activity.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return true;
            } catch (ActivityNotFoundException | SecurityException ignored) {}
        }
        return false;
    }

    private static Intent view(String url) { return new Intent(Intent.ACTION_VIEW,Uri.parse(url)); }
    private static Intent app(String category) { return Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,category); }

    static String whatsApp(Context context) {
        for (String pkg : new String[]{"com.whatsapp","com.whatsapp.w4b"}) {
            if (context.getPackageManager().getLaunchIntentForPackage(pkg)!=null) return pkg;
        }
        return null;
    }

    static boolean message(Activity a,String number,String body) {
        String pkg=whatsApp(a);
        if (pkg == null) return false;
        if (number.isEmpty()) {
            if (body.isEmpty()) return launch(a,a.getPackageManager().getLaunchIntentForPackage(pkg));
            return launch(a,new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT,body).setPackage(pkg));
        }
        if (!number.matches("[+][1-9][0-9]{6,14}")) return false;
        Uri.Builder uri = new Uri.Builder().scheme("whatsapp").authority("send")
            .appendQueryParameter("phone",number.substring(1));
        if (!body.isEmpty()) uri.appendQueryParameter("text",body);
        // Never send a contact or draft to a browser or an unrelated app.
        return launch(a,new Intent(Intent.ACTION_VIEW,uri.build()).setPackage(pkg));
    }

    @SuppressWarnings("deprecation")
    private static boolean radio(Activity a,String key,boolean wifi) {
        boolean on=key.endsWith(" on"), off=key.endsWith(" off");
        try {
            if (wifi && Build.VERSION.SDK_INT < 29 && (on || off)) {
                WifiManager manager=a.getApplicationContext().getSystemService(WifiManager.class);
                if (manager!=null && manager.setWifiEnabled(on)) return true;
            }
            if (!wifi && Build.VERSION.SDK_INT < 31 && (on || off)) {
                BluetoothAdapter adapter=BluetoothAdapter.getDefaultAdapter();
                if (adapter!=null && (on ? adapter.enable() : adapter.disable())) return true;
            }
        } catch (RuntimeException ignored) { /* Continue with system controls. */ }
        if (on || off) Toast.makeText(a,"Use the "+(wifi?"Wi-Fi":"Bluetooth")+" switch to turn it "+(on?"on.":"off."),Toast.LENGTH_LONG).show();
        if (wifi) return launch(a,Build.VERSION.SDK_INT>=29?new Intent(Settings.Panel.ACTION_WIFI):null,
            new Intent(Settings.ACTION_WIFI_SETTINGS),new Intent(Settings.ACTION_WIRELESS_SETTINGS));
        return launch(a,new Intent(Settings.ACTION_BLUETOOTH_SETTINGS),new Intent(Settings.ACTION_WIRELESS_SETTINGS));
    }

    static boolean run(Activity a,Command c) {
        if (c.kind == Command.Kind.ALARM) {
            return launch(a,new Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR,c.seconds/60)
                .putExtra(AlarmClock.EXTRA_MINUTES,c.seconds%60)
                .putExtra(AlarmClock.EXTRA_SKIP_UI,false));
        }
        if (c.kind == Command.Kind.SEARCH) {
            String query=Uri.encode(c.body);
            if (query.isEmpty()) return false;
            if (c.target.equals("maps")) return launch(a,view("geo:0,0?q="+query),
                view("https://www.google.com/maps/search/?api=1&query="+query));
            if (c.target.equals("youtube")) return launch(a,view("https://www.youtube.com/results?search_query="+query));
            return launch(a,new Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY,c.body),
                view("https://www.google.com/search?q="+query));
        }
        String key=c.target;
        if (key.startsWith("wifi")) return radio(a,key,true);
        if (key.startsWith("bluetooth")) return radio(a,key,false);
        String action;
        switch (key.replaceFirst(" (on|off)$","")) {
            case "mobile data":
                if (Build.VERSION.SDK_INT>=29 && launch(a,new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))) return true;
                action=Settings.ACTION_DATA_ROAMING_SETTINGS; break;
            case "hotspot": return launch(a,new Intent("android.settings.TETHER_SETTINGS"),new Intent(Settings.ACTION_WIRELESS_SETTINGS));
            case "airplane mode": action=Settings.ACTION_AIRPLANE_MODE_SETTINGS; break;
            case "location": action=Settings.ACTION_LOCATION_SOURCE_SETTINGS; break;
            case "nfc": action=Settings.ACTION_NFC_SETTINGS; break;
            case "battery saver": action=Settings.ACTION_BATTERY_SAVER_SETTINGS; break;
            case "do not disturb": action="android.settings.ZEN_MODE_SETTINGS"; break;
            case "display settings": action=Settings.ACTION_DISPLAY_SETTINGS; break;
            case "sound settings": action=Settings.ACTION_SOUND_SETTINGS; break;
            case "storage settings": action=Settings.ACTION_INTERNAL_STORAGE_SETTINGS; break;
            case "battery settings": action="android.intent.action.POWER_USAGE_SUMMARY"; break;
            case "app settings": action=Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS; break;
            case "notifications": action="android.settings.ALL_APPS_NOTIFICATION_SETTINGS"; break;
            case "privacy settings": action=Settings.ACTION_PRIVACY_SETTINGS; break;
            case "security settings": action=Settings.ACTION_SECURITY_SETTINGS; break;
            case "date settings": action=Settings.ACTION_DATE_SETTINGS; break;
            case "network settings": action=Settings.ACTION_WIRELESS_SETTINGS; break;
            case "alarms": return launch(a,new Intent(AlarmClock.ACTION_SHOW_ALARMS));
            case "calendar": return launch(a,app(Intent.CATEGORY_APP_CALENDAR),view("content://com.android.calendar/time/"+System.currentTimeMillis()));
            case "new event": return launch(a,new Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI));
            case "dial pad": return launch(a,new Intent(Intent.ACTION_DIAL));
            case "contacts": return launch(a,new Intent(Intent.ACTION_VIEW,ContactsContract.Contacts.CONTENT_URI));
            case "photos": return launch(a,app(Intent.CATEGORY_APP_GALLERY),new Intent(Intent.ACTION_VIEW,MediaStore.Images.Media.EXTERNAL_CONTENT_URI));
            case "video camera": return launch(a,new Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA));
            case "camera": return launch(a,new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
            case "calculator": return launch(a,app(Intent.CATEGORY_APP_CALCULATOR));
            case "maps": return launch(a,app(Intent.CATEGORY_APP_MAPS),view("geo:0,0"));
            case "browser": return launch(a,app(Intent.CATEGORY_APP_BROWSER));
            case "email": return launch(a,app(Intent.CATEGORY_APP_EMAIL));
            case "new email": return launch(a,new Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:")));
            case "files": return launch(a,a.getPackageManager().getLaunchIntentForPackage("com.google.android.apps.nbu.files"),a.getPackageManager().getLaunchIntentForPackage("com.android.fileexplorer"),a.getPackageManager().getLaunchIntentForPackage("com.google.android.documentsui"),new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
            default: return false;
        }
        return launch(a,new Intent(action),new Intent(Settings.ACTION_SETTINGS));
    }
}
