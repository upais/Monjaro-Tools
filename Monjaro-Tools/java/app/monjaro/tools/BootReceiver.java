package app.monjaro.tools;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Запуск сервиса после загрузки Android и после обновления приложения. */
public final class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null || !AutoAdb.enabled(context)) return;
        AutoAdb.start(context, !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action));
    }
}
