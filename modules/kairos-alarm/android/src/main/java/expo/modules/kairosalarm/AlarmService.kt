package expo.modules.kairosalarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Rings until you stop it: the phone's alarm sound on a loop through the alarm
 * stream (so it plays in silent mode), vibration, and a full-screen alert.
 */
class AlarmService : Service() {
  private var player: MediaPlayer? = null
  private var vibrator: Vibrator? = null
  private val handler = Handler(Looper.getMainLooper())
  private var key = ""
  private var title = ""
  private var body = ""

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        finish()
        return START_NOT_STICKY
      }
      ACTION_SNOOZE -> {
        AlarmScheduler.once(this, "$key#snooze", title, body, System.currentTimeMillis() + SNOOZE_MS)
        finish()
        return START_NOT_STICKY
      }
    }
    key = intent?.getStringExtra(AlarmScheduler.EXTRA_KEY) ?: "alarm"
    title = intent?.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Time to pray"
    body = intent?.getStringExtra(AlarmScheduler.EXTRA_BODY) ?: ""

    val notification = buildNotification(this, title, body)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
    ring()
    handler.removeCallbacksAndMessages(null)
    handler.postDelayed({ finish() }, MAX_RING_MS)
    return START_NOT_STICKY
  }

  private fun ring() {
    stopSound()
    val attrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()
    val uris = listOfNotNull(
      RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM),
      RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
      RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
      RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
    )
    for (uri in uris) {
      try {
        player = MediaPlayer().apply {
          setAudioAttributes(attrs)
          setDataSource(this@AlarmService, uri)
          isLooping = true
          prepare()
          start()
        }
        break
      } catch (e: Exception) {
        player?.release()
        player = null
      }
    }

    val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    vibrator = v
    try {
      @Suppress("DEPRECATION")
      v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 900, 700), 0), attrs)
    } catch (e: Exception) {
      // Vibration is a bonus; the sound is what matters.
    }
  }

  private fun stopSound() {
    try {
      player?.stop()
    } catch (e: Exception) {
    }
    player?.release()
    player = null
    vibrator?.cancel()
    vibrator = null
  }

  private fun finish() {
    handler.removeCallbacksAndMessages(null)
    stopSound()
    sendBroadcast(Intent(ACTION_CLOSED).setPackage(packageName))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION")
      stopForeground(true)
    }
    stopSelf()
  }

  override fun onDestroy() {
    handler.removeCallbacksAndMessages(null)
    stopSound()
    super.onDestroy()
  }

  companion object {
    const val ACTION_STOP = "expo.modules.kairosalarm.STOP"
    const val ACTION_SNOOZE = "expo.modules.kairosalarm.SNOOZE"
    const val ACTION_CLOSED = "expo.modules.kairosalarm.CLOSED"
    const val CHANNEL = "kairos_alarm"
    private const val NOTIFICATION_ID = 0x4b41
    private const val SNOOZE_MS = 5 * 60_000L
    private const val MAX_RING_MS = 3 * 60_000L

    fun start(c: Context, key: String, title: String, body: String) {
      val intent = Intent(c, AlarmService::class.java)
        .putExtra(AlarmScheduler.EXTRA_KEY, key)
        .putExtra(AlarmScheduler.EXTRA_TITLE, title)
        .putExtra(AlarmScheduler.EXTRA_BODY, body)
      try {
        ContextCompat.startForegroundService(c, intent)
      } catch (e: Exception) {
        // Android refused to start ringing from the background (inexact alarm):
        // at least show the alert so the reminder isn't lost.
        c.getSystemService(NotificationManager::class.java)
          ?.notify(NOTIFICATION_ID, buildNotification(c, title, body))
      }
    }

    private fun control(c: Context, action: String): PendingIntent =
      PendingIntent.getService(
        c,
        action.hashCode(),
        Intent(c, AlarmService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    fun buildNotification(c: Context, title: String, body: String): Notification {
      ensureChannel(c)
      val screen = Intent(c, AlarmActivity::class.java)
        .putExtra(AlarmScheduler.EXTRA_TITLE, title)
        .putExtra(AlarmScheduler.EXTRA_BODY, body)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
      val full = PendingIntent.getActivity(c, 1, screen, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
      return NotificationCompat.Builder(c, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setAutoCancel(false)
        .setContentIntent(full)
        .setFullScreenIntent(full, true)
        .addAction(0, "Snooze 5 min", control(c, ACTION_SNOOZE))
        .addAction(0, "Stop", control(c, ACTION_STOP))
        .build()
    }

    private fun ensureChannel(c: Context) {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
      val nm = c.getSystemService(NotificationManager::class.java) ?: return
      if (nm.getNotificationChannel(CHANNEL) != null) return
      val ch = NotificationChannel(CHANNEL, "Prayer alarms", NotificationManager.IMPORTANCE_HIGH).apply {
        description = "Prayer and fasting reminders that ring like an alarm"
        setSound(null, null) // the service plays the alarm itself, on a loop
        enableVibration(false)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        setBypassDnd(true)
      }
      nm.createNotificationChannel(ch)
    }
  }
}
