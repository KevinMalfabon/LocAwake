package com.cloudecode.locawake;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import com.cloudecode.locawake.models.DatabaseHelper;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;

import java.util.List;

public class GeofenceBroadcastReceiver extends BroadcastReceiver {
    private static Ringtone ringtone;
    private static Vibrator vibrator;
    private static PowerManager.WakeLock wakeLock;

    @Override
    public void onReceive(Context context, Intent intent) {
        GeofencingEvent event = GeofencingEvent.fromIntent(intent);
        if (event.hasError()) return;

        if (event.getGeofenceTransition() == Geofence.GEOFENCE_TRANSITION_ENTER) {
            List<Geofence> triggeringGeofences = event.getTriggeringGeofences();
            String alarmName = null;
            if (triggeringGeofences != null && !triggeringGeofences.isEmpty()) {
                String requestId = triggeringGeofences.get(0).getRequestId();
                if (requestId != null && requestId.startsWith("alarm_")) {
                    try {
                        int alarmId = Integer.parseInt(requestId.replace("alarm_", ""));
                        DatabaseHelper db = new DatabaseHelper(context);
                        com.cloudecode.locawake.models.Alarm alarm = db.getAlarmById(alarmId);
                        if (alarm != null) {
                            alarmName = alarm.getName();
                            dispararAlarma(context, alarmName, alarmId);
                            return;
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }
            dispararAlarma(context, alarmName, -1);
        }
    }

    /** Llamar para disparar la alarma manualmente (ej: al activar el switch estando dentro del radio) */
    public static void triggerAlarm(Context context, String alarmName, int alarmId) {
        new GeofenceBroadcastReceiver().dispararAlarma(context, alarmName, alarmId);
    }

    private void dispararAlarma(Context context, String alarmName, int alarmId) {
        // WakeLock para que la alarma suene aunque el dispositivo esté en modo ahorro
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "LocAwake:AlarmWakeLock");
            wakeLock.acquire(60 * 1000L); // 60 segundos máx
        }

        // Patrón Anti-Duplicación: Si ya está sonando una alarma, no instanciamos una nueva
        // para evitar orfandad de MediaPlayer (ej: geofence vs manual triggering al mismo tiempo).
        if (ringtone == null) {
            // 1. Sonido de alarma
            Uri alert = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alert == null) alert = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            if (alert == null) alert = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

            ringtone = RingtoneManager.getRingtone(context, alert);
            if (ringtone != null) {
                ringtone.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setFlags(AudioAttributes.FLAG_AUDIBILITY_ENFORCED)
                        .build());
                ringtone.play();
            }

            // 2. Vibración con USAGE_ALARM para que funcione durante la alarma (bypass DND, etc.)
            Vibrator v = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                v = vm != null ? vm.getDefaultVibrator() : (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            } else {
                v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
            vibrator = v;
            if (vibrator != null && vibrator.hasVibrator()) {
                VibrationEffect effect;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    long[] pattern = {0, 1000, 500};
                    int[] amplitudes = {0, 255, 0};
                    effect = VibrationEffect.createWaveform(pattern, amplitudes, 1);
                } else {
                    effect = null;
                }
                if (effect != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        VibrationAttributes attrs = new VibrationAttributes.Builder()
                                .setUsage(VibrationAttributes.USAGE_ALARM)
                                .build();
                        vibrator.vibrate(effect, attrs);
                    } else {
                        vibrator.vibrate(effect);
                    }
                } else {
                    long[] pattern = {0, 1000, 500};
                    vibrator.vibrate(pattern, 0);
                }
            }
        }

        // 3. Abrir Activity para que el usuario pueda desactivar la alarma (incluso con pantalla bloqueada)
        Intent alarmIntent = new Intent(context, AlarmActivity.class);
        alarmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                | Intent.FLAG_ACTIVITY_NO_HISTORY | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (alarmName != null) alarmIntent.putExtra(AlarmActivity.EXTRA_ALARM_NAME, alarmName);
        if (alarmId >= 0) alarmIntent.putExtra(AlarmActivity.EXTRA_ALARM_ID, alarmId);
        
        android.app.PendingIntent fullScreenPendingIntent = android.app.PendingIntent.getActivity(
                context,
                0,
                alarmIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE
        );

        // Acción rápida de apagar en la notificación
        Intent stopIntent = new Intent(context, StopAlarmReceiver.class);
        stopIntent.setAction(StopAlarmReceiver.ACTION_STOP_ALARM);
        stopIntent.putExtra(StopAlarmReceiver.EXTRA_ALARM_ID, alarmId);
        android.app.PendingIntent stopPendingIntent = android.app.PendingIntent.getBroadcast(
                context,
                1,
                stopIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE
        );

        String channelId = "locawake_alarm_channel";
        android.app.NotificationManager notificationManager = (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel(
                    channelId,
                    "Alarmas de Ubicación",
                    android.app.NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notitas cuando llegas a tu destino");
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        androidx.core.app.NotificationCompat.Builder builder = new androidx.core.app.NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_location)
                .setContentTitle(alarmName != null ? alarmName : "¡Llegando al destino!")
                .setContentText("Has entrado al radio de tu alarma. Toca para apagar.")
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_MAX)
                .setCategory(androidx.core.app.NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Apagar Alarma", stopPendingIntent)
                .setAutoCancel(false)
                .setOngoing(true);

        if (notificationManager != null) {
            notificationManager.notify(1001, builder.build());
        }
    }

    public static void detenerAlarma(android.content.Context context) {
        if (ringtone != null) {
            try { ringtone.stop(); } catch (Exception ignored) {}
            ringtone = null;
        }
        if (vibrator != null) {
            vibrator.cancel();
            vibrator = null;
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            wakeLock = null;
        }
        if (context != null) {
            android.app.NotificationManager nm = (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(1001);
        }
    }
}
