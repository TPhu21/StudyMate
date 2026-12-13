package com.example.studymate;

import android.app.*;
import android.content.*;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.example.studymate.dao.StudyDao;

public class TaskReminder extends BroadcastReceiver {
  public static void schedule(Context ctx, String[] row) {
    int id = Integer.parseInt(row[0]);
    AlarmManager alarms = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    Intent intent = new Intent(ctx, TaskReminder.class).putExtra("task", id);
    PendingIntent event =
        PendingIntent.getBroadcast(
            ctx, id, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    alarms.cancel(event);
    ((NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(id);
    int lead = Integer.parseInt(row[4]);
    long due = Long.parseLong(row[2]), now = System.currentTimeMillis();
    if (row[3].equals("1") || lead < 0 || due <= now) return;
    alarms.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP, Math.max(now + 1000, due - lead * 60000L), event);
  }

  @Override
  public void onReceive(Context ctx, Intent intent) {
    StudyDao dao = new StudyDao(ctx);
    try {
      if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
        for (String[] r : dao.reminderTasks(System.currentTimeMillis())) schedule(ctx, r);
        return;
      }
      int id = intent.getIntExtra("task", 0);
      String[] r = dao.pendingReminder(id);
      if (r == null) return;
      NotificationManager nm =
          (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
      if (Build.VERSION.SDK_INT >= 26)
        nm.createNotificationChannel(
            new NotificationChannel(
                "tasks", "Hạn việc học", NotificationManager.IMPORTANCE_DEFAULT));
      if (Build.VERSION.SDK_INT >= 33
          && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
              != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
      Intent openDeadline =
          new Intent(ctx, MainActivity.class)
              .putExtra(MainActivity.OPEN_DEADLINE, true)
              .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
      PendingIntent open =
          PendingIntent.getActivity(ctx, id, openDeadline, PendingIntent.FLAG_IMMUTABLE);
      nm.notify(
          id,
          new NotificationCompat.Builder(ctx, "tasks")
              .setSmallIcon(R.drawable.goal)
              .setContentTitle(r[1])
              .setContentText(
                  "Hạn "
                      + android.text.format.DateFormat.format(
                          "HH:mm · dd/MM/yyyy", Long.parseLong(r[2])))
              .setContentIntent(open)
              .setAutoCancel(true)
              .build());
    } finally {
      dao.close();
    }
  }
}
