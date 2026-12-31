package dev.local.jarvis;

import android.app.admin.*;
import android.content.*;

/** Optional device administrator with only the force-lock policy. */
public final class ScreenLock extends DeviceAdminReceiver {
    static ComponentName component(Context c) { return new ComponentName(c,ScreenLock.class); }
    static boolean enabled(Context c) {
        DevicePolicyManager manager = c.getSystemService(DevicePolicyManager.class);
        return manager != null && manager.isAdminActive(component(c));
    }
    static void lock(Context c) {
        c.getSystemService(DevicePolicyManager.class).lockNow();
    }
}
