package dev.local.jarvis;

import android.content.*;
import android.content.pm.*;
import android.provider.Settings;
import android.net.Uri;
import java.util.*;

/** Match only exact launcher labels and explicitly enrolled contact aliases. */
final class Directory {
    final Map<String,Intent> apps = new TreeMap<>();
    private final Set<String> ambiguous = new HashSet<>();

    static SharedPreferences people(Context context) {
        return context.getSharedPreferences("people", Context.MODE_PRIVATE);
    }

    Directory(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo info : pm.queryIntentActivities(launcher, 0)) {
            ActivityInfo a = info.activityInfo;
            if (!a.exported || context.getPackageName().equals(a.packageName)) continue;
            Intent launch = Intent.makeMainActivity(new ComponentName(a.packageName, a.name));
            String name = Command.normalize(info.loadLabel(pm).toString());
            register(name, launch);
            if (name.equals("whatsapp")) {
                register("whats app", launch);
                register("what's app", launch);
            }
            if (name.equals("youtube")) register("you tube", launch);
            if (name.equals("gmail")) register("g mail", launch);
            if (name.startsWith("google ")) register(name.substring(7), launch);
        }
        String whatsapp=PhoneActions.whatsApp(context);
        if (whatsapp!=null) {
            Intent launch=pm.getLaunchIntentForPackage(whatsapp);
            if (launch!=null) apps.put("whatsapp",launch);
        } else apps.remove("whatsapp");
        apps.put("settings", new Intent(Settings.ACTION_SETTINGS));
    }

    private void register(String key, Intent intent) {
        if (key.isEmpty() || key.length() > 55 || ambiguous.contains(key)) return;
        if (apps.containsKey(key) && !apps.get(key).filterEquals(intent)) {
            ambiguous.add(key);
            apps.remove(key);
        } else apps.put(key, intent);
    }

    Intent lookup(Context context, Command c) {
        if (c.kind == Command.Kind.OPEN) return apps.get(c.target);
        String number = people(context).getString(c.target, null);
        if (number == null) return null;
        if (c.kind == Command.Kind.CALL)
            return new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null));
        if (c.kind == Command.Kind.TEXT)
            return new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)).putExtra("sms_body", c.body);
        return null;
    }
}
