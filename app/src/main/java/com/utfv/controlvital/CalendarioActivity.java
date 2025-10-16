package com.utfv.controlvital;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.Intent;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import android.view.View;
import android.graphics.Typeface;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;


public class CalendarioActivity extends AppCompatActivity {
    CalendarView calendarView;
    LinearLayout contenedorMedicamentos;
    FirebaseFirestore db;
    BottomNavigationView bottomNavigationView;
    String userId;


    SimpleDateFormat formatoFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    SimpleDateFormat formatoFechaCompleto = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendario);

        db = FirebaseFirestore.getInstance();
        calendarView = findViewById(R.id.calendarView);
        contenedorMedicamentos = findViewById(R.id.contenedorMedicamentos);
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                .getString("user_id", null);

        if (userId == null) {
            Toast.makeText(this, "Inicia sesión primero", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        long fechaHoy = Calendar.getInstance().getTimeInMillis();
        calendarView.setDate(fechaHoy, false, true);
        cargarMedicamentosDelDia(formatoFecha.format(new Date(fechaHoy)));

        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            Calendar cal = Calendar.getInstance();
            cal.set(year, month, dayOfMonth);
            String fechaSeleccionada = formatoFecha.format(cal.getTime());
            cargarMedicamentosDelDia(fechaSeleccionada);
        });

        configurarBottomNavigation();
    }

    private void configurarBottomNavigation() {
        bottomNavigationView.setSelectedItemId(R.id.nav_calendario);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_calendario) {
                return true;
            } else if (itemId == R.id.nav_home) {
                startActivity(new Intent(this, PantallaPrincipalActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_medicamento) {
                startActivity(new Intent(this, ListaMedicamentosActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_sintomas) {
                startActivity(new Intent(this, HistorialSintomasActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_compartir) {
                startActivity(new Intent(this, CompartirAppActivity.class));
                finish();
                return true;
            }
            return false;
        });
    }


    private void cargarMedicamentosDelDia(String fechaSeleccionada) {
        contenedorMedicamentos.removeAllViews();
        db.collection("usuarios")
                .document(userId)
                .collection("medicamentos")
                .get()
                .addOnSuccessListener(query -> {
                    boolean hayMedicamentos = false;

                    for (QueryDocumentSnapshot doc : query) {
                        String nombre = doc.getString("nombre");
                        String tipo = doc.getString("tipo");
                        String duracionStr = doc.getString("duracion_dias");
                        String fechaInicioStr = doc.getString("fechaInicio");
                        String estado = doc.getString("estado");

                        if (nombre == null || tipo == null || duracionStr == null || fechaInicioStr == null)
                            continue;

                        int duracionDias;
                        try {
                            duracionDias = Integer.parseInt(duracionStr);
                        } catch (NumberFormatException e) {
                            duracionDias = 1;
                        }

                        try {
                            Date fechaInicioDateFull = formatoFechaCompleto.parse(fechaInicioStr);
                            Date fechaInicioDate = eliminarHoraDeFecha(fechaInicioDateFull);
                            Calendar calInicio = Calendar.getInstance();
                            calInicio.setTime(fechaInicioDate);
                            //calculo
                            Calendar calFin = (Calendar) calInicio.clone();
                            calFin.add(Calendar.DAY_OF_YEAR, duracionDias - 1);

                            Date fechaSeleccionadaDate = eliminarHoraDeFecha(formatoFecha.parse(fechaSeleccionada));

                            if (fechaSeleccionadaDate.compareTo(calInicio.getTime()) >= 0 &&
                                    fechaSeleccionadaDate.compareTo(calFin.getTime()) <= 0) {


                                long diffMillis = calFin.getTimeInMillis() - fechaSeleccionadaDate.getTime();
                                long diasPendientesLong = TimeUnit.DAYS.convert(diffMillis, TimeUnit.MILLISECONDS) + 1;
                                int diasPendientes = (int) diasPendientesLong;


                                if (diasPendientes < 1) diasPendientes = 1;
                                hayMedicamentos = true;
                                contenedorMedicamentos.addView(crearTarjetaMedicamento(nombre, tipo, duracionDias, diasPendientes));
                            }

                        } catch (ParseException e) {
                            Toast.makeText(CalendarioActivity.this, "Error de formato de fecha en DB: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            e.printStackTrace();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    if (!hayMedicamentos) {
                        TextView tv = new TextView(this);
                        tv.setText("No hay medicamentos programados para este día.");
                        tv.setTextColor(ContextCompat.getColor(this, R.color.colorGrisOscuroTexto));
                        tv.setTextSize(16f);
                        tv.setGravity(Gravity.CENTER);

                        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        );

                        params.setMargins(0, 50, 0, 0);
                        tv.setLayoutParams(params);

                        contenedorMedicamentos.addView(tv);
                    }
                })

                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al cargar medicamentos", Toast.LENGTH_SHORT).show();
                });

    }

    private Date eliminarHoraDeFecha(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private View crearTarjetaMedicamento(String nombre, String tipo, int duracionDias, int diasPendientes) {
        LinearLayout cardLayout = new LinearLayout(this);
        cardLayout.setOrientation(LinearLayout.VERTICAL);
        cardLayout.setBackgroundResource(R.drawable.recuadro_blanco_moderno);
        cardLayout.setPadding(20, 20, 20, 20);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 20);
        cardLayout.setLayoutParams(params);


        TextView tvNombre = new TextView(this);
        tvNombre.setText(nombre + " (" + tipo + ")");
        tvNombre.setTextColor(ContextCompat.getColor(this, R.color.colorTituloTarjeta));
        tvNombre.setTextSize(18f);
        tvNombre.setTypeface(null, Typeface.BOLD);

        // duración total y dias restan
        TextView tvDetalle = new TextView(this);
        String textoDuracion = "Duración total: " + duracionDias + (duracionDias > 1 ? " días" : " día");
        String textoPendiente = " | Quedan: " + diasPendientes + (diasPendientes > 1 ? " días" : " día") + " de tratamiento";
        tvDetalle.setText(textoDuracion + textoPendiente);



        int colorDetalle = R.color.colorRosaPrimario;
        tvDetalle.setTextColor(ContextCompat.getColor(this, colorDetalle));
        tvDetalle.setTextSize(14f);
        cardLayout.addView(tvNombre);
        cardLayout.addView(tvDetalle);
        return cardLayout;

    }
}