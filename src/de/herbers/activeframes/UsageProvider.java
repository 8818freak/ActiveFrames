package de.herbers.activeframes;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Process;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Liefert die zuletzt benutzten Apps in MRU-Reihenfolge (zuletzt geoeffnet
 *  zuerst) ueber den UsageStatsManager - genau die BB-Reihenfolge: oben links
 *  die zuletzt verwendete App, dann die davor, usw. Braucht den einmaligen
 *  Nutzungsdatenzugriff (eigener System-Bildschirm, kein Laufzeit-Dialog). */
final class UsageProvider {

    private UsageProvider() {}

    static boolean hasAccess(Context c) {
        try {
            AppOpsManager ao = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            int mode = ao.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(), c.getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Startbare Pakete, nach letztem In-den-Vordergrund-Zeitpunkt absteigend. */
    static List<String> recentPackages(Context c, int limit) {
        List<String> out = new ArrayList<>();
        try {
            UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
            long end = System.currentTimeMillis();
            long begin = end - 7L * 24 * 60 * 60 * 1000;
            UsageEvents events = usm.queryEvents(begin, end);
            // Letzten Vordergrund-Zeitpunkt je Paket sammeln.
            // DE: Nur ECHTE Nutzung zaehlt. Manche Apps blitzen ohne Zutun kurz im
            // Vordergrund auf (z.B. die Clicks-Tastatur-Begleit-App bei jedem
            // USB-Neuverbinden der Huelle: Activity < 1 s sichtbar). Solche
            // Aufblitzer sprangen sonst alle paar Minuten nach vorne und schoben
            // die Kacheln hin und her. Ein Vordergrund-Ereignis gilt daher erst,
            // wenn die Activity mindestens MIN_VISIBLE_MS sichtbar war (oder noch ist).
            // EN: Only REAL use counts. Some apps flash briefly into the foreground
            // on their own (e.g. the Clicks keyboard companion app on every USB
            // reconnect of the case: activity visible < 1 s). Such flashes jumped
            // to the front every few minutes and shuffled the tiles. A foreground
            // event therefore only counts once the activity was visible for at
            // least MIN_VISIBLE_MS (or still is).
            Map<String, Long> lastFg = new LinkedHashMap<>();
            Map<String, Long> resumedAt = new LinkedHashMap<>(); // vorlaeufig / tentative
            UsageEvents.Event e = new UsageEvents.Event();
            while (events.hasNextEvent()) {
                events.getNextEvent(e);
                int t = e.getEventType();
                String pkg = e.getPackageName();
                if (t == UsageEvents.Event.ACTIVITY_RESUMED || t == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    if (!resumedAt.containsKey(pkg)) resumedAt.put(pkg, e.getTimeStamp());
                } else if (t == UsageEvents.Event.ACTIVITY_PAUSED || t == UsageEvents.Event.MOVE_TO_BACKGROUND) {
                    Long r = resumedAt.remove(pkg);
                    if (r != null && e.getTimeStamp() - r >= MIN_VISIBLE_MS) confirm(lastFg, pkg, r);
                }
            }
            // Noch sichtbare Apps zaehlen ebenfalls / still-visible apps count too
            for (Map.Entry<String, Long> r : resumedAt.entrySet()) confirm(lastFg, r.getKey(), r.getValue());
            // Nach Zeit absteigend sortieren.
            List<Map.Entry<String, Long>> entries = new ArrayList<>(lastFg.entrySet());
            entries.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));

            PackageManager pm = c.getPackageManager();
            String self = c.getPackageName();
            String launcher = defaultLauncher(c); // Startbildschirm selbst nicht als "App" zeigen
            for (Map.Entry<String, Long> entry : entries) {
                String pkg = entry.getKey();
                if (pkg.equals(self)) continue;                     // uns selbst nicht zeigen
                if (pkg.equals(launcher)) continue;                 // Launcher/Home nicht zeigen
                if (pm.getLaunchIntentForPackage(pkg) == null) continue; // nur startbare Apps
                out.add(pkg);
                if (out.size() >= limit) break;
            }
        } catch (Throwable ignored) {}
        return out;
    }

    /** Mindest-Sichtdauer, ab der ein Vordergrund-Ereignis als Nutzung zaehlt.
     *  Minimum visible time for a foreground event to count as use. */
    static final long MIN_VISIBLE_MS = 1500L;

    private static void confirm(Map<String, Long> lastFg, String pkg, long ts) {
        Long prev = lastFg.get(pkg);
        if (prev == null || ts > prev) lastFg.put(pkg, ts);
    }

    private static String defaultLauncher(Context c) {
        try {
            android.content.Intent home = new android.content.Intent(android.content.Intent.ACTION_MAIN)
                    .addCategory(android.content.Intent.CATEGORY_HOME);
            android.content.pm.ResolveInfo ri = c.getPackageManager()
                    .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null) return ri.activityInfo.packageName;
        } catch (Throwable ignored) {}
        return null;
    }
}
