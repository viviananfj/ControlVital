package com.utfv.controlvital;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

public class AlarmasUtils {

    public static void programarAlarmasMedicamento(Context context, String nombre, int duracionDias, List<String> horarios24H, String medicamentoId) {

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());

        for (String hora : horarios24H) {
            try {
                Date date = sdf.parse(hora);
                if (date == null) continue;

                // obtener la hora actual
                Calendar ahora = Calendar.getInstance();
                Calendar calendar = Calendar.getInstance();
                calendar.set(Calendar.HOUR_OF_DAY, date.getHours());
                calendar.set(Calendar.MINUTE, date.getMinutes());
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);

                //  alarma día siguiente
                if (calendar.before(ahora)) {
                    calendar.add(Calendar.DAY_OF_YEAR, 1);
                }

                // programar una alarma por cada día de duración
                for (int i = 0; i < duracionDias; i++) {
                    Calendar alarmaDia = (Calendar) calendar.clone();
                    alarmaDia.add(Calendar.DAY_OF_YEAR, i);

                    int requestCode = Objects.hash(medicamentoId, hora, i);

                    Intent intent = new Intent(context, AlarmReceiver.class);
                    intent.putExtra("nombreMedicamento", nombre);
                    intent.putExtra("hora", hora);
                    intent.putExtra("medicamentoId", medicamentoId);

                    PendingIntent pendingIntent = PendingIntent.getBroadcast(
                            context,
                            requestCode,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );

                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            alarmaDia.getTimeInMillis(),
                            pendingIntent
                    );

                    Log.d("AlarmasUtils", "Alarma programada: " + hora + " día +" + i);
                }

            } catch (ParseException e) {
                Log.e("AlarmasUtils", "Error al parsear hora: " + hora);
            }
        }
    }
}
