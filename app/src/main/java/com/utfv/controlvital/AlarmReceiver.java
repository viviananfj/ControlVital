package com.utfv.controlvital;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;


import android.util.Log;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String nombreMedicamento = intent.getStringExtra("nombreMedicamento");
        String hora = intent.getStringExtra("hora");

        if (nombreMedicamento != null && hora != null) {
            Log.d("AlarmReceiver", "🔔 Mostrando notificación para " + nombreMedicamento + " a las " + hora);

            NotificationUtils.mostrarNotificacionToma(
                    context,
                    nombreMedicamento,
                    nombreMedicamento,
                    hora
            );
        } else {
            Log.w("AlarmReceiver", "Datos insuficientes para mostrar notificación");
        }
    }
}

