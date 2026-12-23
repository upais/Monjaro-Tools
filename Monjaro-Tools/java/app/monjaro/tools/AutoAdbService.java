package app.monjaro.tools;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.util.Log;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/** Следит за persist.sys.usb.adb и меняет off на on. */
public final class AutoAdbService extends Service {
    private static final String TAG = "MonjaroAutoAdb";
    private static final String PROP = "persist.sys.usb.adb";
    private static final long BOOT_DELAY_MS = 30000;
    private static final long PERIOD_MS = 60000;
    private static final int NOTE_ID = 1;

    private HandlerThread thread;
    private Handler handler;
    private boolean scheduled;
    private String shown = "";

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!AutoAdb.enabled(AutoAdbService.this)) {
                stopSelf();
                return;
            }
            try {
                if ("off".equals(read())) {
                    exec("/system/bin/setprop", PROP, "on").waitFor();
                    String now = read();
                    Log.i(TAG, "off -> " + now);
                    show("on".equals(now) ? "Автоактивация включена" : "Не удалось записать on");
                } else {
                    show("Автоактивация включена");
                }
            } catch (Exception e) {
                Log.w(TAG, e);
                show("Ошибка проверки ADB");
            }
            handler.postDelayed(this, PERIOD_MS);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("auto", "Автоактивация ADB", NotificationManager.IMPORTANCE_LOW));
        thread = new HandlerThread("auto-adb");
        thread.start();
        handler = new Handler(thread.getLooper());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTE_ID, note("Автоактивация включена"));
        if (!AutoAdb.enabled(this)) {
            handler.removeCallbacksAndMessages(null);
            scheduled = false;
            stopForeground(true);
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        final boolean boot = intent != null && intent.getBooleanExtra("boot", false);
        if (boot || !scheduled) {
            scheduled = true;
            // Перепланирование в рабочем потоке, чтобы не получить две цепочки проверок
            handler.post(new Runnable() {
                @Override
                public void run() {
                    handler.removeCallbacks(tick);
                    handler.postDelayed(tick, boot ? BOOT_DELAY_MS : 0);
                }
            });
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        thread.quitSafely();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private static Process exec(String... cmd) throws Exception {
        return new ProcessBuilder(cmd).redirectErrorStream(true).start();
    }

    private static String read() throws Exception {
        Process p = exec("/system/bin/getprop", PROP);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line = r.readLine();
            p.waitFor();
            return line == null ? "" : line.trim();
        } finally {
            p.destroy();
        }
    }

    private void show(String text) {
        if (text.equals(shown) || !AutoAdb.enabled(this)) return;
        shown = text;
        getSystemService(NotificationManager.class).notify(NOTE_ID, note(text));
    }

    private Notification note(String text) {
        PendingIntent open = PendingIntent.getActivity(this, 0,
                getPackageManager().getLaunchIntentForPackage(getPackageName()), 0);
        return new Notification.Builder(this, "auto")
                .setSmallIcon(getApplicationInfo().icon)
                .setContentTitle("Monjaro Tools")
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .build();
    }
}
