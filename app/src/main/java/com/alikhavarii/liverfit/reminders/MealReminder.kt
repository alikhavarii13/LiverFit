package com.alikhavarii.liverfit.reminders
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.alikhavarii.liverfit.MainActivity
class MealReminderReceiver : BroadcastReceiver() {
 override fun onReceive(context: Context, intent: Intent) {
  val title = intent.getStringExtra("title") ?: "یادآوری LiverFit"
  val body = intent.getStringExtra("body") ?: "زمان ثبت وعده غذایی است."
  val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  manager.createNotificationChannel(NotificationChannel("liverfit_meals", "یادآوری وعده‌ها", NotificationManager.IMPORTANCE_DEFAULT))
  val open = PendingIntent.getActivity(context, 900, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val notification = NotificationCompat.Builder(context, "liverfit_meals").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(body).setAutoCancel(true).setContentIntent(open).build()
  try { NotificationManagerCompat.from(context).notify(intent.getIntExtra("id", 1), notification) } catch (_: SecurityException) { }
 }
}
object MealReminderScheduler {
 fun schedule(context: Context) {
  val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
  val items = listOf(Triple(8, 0, "صبحانه"), Triple(13, 30, "ناهار"), Triple(16, 30, "میان‌وعده"), Triple(20, 0, "شام"))
  items.forEachIndexed { index, item ->
   val intent = Intent(context, MealReminderReceiver::class.java).putExtra("title", "LiverFit · زمان ${item.third}").putExtra("body", "وعده‌ات را طبق برنامه ثبت کن.").putExtra("id", index + 1)
   val pending = PendingIntent.getBroadcast(context, index + 100, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
   val calendar = java.util.Calendar.getInstance().apply {
    set(java.util.Calendar.HOUR_OF_DAY, item.first); set(java.util.Calendar.MINUTE, item.second); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    if (timeInMillis <= System.currentTimeMillis()) add(java.util.Calendar.DAY_OF_YEAR, 1)
   }
   alarm.setRepeating(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, AlarmManager.INTERVAL_DAY, pending)
  }
 }
}
