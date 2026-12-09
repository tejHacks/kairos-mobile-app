package expo.modules.kairosalarm

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.text.DateFormat
import java.util.Date

/** The full-screen alarm, over the lock screen: the prayer, Stop and Snooze. */
class AlarmActivity : Activity() {
  private val closed = object : BroadcastReceiver() {
    override fun onReceive(c: Context?, i: Intent?) = finish()
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    setContentView(layout())

    val filter = IntentFilter(AlarmService.ACTION_CLOSED)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      registerReceiver(closed, filter, Context.RECEIVER_NOT_EXPORTED)
    } else {
      @Suppress("UnspecifiedRegisterReceiverFlag")
      registerReceiver(closed, filter)
    }
  }

  override fun onDestroy() {
    try {
      unregisterReceiver(closed)
    } catch (e: Exception) {
    }
    super.onDestroy()
  }

  private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

  private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
    text = s
    textSize = size
    setTextColor(color)
    gravity = Gravity.CENTER
    if (bold) typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
  }

  private fun button(label: String, filled: Boolean, onTap: () -> Unit) = TextView(this).apply {
    text = label
    textSize = 18f
    gravity = Gravity.CENTER
    typeface = Typeface.DEFAULT_BOLD
    setTextColor(if (filled) INK else GOLD)
    background = GradientDrawable().apply {
      cornerRadius = dp(18f).toFloat()
      if (filled) setColor(GOLD) else setStroke(dp(2f), GOLD)
    }
    setPadding(0, dp(18f), 0, dp(18f))
    setOnClickListener { onTap() }
  }

  private fun layout() = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    gravity = Gravity.CENTER
    setBackgroundColor(BG)
    setPadding(dp(28f), dp(48f), dp(28f), dp(48f))

    val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Time to pray"
    val body = intent.getStringExtra(AlarmScheduler.EXTRA_BODY) ?: ""
    val now = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())

    addView(text("🕊️", 56f, Color.WHITE))
    addView(text(now, 64f, GOLD, bold = true))
    addView(text(title, 28f, CREAM, bold = true).apply { setPadding(0, dp(12f), 0, dp(8f)) })
    if (body.isNotBlank()) addView(text(body, 16f, MUTED).apply { setLineSpacing(0f, 1.3f) })

    val gap = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
      .apply { topMargin = dp(36f) }
    addView(button("Stop", filled = true) { send(AlarmService.ACTION_STOP) }, gap)
    val gap2 = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
      .apply { topMargin = dp(14f) }
    addView(button("Snooze 5 min", filled = false) { send(AlarmService.ACTION_SNOOZE) }, gap2)
  }

  private fun send(action: String) {
    startService(Intent(this, AlarmService::class.java).setAction(action))
    finish()
  }

  companion object {
    private val BG = Color.parseColor("#0E0D13")
    private val GOLD = Color.parseColor("#E0B850")
    private val CREAM = Color.parseColor("#F7F5F0")
    private val MUTED = Color.parseColor("#B8B2A6")
    private val INK = Color.parseColor("#0E0D13")
  }
}
