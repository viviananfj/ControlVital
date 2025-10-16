package com.utfv.controlvital;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

public class ListaMedicamentosActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private LinearLayout layoutMedicamentos;
    private BottomNavigationView bottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_medicamentos);

        db = FirebaseFirestore.getInstance();
        layoutMedicamentos = findViewById(R.id.layoutMedicamentos);
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        Button btnRegistrarNuevo = findViewById(R.id.btnRegistrarNuevo);
        btnRegistrarNuevo.setOnClickListener(v -> {
            Intent intent = new Intent(ListaMedicamentosActivity.this, MedicamentoActivity.class);
            startActivity(intent);
        });

        configurarBottomNavigation();
        cargarMedicamentos();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarMedicamentos();
    }

    private void configurarBottomNavigation() {
        bottomNavigationView.setSelectedItemId(R.id.nav_medicamento);

        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_medicamento) {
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

    private void cargarMedicamentos() {
        String userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                .getString("user_id", null);
        if (userId == null) return;

        db.collection("usuarios").document(userId)
                .collection("medicamentos")
                .get()
                .addOnSuccessListener(query -> {
                    layoutMedicamentos.removeAllViews();

                    if (query.isEmpty()) {
                        TextView tv = new TextView(this);
                        tv.setText("No hay medicamentos registrados.");
                        tv.setTextColor(ContextCompat.getColor(this, R.color.colorGrisOscuroTexto));
                        tv.setTextSize(16f);
                        tv.setGravity(Gravity.CENTER_HORIZONTAL);
                        tv.setPadding(0, 50, 0, 0);
                        layoutMedicamentos.addView(tv);
                        return;
                    }

                    List<View> tarjetasList = new ArrayList<>();
                    final int totalDocs = query.size();
                    final int[] completados = {0};

                    for (QueryDocumentSnapshot doc : query) {
                        String id = doc.getId();
                        String nombre = doc.getString("nombre");
                        String tipo = doc.getString("tipo");
                        String duracion = doc.getString("duracion_dias");

                        db.collection("usuarios").document(userId)
                                .collection("medicamentos").document(id)
                                .collection("horarios")
                                .get()
                                .addOnSuccessListener(subquery -> {

                                    // evita duplicados de horarios
                                    Set<String> horariosUnicos = new HashSet<>();
                                    for (QueryDocumentSnapshot hDoc : subquery) {
                                        String hora = hDoc.getString("hora");
                                        if (hora != null) horariosUnicos.add(hora);
                                    }

                                    // lista
                                    List<String> horarios24H = new ArrayList<>(horariosUnicos);
                                    Collections.sort(horarios24H, new HorarioComparator());

                                    tarjetasList.add(crearTarjetaMedicamento(id, nombre, tipo, duracion, horarios24H));

                                    completados[0]++;
                                    if (completados[0] == totalDocs) {
                                        layoutMedicamentos.removeAllViews();
                                        for (View tarjeta : tarjetasList) {
                                            layoutMedicamentos.addView(tarjeta);
                                        }
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    completados[0]++;
                                    Toast.makeText(this, "Error al leer horarios", Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al cargar medicamentos", Toast.LENGTH_SHORT).show()
                );
    }

    private View crearTarjetaMedicamento(String id, String nombre, String tipo, String duracion, List<String> horarios24H) {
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
        cardLayout.addView(tvNombre);

        TextView tvDetalle = new TextView(this);
        tvDetalle.setText("Duración: " + duracion + " días");
        tvDetalle.setTextColor(ContextCompat.getColor(this, R.color.colorDetalleTarjeta));
        tvDetalle.setTextSize(14f);
        cardLayout.addView(tvDetalle);

        if (horarios24H != null && !horarios24H.isEmpty()) {
            TextView tvHorarios = new TextView(this);
            String horariosStr = "Horarios: " + String.join(", ", horarios24H);
            tvHorarios.setText(horariosStr);
            tvHorarios.setTextColor(ContextCompat.getColor(this, R.color.colorRosaPrimario));
            tvHorarios.setTextSize(14f);
            tvHorarios.setTypeface(null, Typeface.BOLD);
            tvHorarios.setPadding(0, 8, 0, 0);
            cardLayout.addView(tvHorarios);
        } else {
            TextView tvHorarios = new TextView(this);
            tvHorarios.setText("Horarios: No registrados");
            tvHorarios.setTextColor(ContextCompat.getColor(this, R.color.colorDetalleTarjeta));
            tvHorarios.setTextSize(14f);
            tvHorarios.setPadding(0, 8, 0, 0);
            cardLayout.addView(tvHorarios);
        }

        cardLayout.setOnClickListener(v -> mostrarDialogoEditar(id, nombre, tipo, duracion, horarios24H));

        return cardLayout;
    }

    private void mostrarDialogoEditar(String id, String nombre, String tipo, String duracion, List<String> horariosActuales) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialogo_editar_medicamento, null);

        EditText etNombre = dialogView.findViewById(R.id.etNombreEditar);
        Spinner spinnerTipo = dialogView.findViewById(R.id.spinnerTipoEditar);
        EditText etDuracion = dialogView.findViewById(R.id.etDuracionEditar);
        LinearLayout layoutHorarios = dialogView.findViewById(R.id.layoutHorariosExistentes);
        Button btnAgregarHorario = dialogView.findViewById(R.id.btnAgregarHorario);

        final List<String> horariosEditables = new ArrayList<>(horariosActuales != null ? horariosActuales : Collections.emptyList());

        String[] tipos = {"Cápsula", "Jarabe", "Inyección", "Gotas", "Tableta"};
        ArrayAdapter<String> adapterTipo = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, tipos);
        adapterTipo.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTipo.setAdapter(adapterTipo);

        etNombre.setText(nombre);
        etDuracion.setText(duracion);

        int tipoIndex = 0;
        for (int i = 0; i < tipos.length; i++) {
            if (tipos[i].equalsIgnoreCase(tipo)) {
                tipoIndex = i;
                break;
            }
        }
        spinnerTipo.setSelection(tipoIndex);

        Runnable refreshHorariosView = () -> {
            layoutHorarios.removeAllViews();
            Collections.sort(horariosEditables, new HorarioComparator());

            for (String horario24H : horariosEditables) {
                layoutHorarios.addView(crearItemHorario(horario24H, horariosEditables, layoutHorarios, id));
            }
            if (horariosEditables.isEmpty()) {
                TextView tv = new TextView(this);
                tv.setText("No hay horarios registrados.");
                tv.setTextColor(ContextCompat.getColor(this, R.color.colorDetalleTarjeta));
                tv.setGravity(Gravity.CENTER_HORIZONTAL);
                layoutHorarios.addView(tv);
            }
        };

        refreshHorariosView.run();

        btnAgregarHorario.setOnClickListener(v -> {
            int duracionDias = 0;
            try {
                duracionDias = Integer.parseInt(etDuracion.getText().toString().trim());
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Duración inválida", Toast.LENGTH_SHORT).show();
            }

            mostrarDialogoAgregarHorario(
                    horariosEditables,
                    refreshHorariosView,
                    id,
                    etNombre.getText().toString().trim(),
                    duracionDias
            );
        });

        new AlertDialog.Builder(this)
                .setTitle("Editar o eliminar medicamento")
                .setView(dialogView)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    Map<String, Object> nuevosDatos = new HashMap<>();
                    nuevosDatos.put("nombre", etNombre.getText().toString());
                    nuevosDatos.put("tipo", spinnerTipo.getSelectedItem().toString());
                    nuevosDatos.put("duracion_dias", etDuracion.getText().toString());

                    db.collection("usuarios")
                            .document(getSharedPreferences("controlvital_prefs", MODE_PRIVATE).getString("user_id", ""))
                            .collection("medicamentos").document(id)
                            .update(nuevosDatos)
                            .addOnSuccessListener(a -> {
                                Toast.makeText(this, "Medicamento actualizado", Toast.LENGTH_SHORT).show();
                                cargarMedicamentos();
                            })
                            .addOnFailureListener(e -> Toast.makeText(this, "Error al actualizar: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Eliminar", (dialog, which) -> eliminarMedicamento(id))
                .setNeutralButton("Cancelar", null)
                .show();
    }

    private void eliminarMedicamento(String id) {
        db.collection("usuarios")
                .document(getSharedPreferences("controlvital_prefs", MODE_PRIVATE).getString("user_id", ""))
                .collection("medicamentos").document(id)
                .delete()
                .addOnSuccessListener(a -> {
                    Toast.makeText(this, "Medicamento eliminado", Toast.LENGTH_SHORT).show();
                    cargarMedicamentos();
                });
    }

    private View crearItemHorario(String horario24H, List<String> listaHorarios, LinearLayout contenedor, String medicamentoId) {
        LinearLayout itemLayout = new LinearLayout(this);
        itemLayout.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        itemLayout.setOrientation(LinearLayout.HORIZONTAL);
        itemLayout.setGravity(Gravity.CENTER_VERTICAL);
        itemLayout.setPadding(0, 8, 0, 8);

        TextView tvHorario = new TextView(this);
        tvHorario.setText(horario24H);
        tvHorario.setTextColor(ContextCompat.getColor(this, android.R.color.black));
        tvHorario.setTextSize(16f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        tvHorario.setLayoutParams(params);

        ImageButton btnEliminar = new ImageButton(this);
        btnEliminar.setImageResource(android.R.drawable.ic_delete);
        btnEliminar.setBackgroundColor(ContextCompat.getColor(this, android.R.color.transparent));

        btnEliminar.setOnClickListener(v -> {
            listaHorarios.remove(horario24H);
            contenedor.removeView(itemLayout);

            String userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                    .getString("user_id", null);

            if (userId != null) {
                db.collection("usuarios")
                        .document(userId)
                        .collection("medicamentos")
                        .document(medicamentoId)
                        .collection("horarios")
                        .whereEqualTo("hora", horario24H)
                        .get()
                        .addOnSuccessListener(query -> {
                            for (QueryDocumentSnapshot doc : query) {
                                doc.getReference().delete();
                            }
                            Toast.makeText(this, "Horario eliminado en la base de datos", Toast.LENGTH_SHORT).show();
                        });
            }
        });

        itemLayout.addView(tvHorario);
        itemLayout.addView(btnEliminar);
        return itemLayout;
    }

    private void mostrarDialogoAgregarHorario(
            List<String> listaHorarios,
            Runnable refreshHorariosView,
            String medicamentoId,
            String nombre,
            int duracionDias
    ) {
        final Calendar calendar = Calendar.getInstance();
        int hora = calendar.get(Calendar.HOUR_OF_DAY);
        int minuto = calendar.get(Calendar.MINUTE);

        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(hora)
                .setMinute(minuto)
                .setTitleText("Selecciona la hora de toma")
                .build();

        timePicker.addOnPositiveButtonClickListener(v -> {
            int selectedHour = timePicker.getHour();
            int selectedMinute = timePicker.getMinute();

            String nuevoHorario24H = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute);

            if (listaHorarios.contains(nuevoHorario24H)) {
                Toast.makeText(this, "Este horario ya existe", Toast.LENGTH_SHORT).show();
                return;
            }

            listaHorarios.add(nuevoHorario24H);
            refreshHorariosView.run();
            Toast.makeText(this, "Horario " + nuevoHorario24H + " añadido", Toast.LENGTH_SHORT).show();

            String userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                    .getString("user_id", null);

            if (userId != null) {
                List<String> nuevoHorarioUnico = new ArrayList<>();
                nuevoHorarioUnico.add(nuevoHorario24H);

                SimpleDateFormat formatoFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

                for (int dia = 0; dia < duracionDias; dia++) {
                    Calendar fechaToma = Calendar.getInstance();
                    fechaToma.add(Calendar.DAY_OF_YEAR, dia);

                    Map<String, Object> nuevoHorarioMap = new HashMap<>();
                    nuevoHorarioMap.put("hora", nuevoHorario24H);

                    // ✅ Guardamos la fecha como texto (no como Timestamp)
                    nuevoHorarioMap.put("fecha", formatoFecha.format(fechaToma.getTime()));

                    nuevoHorarioMap.put("estado", "pendiente");

                    db.collection("usuarios")
                            .document(userId)
                            .collection("medicamentos")
                            .document(medicamentoId)
                            .collection("horarios")
                            .add(nuevoHorarioMap)
                            .addOnSuccessListener(aVoid -> {
                                AlarmasUtils.programarAlarmasMedicamento(
                                        this,
                                        nombre,
                                        duracionDias,
                                        nuevoHorarioUnico,
                                        medicamentoId
                                );
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Error al guardar horario: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                            );
                }

                Toast.makeText(this, "Horarios creados para " + duracionDias + " días", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Error: usuario no encontrado", Toast.LENGTH_SHORT).show();
            }
        });

        timePicker.show(getSupportFragmentManager(), "time_picker_tag");
    }


    private static class HorarioComparator implements Comparator<String> {
        @Override
        public int compare(String h1, String h2) {
            return h1.compareTo(h2);
        }
    }
}
