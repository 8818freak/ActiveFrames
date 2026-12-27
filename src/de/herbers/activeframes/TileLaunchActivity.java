package de.herbers.activeframes;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Unsichtbare Start-Activity fuer Kachel-Tipps.
 *  Invisible launch activity for tile taps.
 *
 *  DE: Frueher loeste ein Kachel-Tipp einen BROADCAST an FramesWidget aus, der
 *  dann aus dem Hintergrund startActivity() aufrief ("Broadcast-Trampolin").
 *  Neuere Android-Versionen (spuerbar ab Android 16/17) unterbinden solche
 *  Hintergrund-Activity-Starts (BAL) aus einem Receiver - die Ziel-App ging
 *  nicht mehr auf. Jetzt ist der Kachel-Klick ein PendingIntent.getActivity()
 *  auf DIESE Activity: sie laeuft im Vordergrund (vom Launcher-Tipp gestartet),
 *  darf deshalb die Ziel-App starten, erledigt die Buchfuehrung (Stern weg,
 *  "zuletzt geoeffnet") und beendet sich sofort ohne sichtbares Fenster.
 *
 *  EN: Previously a tile tap sent a BROADCAST to FramesWidget, which then
 *  called startActivity() from the background ("broadcast trampoline"). Newer
 *  Android versions (noticeably 16/17) block such background activity launches
 *  (BAL) from a receiver - the target app no longer opened. Now the tile click
 *  is a PendingIntent.getActivity() targeting THIS activity: it runs in the
 *  foreground (started by the launcher tap), may therefore start the target
 *  app, does the bookkeeping (clear star, "last opened") and finishes at once
 *  without a visible window. */
public class TileLaunchActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent in = getIntent();
        String pkg = in != null ? in.getStringExtra(FramesWidget.EXTRA_PKG) : null;
        if (pkg != null) {
            if (in.getBooleanExtra(FramesWidget.EXTRA_DISMISS, false)) {
                // ✕ im Scroll-Modus (gemeinsame Klick-Vorlage) / ✕ in scroll mode (shared template)
                ImageStore.markDismissed(this, pkg);
            } else {
                ImageStore.clearUnread(this, pkg);
                ImageStore.clearDismissed(this, pkg);
                Settings.setLastOpened(this, pkg);
                try {
                    Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(launch);
                    }
                } catch (Throwable ignored) {}
            }
            FramesWidget.refreshAfterAction(getApplicationContext());
        }
        finish();
        // Kein Ein-/Ausblend-Effekt der unsichtbaren Activity.
        // No enter/exit animation for the invisible activity.
        overridePendingTransition(0, 0);
    }
}
