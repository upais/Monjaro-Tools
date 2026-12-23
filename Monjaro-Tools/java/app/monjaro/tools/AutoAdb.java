package app.monjaro.tools;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

/** Мост window.Auto: автоактивация и открытие системных экранов для ui.html. */
public final class AutoAdb {
    private final Context context;

    private AutoAdb(Context context) {
        this.context = context;
    }

    /** Вызывается из Main.onCreate (см. build.py) до загрузки страницы. */
    public static void attach(Activity activity, WebView web) {
        Context app = activity.getApplicationContext();
        web.addJavascriptInterface(new AutoAdb(app), "Auto");
        // Восстановить сервис, если приложение принудительно останавливали
        if (enabled(app)) start(app, false);
    }

    static boolean enabled(Context c) {
        return c.getSharedPreferences("auto", Context.MODE_PRIVATE).getBoolean("on", false);
    }

    static boolean start(Context c, boolean boot) {
        try {
            c.startForegroundService(new Intent(c, AutoAdbService.class).putExtra("boot", boot));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @JavascriptInterface
    public boolean isEnabled() {
        return enabled(context);
    }

    /** Возвращает фактическое состояние настройки после переключения. */
    @JavascriptInterface
    public boolean setEnabled(boolean on) {
        save(on);
        if (on) {
            if (!start(context, false)) save(false);
        } else {
            try {
                // Сервис увидит выключенную настройку и остановится сам
                context.startService(new Intent(context, AutoAdbService.class));
            } catch (RuntimeException ignored) {
                // Очередная проверка сервиса тоже прочитает настройку
            }
        }
        return enabled(context);
    }

    /** Открывает системный экран. */
    @JavascriptInterface
    public void open(String screen) {
        Intent intent;
        if ("engineering".equals(screen)) {
            intent = new Intent().setClassName("com.ecarx.engineeringmodel",
                    "com.ecarx.engineeringmodel.EngineeringModelMainActivity");
        } else if ("settings".equals(screen)) {
            intent = new Intent(Settings.ACTION_SETTINGS);
        } else {
            return;
        }
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException ignored) {
            // Сообщение не выводится, но приложение не должно падать
        }
    }

    private void save(boolean on) {
        context.getSharedPreferences("auto", Context.MODE_PRIVATE).edit().putBoolean("on", on).commit();
    }
}
