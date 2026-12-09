package expo.modules.kairosalarm

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import expo.modules.kotlin.records.Field
import expo.modules.kotlin.records.Record

class AlarmInput : Record {
  @Field val id: String = ""
  @Field val hour: Int = 0
  @Field val minute: Int = 0
  @Field val weekdays: List<Int> = emptyList()
  @Field val title: String = ""
  @Field val body: String = ""
}

class KairosAlarmModule : Module() {
  private val context: Context
    get() = appContext.reactContext ?: throw Exceptions.ReactContextLost()

  override fun definition() = ModuleDefinition {
    Name("KairosAlarm")

    Function("isSupported") { true }

    AsyncFunction("getStatus") {
      val nm = context.getSystemService(NotificationManager::class.java)
      val fullScreen = Build.VERSION.SDK_INT < 34 || nm?.canUseFullScreenIntent() == true
      mapOf(
        "authorized" to true,
        "exact" to AlarmScheduler.canExact(context),
        "fullScreen" to fullScreen,
      )
    }

    // Android has nothing extra to ask up front; notifications are asked by
    // expo-notifications, exact alarms and full screen through openSettings.
    AsyncFunction("requestAuthorization") { true }

    AsyncFunction("setAlarms") { group: String, alarms: List<AlarmInput> ->
      val c = context
      val keep = AlarmStore.all(c).filter { it.group != group }
      AlarmStore.all(c).filter { it.group == group }.forEach { AlarmScheduler.cancel(c, it.key) }
      val fresh = alarms.map {
        AlarmSpec("$group:${it.id}", group, it.hour, it.minute, it.weekdays, it.title, it.body)
      }
      AlarmStore.save(c, keep + fresh)
      fresh.forEach { AlarmScheduler.schedule(c, it) }
    }

    AsyncFunction("cancelGroup") { group: String ->
      val c = context
      val all = AlarmStore.all(c)
      all.filter { it.group == group }.forEach { AlarmScheduler.cancel(c, it.key) }
      AlarmStore.save(c, all.filter { it.group != group })
    }

    AsyncFunction("test") { seconds: Int, title: String, body: String ->
      AlarmScheduler.once(context, "test", title, body, System.currentTimeMillis() + seconds.coerceAtLeast(1) * 1000L)
    }

    Function("openSettings") { kind: String ->
      val c = context
      val pkg = Uri.parse("package:${c.packageName}")
      val intent = when {
        kind == "exact" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
          Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg)
        kind == "fullScreen" && Build.VERSION.SDK_INT >= 34 ->
          Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)
        else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
      }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      try {
        c.startActivity(intent)
      } catch (e: Exception) {
        c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      }
    }
  }
}
