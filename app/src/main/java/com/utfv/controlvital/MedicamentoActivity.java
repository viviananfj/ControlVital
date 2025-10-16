package com.utfv.controlvital;

import androidx.appcompat.app.AppCompatActivity;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.*;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.utfv.controlvital.R;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

public class MedicamentoActivity extends AppCompatActivity {

    EditText etNombre, etDuracionDias;
    Spinner spinnerTipo;
    Button btnAgregar, btnMasHorario;
    ListView listaHorarios;
    BottomNavigationView bottomNavigationView;

    FirebaseFirestore db;
    ArrayList<String> horariosSeleccionados = new ArrayList<>();
    ArrayAdapter<String> adapterHorarios;

    private static final String SPINNER_HINT = "Tipo";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicamento);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        }

        db = FirebaseFirestore.getInstance();

        etNombre = findViewById(R.id.etNombreMedicamento);
        spinnerTipo = findViewById(R.id.spinnerTipo);
        etDuracionDias = findViewById(R.id.etDuracionDias);
        btnAgregar = findViewById(R.id.btnAgregar);
        btnMasHorario = findViewById(R.id.btnMasHorario);
        listaHorarios = findViewById(R.id.listaHorarios);
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        configurarSpinnerTipo();
        configurarListaHorarios();
        configurarBottomNavigation();

        btnMasHorario.setOnClickListener(v -> mostrarSelectorHora());
        btnAgregar.setOnClickListener(v -> guardarMedicamento());
    }

    private void configurarBottomNavigation() {
        bottomNavigationView.setSelectedItemId(R.id.nav_medicamento);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_medicamento) {
                startActivity(new Intent(this, ListaMedicamentosActivity.class));
                return true;
            } else if (itemId == R.id.nav_home) {
                startActivity(new Intent(this, PantallaPrincipalActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_calendario) {
                startActivity(new Intent(this, CalendarioActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_sintomas) {
                startActivity(new Intent(this, SintomasActivity.class));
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

    private void configurarSpinnerTipo() {
        String[] tipos = {"Tipo", "Tableta", "Cápsula", "Jarabe", "Inyección", "Gotas"};
        ArrayAdapter<String> adapterTipo = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, tipos
        );
        adapterTipo.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTipo.setAdapter(adapterTipo);
    }

    private void configurarListaHorarios() {
        adapterHorarios = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, new ArrayList<>()
        );
        listaHorarios.setAdapter(adapterHorarios);

        listaHorarios.setOnItemLongClickListener((parent, view, position, id) -> {
            String horarioAMPM = adapterHorarios.getItem(position);
            String horario24H = convertirAMPMa24H(horarioAMPM);
            horariosSeleccionados.remove(horario24H);
            refrescarListaHorariosUsuario();
            actualizarVisibilidadListaHorarios();
            return true;
        });

        actualizarVisibilidadListaHorarios();
    }

    private void mostrarSelectorHora() {
        final Calendar calendar = Calendar.getInstance();
        int hora = calendar.get(Calendar.HOUR_OF_DAY);
        int minuto = calendar.get(Calendar.MINUTE);

        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(hora)
                .setMinute(minuto)
                .setTitleText("Selecciona la hora")
                .build();

        timePicker.addOnPositiveButtonClickListener(v -> {
            int selectedHour = timePicker.getHour();
            int selectedMinute = timePicker.getMinute();

            String horario24H = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute);

            if (horariosSeleccionados.contains(horario24H)) {
                Toast.makeText(this, "Esta hora ya está registrada.", Toast.LENGTH_SHORT).show();
                return;
            }

            horariosSeleccionados.add(horario24H);
            Collections.sort(horariosSeleccionados);
            refrescarListaHorariosUsuario();
            actualizarVisibilidadListaHorarios();
        });

        timePicker.show(getSupportFragmentManager(), "time_picker");
    }

    private void refrescarListaHorariosUsuario() {
        adapterHorarios.clear();
        SimpleDateFormat format24H = new SimpleDateFormat("HH:mm", Locale.getDefault());
        SimpleDateFormat format12H = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        for (String horario24H : horariosSeleccionados) {
            try {
                Date date = format24H.parse(horario24H);
                adapterHorarios.add(format12H.format(date));
            } catch (ParseException e) {
                e.printStackTrace();
                adapterHorarios.add(horario24H + " (Error)");
            }
        }
        adapterHorarios.notifyDataSetChanged();
    }

    private String convertirAMPMa24H(String horarioAMPM) {
        try {
            SimpleDateFormat format12H = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            SimpleDateFormat format24H = new SimpleDateFormat("HH:mm", Locale.getDefault());
            Date date = format12H.parse(horarioAMPM);
            return format24H.format(date);
        } catch (ParseException e) {
            e.printStackTrace();
            return horarioAMPM;
        }
    }

    private void guardarMedicamento() {
        String nombre = etNombre.getText().toString().trim();
        String tipo = spinnerTipo.getSelectedItem().toString();
        String duracion = etDuracionDias.getText().toString().trim();

        if (nombre.isEmpty() || duracion.isEmpty() || horariosSeleccionados.isEmpty() || tipo.equals(SPINNER_HINT)) {
            Toast.makeText(this, "Completa todos los campos y agrega al menos un horario", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                .getString("user_id", null);
        if (userId == null) {
            Toast.makeText(this, "Error: Usuario no logueado", Toast.LENGTH_SHORT).show();
            return;
        }

        verificarPermisoAlarma();

        String fechaInicio = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(Calendar.getInstance().getTime());

        Map<String, Object> medicamento = new HashMap<>();
        medicamento.put("nombre", nombre);
        medicamento.put("tipo", tipo);
        medicamento.put("duracion_dias", duracion);
        medicamento.put("alertaActiva", true);
        medicamento.put("fechaInicio", fechaInicio);

        db.collection("usuarios")
                .document(userId)
                .collection("medicamentos")
                .add(medicamento)
                .addOnSuccessListener(docRef -> {

                    int duracionDias = Integer.parseInt(duracion);
                    Calendar fecha = Calendar.getInstance();
                    SimpleDateFormat sdfFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

                    // dias
                    for (int dia = 0; dia < duracionDias; dia++) {
                        String fechaTexto = sdfFecha.format(fecha.getTime());

                        // horarios
                        for (String horario24H : horariosSeleccionados) {
                            Map<String, Object> horarioData = new HashMap<>();
                            horarioData.put("hora", horario24H);
                            horarioData.put("estado", "pendiente");
                            horarioData.put("fecha", fechaTexto);

                            db.collection("usuarios")
                                    .document(userId)
                                    .collection("medicamentos")
                                    .document(docRef.getId())
                                    .collection("horarios")
                                    .add(horarioData)
                                    .addOnSuccessListener(horarioRef -> {
                                        // programar alarma individual
                                        List<String> horarioUnico = Collections.singletonList(horario24H);
                                        AlarmasUtils.programarAlarmasMedicamento(
                                                MedicamentoActivity.this,
                                                nombre,
                                                duracionDias,
                                                horarioUnico,
                                                docRef.getId()
                                        );
                                    });
                        }

                        fecha.add(Calendar.DAY_OF_YEAR, 1);
                    }

                    Toast.makeText(this, "Medicamento y horarios guardados correctamente", Toast.LENGTH_SHORT).show();

                    // 🔹 Limpiar la interfaz
                    etNombre.setText("");
                    etDuracionDias.setText("");
                    spinnerTipo.setSelection(0);
                    horariosSeleccionados.clear();
                    refrescarListaHorariosUsuario();
                    actualizarVisibilidadListaHorarios();

                    startActivity(new Intent(MedicamentoActivity.this, ListaMedicamentosActivity.class));
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void verificarPermisoAlarma() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { // Android 12+
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (alarmManager != null) {
                try {
                    if (!alarmManager.canScheduleExactAlarms()) {
                        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        startActivity(intent);
                    }
                } catch (SecurityException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void actualizarVisibilidadListaHorarios() {
        listaHorarios.setVisibility(horariosSeleccionados.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
