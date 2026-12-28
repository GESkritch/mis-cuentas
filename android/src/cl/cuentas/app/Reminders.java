package cl.cuentas.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Calendar;
import org.json.JSONArray;
import org.json.JSONObject;

/* Cada día a las 9 muestra lo que está por vencer o vencido, con la app cerrada. */
public class Reminders extends BroadcastReceiver {
    private static final String DAILY = "cl.cuentas.app.AVISAR";

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("avisos", Context.MODE_PRIVATE); }

    static void schedule(Context c) {
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, 9);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) next.add(Calendar.DAY_OF_MONTH, 1);
        PendingIntent alarm = PendingIntent.getBroadcast(c, 1, new Intent(c, Reminders.class).setAction(DAILY),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        c.getSystemService(AlarmManager.class).setInexactRepeating(AlarmManager.RTC_WAKEUP,
                next.getTimeInMillis(), AlarmManager.INTERVAL_DAY, alarm);
    }

    static void show(Context c, boolean test) {
        Notification.InboxStyle lines = new Notification.InboxStyle();
        String first = null;
        int count = 0;
        try {
            JSONArray list = new JSONArray(prefs(c).getString("avisos", "[]"));
            LocalDate today = LocalDate.now();
            for (int i = 0; i < list.length(); i++) {
                JSONObject item = list.getJSONObject(i);
                LocalDate due = LocalDate.parse(item.getString("due"));
                long days = ChronoUnit.DAYS.between(today, due);
                if (today.isBefore(LocalDate.parse(item.getString("from"))) || days < -30) continue;
                String when = days < 0 ? "vencida hace " + -days + " días" : days == 0 ? "vence hoy" : "faltan " + days + " días";
                String text = item.getString("t") + ": " + when;
                if (first == null) first = text;
                lines.addLine(text);
                count++;
            }
        } catch (Exception e) {
            return;
        }
        if (count == 0) {
            if (!test) return;
            first = "No hay cuentas por vencer.";
        }
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel("vencimientos", "Vencimientos", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        manager.notify(1, new Notification.Builder(c, "vencimientos")
                .setSmallIcon(R.drawable.icon)
                .setContentTitle(count > 1 ? count + " cuentas por pagar" : "Mis Cuentas")
                .setContentText(first)
                .setStyle(lines)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        if (DAILY.equals(intent.getAction())) show(c, false);
        else schedule(c);
    }
}
