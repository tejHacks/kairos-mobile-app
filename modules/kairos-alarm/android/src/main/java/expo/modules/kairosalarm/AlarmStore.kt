package expo.modules.kairosalarm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** One saved alarm. Weekdays use 1 = Sunday ... 7 = Saturday; empty means every day. */
data class AlarmSpec(
  val key: String,
  val group: String,
  val hour: Int,
  val minute: Int,
  val weekdays: List<Int>,
  val title: String,
  val body: String,
) {
  fun toJson(): JSONObject = JSONObject()
    .put("key", key)
    .put("group", group)
    .put("hour", hour)
    .put("minute", minute)
    .put("weekdays", JSONArray(weekdays))
    .put("title", title)
    .put("body", body)

  /** The next time this alarm should ring, strictly after [from]. */
  fun nextTrigger(from: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
      timeInMillis = from
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    repeat(8) {
      val dayOk = weekdays.isEmpty() || weekdays.contains(cal.get(Calendar.DAY_OF_WEEK))
      if (cal.timeInMillis > from && dayOk) return cal.timeInMillis
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
  }

  companion object {
    fun fromJson(o: JSONObject): AlarmSpec {
      val days = o.optJSONArray("weekdays")
      return AlarmSpec(
        key = o.getString("key"),
        group = o.getString("group"),
        hour = o.getInt("hour"),
        minute = o.getInt("minute"),
        weekdays = if (days == null) emptyList() else (0 until days.length()).map { days.getInt(it) },
        title = o.optString("title"),
        body = o.optString("body"),
      )
    }
  }
}

/** Alarms live in SharedPreferences so they can be put back after a reboot. */
object AlarmStore {
  private const val PREFS = "kairos_alarms"
  private const val KEY = "alarms"

  private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun all(c: Context): List<AlarmSpec> {
    val raw = prefs(c).getString(KEY, null) ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      (0 until arr.length()).map { AlarmSpec.fromJson(arr.getJSONObject(it)) }
    } catch (e: Exception) {
      emptyList()
    }
  }

  fun save(c: Context, alarms: List<AlarmSpec>) {
    val arr = JSONArray()
    alarms.forEach { arr.put(it.toJson()) }
    prefs(c).edit().putString(KEY, arr.toString()).apply()
  }

  fun get(c: Context, key: String): AlarmSpec? = all(c).firstOrNull { it.key == key }
}
