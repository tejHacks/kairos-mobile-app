package expo.modules.kairosalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object AlarmScheduler {
  const val ACTION_FIRE = "expo.modules.kairosalarm.FIRE"
  const val EXTRA_KEY = "kairos.alarm.key"
  const val EXTRA_TITLE = "kairos.alarm.title"
  const val EXTRA_BODY = "kairos.alarm.body"
  const val EXTRA_ONCE = "kairos.alarm.once"

  private fun manager(c: Context) = c.getSystemService(AlarmManager::class.java)

  /** Android 12+ asks the user before an app may ring at an exact minute. */
  fun canExact(c: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager(c).canScheduleExactAlarms()

  private fun firePending(c: Context, key: String, title: String? = null, body: String? = null, once: Boolean = false): PendingIntent {
    val intent = Intent(c, AlarmReceiver::class.java)
      .setAction(ACTION_FIRE)
      .putExtra(EXTRA_KEY, key)
      .putExtra(EXTRA_ONCE, once)
    if (title != null) intent.putExtra(EXTRA_TITLE, title)
    if (body != null) intent.putExtra(EXTRA_BODY, body)
    return PendingIntent.getBroadcast(
      c,
      key.hashCode(),
      intent,
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
  }

  private fun setAt(c: Context, at: Long, fire: PendingIntent, requestCode: Int) {
    val am = manager(c)
    if (canExact(c)) {
      // An alarm clock: exact, wakes from Doze, and shows the alarm icon in the status bar.
      val launch = c.packageManager.getLaunchIntentForPackage(c.packageName) ?: Intent()
      val show = PendingIntent.getActivity(c, requestCode, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
      am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), fire)
    } else {
      // Without permission the best Android allows is "about then".
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
    }
  }

  fun schedule(c: Context, spec: AlarmSpec, at: Long = spec.nextTrigger()) {
    setAt(c, at, firePending(c, spec.key), spec.key.hashCode())
  }

  /** A one-off ring (snooze or test) that carries its own text. */
  fun once(c: Context, key: String, title: String, body: String, at: Long) {
    setAt(c, at, firePending(c, key, title, body, once = true), key.hashCode())
  }

  fun cancel(c: Context, key: String) {
    manager(c).cancel(firePending(c, key))
  }

  fun rescheduleAll(c: Context) {
    AlarmStore.all(c).forEach { schedule(c, it) }
  }
}
