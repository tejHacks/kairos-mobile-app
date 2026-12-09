package expo.modules.kairosalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** The alarm went off: start ringing, and line up the next one. */
class AlarmReceiver : BroadcastReceiver() {
  override fun onReceive(c: Context, intent: Intent) {
    if (intent.action != AlarmScheduler.ACTION_FIRE) return
    val key = intent.getStringExtra(AlarmScheduler.EXTRA_KEY) ?: return
    if (intent.getBooleanExtra(AlarmScheduler.EXTRA_ONCE, false)) {
      AlarmService.start(
        c,
        key,
        intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Time to pray",
        intent.getStringExtra(AlarmScheduler.EXTRA_BODY) ?: "",
      )
      return
    }
    val spec = AlarmStore.get(c, key) ?: return
    // A minute ahead, so the same alarm can't be picked again.
    AlarmScheduler.schedule(c, spec, spec.nextTrigger(System.currentTimeMillis() + 60_000))
    AlarmService.start(c, key, spec.title, spec.body)
  }
}

/** Alarms are wiped on reboot and when the clock changes; put them back. */
class BootReceiver : BroadcastReceiver() {
  override fun onReceive(c: Context, intent: Intent) {
    AlarmScheduler.rescheduleAll(c)
  }
}
