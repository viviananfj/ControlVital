package com.utfv.controlvital;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class PantallaPrincipalActivity extends AppCompatActivity {

    FirebaseFirestore db;
    FirebaseAuth auth;

    SimpleDateFormat horaFormato24H = new SimpleDateFormat("HH:mm", Locale.getDefault());
    SimpleDateFormat formatoFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    BottomNavigationView bottomNavigationView;
    FloatingActionButton fabPerfil;
    TextView tvProximoMedicamento;
    LinearLayout layoutBotonesAccion;
    Button btnTomada, btnOmitir;

    ScrollView layoutPendientesScroll;
    LinearLayout layoutListaPendientes;

    private String proximoMedicamentoId = null;
    private String proximaHora24H = null;
    private String userId;
    private final AtomicBoolean isTaskRunning = new AtomicBoolean(false);

    // Listeners management
    private ListenerRegistration medicamentosListener;
    private final Map<String, ListenerRegistration> horarioListeners = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pantalla_principal);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        bottomNavigationView = findViewById(R.id.bottom_navigation);
        fabPerfil = findViewById(R.id.fab_perfil);
        tvProximoMedicamento = findViewById(R.id.tvProximoMedicamento);
        layoutBotonesAccion = findViewById(R.id.layout_botones_accion);
        btnTomada = findViewById(R.id.btnTomada);
        btnOmitir = findViewById(R.id.btnOmitir);
        layoutPendientesScroll = findViewById(R.id.layout_pendientes_scroll);
        layoutListaPendientes = findViewById(R.id.layout_lista_pendientes);

        userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                .getString("user_id", null);

        if (userId != null) {
            iniciarListeners(userId);
        } else {
            Toast.makeText(this, "Usuario no autenticado", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        fabPerfil.setOnClickListener(v -> startActivity(new Intent(this, PerfilActivity.class)));
        configurarBottomNavigation();
        configurarListenersAccion();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (userId != null && medicamentosListener == null) {
            iniciarListeners(userId);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // quitar todos los listeners al destruir la actividad
        if (medicamentosListener != null) {
            medicamentosListener.remove();
            medicamentosListener = null;
        }
        for (ListenerRegistration lr : horarioListeners.values()) {
            lr.remove();
        }
        horarioListeners.clear();
    }

    private void configurarBottomNavigation() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) return true;
            else if (itemId == R.id.nav_calendario) startActivity(new Intent(this, CalendarioActivity.class));
            else if (itemId == R.id.nav_medicamento) startActivity(new Intent(this, ListaMedicamentosActivity.class));
            else if (itemId == R.id.nav_sintomas) startActivity(new Intent(this, HistorialSintomasActivity.class));
            else if (itemId == R.id.nav_compartir) startActivity(new Intent(this, CompartirAppActivity.class));
            return true;
        });
        bottomNavigationView.setSelectedItemId(R.id.nav_home);
    }

    private void configurarListenersAccion() {
        btnTomada.setOnClickListener(v -> registrarAccionHorario("tomado"));
        btnOmitir.setOnClickListener(v -> registrarAccionHorario("omitido"));
    }

    private void registrarAccionHorario(String accion) {
        if (proximoMedicamentoId == null || proximaHora24H == null) {
            Toast.makeText(this, "No hay un medicamento próximo para registrar", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // obtener el tiempo programado para hoy
            long tiempoProgramado = obtenerTiempoHoy(proximaHora24H);
            long tiempoActual = System.currentTimeMillis();

            // se permite la toma 1 minuto antes
            if (tiempoActual < tiempoProgramado - 60000) {
                Toast.makeText(this, "Aun no es momento de tomar este medicamento.", Toast.LENGTH_SHORT).show();
                return;
            }

        } catch (ParseException e) {
            Log.e("RegistroToma", "Error al parsear la hora: " + proximaHora24H, e);
            Toast.makeText(this, "Error de validación de hora.", Toast.LENGTH_SHORT).show();
            return;
        }

        // registro base
        String fechaHoy = formatoFecha.format(new Date());
        db.collection("usuarios")
                .document(userId)
                .collection("medicamentos")
                .document(proximoMedicamentoId)
                .collection("horarios")
                .whereEqualTo("hora", proximaHora24H)
                .whereEqualTo("fecha", fechaHoy)
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot horarioDoc = snapshot.getDocuments().get(0);
                        horarioDoc.getReference()
                                .update("estado", accion, "horaTomaReal", new Date())
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(this, "Estado marcado como " + accion, Toast.LENGTH_SHORT).show();
                                    // cálculo del próximo medicamento
                                    proximoMedicamentoId = null;
                                    proximaHora24H = null;
                                    layoutBotonesAccion.setVisibility(View.GONE);
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Error al actualizar el estado: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        Toast.makeText(this, "No se encontró el horario actual", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al consultar la base de datos: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void iniciarListeners(String userId) {
        if (medicamentosListener != null) {
            medicamentosListener.remove();
            medicamentosListener = null;
        }

        medicamentosListener = db.collection("usuarios")
                .document(userId)
                .collection("medicamentos")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        return;
                    }
                    if (snapshots == null) return;

                    Set<String> actuales = new HashSet<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        actuales.add(doc.getId());
                    }

                    // Quitar listeners de medicamentos que ya no existen
                    List<String> eliminar = new ArrayList<>();
                    for (String idExistente : horarioListeners.keySet()) {
                        if (!actuales.contains(idExistente)) {
                            ListenerRegistration lr = horarioListeners.get(idExistente);
                            if (lr != null) lr.remove();
                            eliminar.add(idExistente);
                        }
                    }
                    for (String id : eliminar) horarioListeners.remove(id);

                    // Añadir listeners a medicamentos nuevos
                    for (String id : actuales) {
                        if (!horarioListeners.containsKey(id)) {
                            ListenerRegistration lr = db.collection("usuarios")
                                    .document(userId)
                                    .collection("medicamentos")
                                    .document(id)
                                    .collection("horarios")
                                    .addSnapshotListener((horariosSnap, err) -> {
                                        if (err != null) {
                                            return;
                                        }
                                        cargarMedicamentos(userId);
                                    });
                            horarioListeners.put(id, lr);
                        }
                    }

                    cargarMedicamentos(userId);
                });
    }

    /**
     * Lee medicamentos y calcula próximo y pendientes consultando la subcolección "horarios" filtrada por fecha de hoy.
     * Se llama tanto desde listeners como a demanda.
     */
    private void cargarMedicamentos(String userId) {
        if (isTaskRunning.get()) return;
        isTaskRunning.set(true);

        long ahora = System.currentTimeMillis();
        proximoMedicamentoId = null;
        proximaHora24H = null;

        layoutBotonesAccion.setVisibility(View.GONE);
        layoutPendientesScroll.setVisibility(View.GONE);
        layoutListaPendientes.removeAllViews();

        db.collection("usuarios").document(userId).collection("medicamentos")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    final long[] tiempoMasCercano = {Long.MAX_VALUE};
                    final String[] proximoNombre = {null};
                    final String[] proximoTipo = {null};
                    List<Map<String, String>> pendientes = new ArrayList<>();
                    Set<String> tomasPendientesUnicas = new HashSet<>();
                    String fechaHoy = formatoFecha.format(new Date());

                    if (querySnapshot.isEmpty()) {
                        tvProximoMedicamento.setText("No hay medicamentos registrados");
                        isTaskRunning.set(false);
                        return;
                    }

                    final int total = querySnapshot.size();
                    final int[] procesados = {0};

                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        String nombre = doc.getString("nombre");
                        String tipo = doc.getString("tipo");
                        String medId = doc.getId();

                        // Consultar horarios sólo de hoy
                        db.collection("usuarios").document(userId)
                                .collection("medicamentos").document(medId)
                                .collection("horarios")
                                .whereEqualTo("fecha", fechaHoy)
                                .get()
                                .addOnSuccessListener(horariosSnap -> {
                                    for (QueryDocumentSnapshot hDoc : horariosSnap) {
                                        String hora = hDoc.getString("hora");
                                        String estado = hDoc.getString("estado");
                                        if (hora == null) continue;

                                        try {
                                            long tiempoHorario = obtenerTiempoHoy(hora);

                                            // Pendientes (Hora ya pasó y estado es pendiente)
                                            if ("pendiente".equalsIgnoreCase(estado) && tiempoHorario < ahora) {
                                                String clave = medId + "|" + hora;
                                                if (!tomasPendientesUnicas.contains(clave)) {
                                                    Map<String, String> pendiente = new HashMap<>();
                                                    pendiente.put("id", medId);
                                                    pendiente.put("nombre", nombre);
                                                    pendiente.put("tipo", tipo);
                                                    pendiente.put("hora24H", hora);
                                                    pendientes.add(pendiente);
                                                    tomasPendientesUnicas.add(clave);
                                                }
                                            }

                                            // Próximo (Hora no ha pasado y es la más cercana)
                                            if ("pendiente".equalsIgnoreCase(estado) && tiempoHorario >= ahora && tiempoHorario < tiempoMasCercano[0]) {
                                                tiempoMasCercano[0] = tiempoHorario;
                                                proximoMedicamentoId = medId;
                                                proximaHora24H = hora;
                                                proximoNombre[0] = nombre;
                                                proximoTipo[0] = tipo;
                                            }
                                        } catch (ParseException e) {
                                            e.printStackTrace();
                                        }
                                    }

                                    procesados[0]++;
                                    if (procesados[0] == total) {
                                        // actualizar UI cuando ya procesamos todos los medicamentos
                                        actualizarUI(proximoNombre[0], proximoTipo[0], pendientes);
                                        isTaskRunning.set(false);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    // contar aunque falle para no bloquear
                                    procesados[0]++;
                                    if (procesados[0] == total) {
                                        actualizarUI(proximoNombre[0], proximoTipo[0], pendientes);
                                        isTaskRunning.set(false);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al cargar medicamentos: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    isTaskRunning.set(false);
                });
    }

    private void actualizarUI(String proximoNombre, String proximoTipo, List<Map<String, String>> pendientes) {
        if (proximoNombre != null) {
            tvProximoMedicamento.setText("" + proximoNombre + " (" + proximoTipo + ") \n" + convertir24H_a_12H(proximaHora24H));
            layoutBotonesAccion.setVisibility(View.VISIBLE);
        } else if (!pendientes.isEmpty()) {
            tvProximoMedicamento.setText("Revisa tus tomas pendientes");
            layoutBotonesAccion.setVisibility(View.GONE);
        } else {
            tvProximoMedicamento.setText("No hay horarios próximos registrados");
            layoutBotonesAccion.setVisibility(View.GONE);
        }

        layoutListaPendientes.removeAllViews();
        if (!pendientes.isEmpty()) {
            layoutPendientesScroll.setVisibility(View.VISIBLE);
            for (Map<String, String> p : pendientes) {
                layoutListaPendientes.addView(crearTarjetaPendiente(p.get("id"), p.get("nombre"), p.get("tipo"), p.get("hora24H")));
            }
        } else {
            layoutPendientesScroll.setVisibility(View.GONE);
        }
    }

    private View crearTarjetaPendiente(String id, String nombre, String tipo, String hora24H) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.recuadro_blanco_moderno);
        card.setPadding(20, 20, 20, 20);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 20);
        card.setLayoutParams(params);

        TextView tvNombre = new TextView(this);
        tvNombre.setText(nombre + " (" + tipo + ")");
        tvNombre.setTextColor(ContextCompat.getColor(this, R.color.colorTituloTarjeta));
        tvNombre.setTypeface(null, Typeface.BOLD);
        card.addView(tvNombre);

        TextView tvHora = new TextView(this);
        tvHora.setText("Hora programada: " + convertir24H_a_12H(hora24H));
        tvHora.setTextColor(ContextCompat.getColor(this, R.color.colorRosaPrimario));
        card.addView(tvHora);

        card.setOnClickListener(v -> mostrarDialogoAccionPendiente(id, hora24H, nombre));
        return card;
    }

    private void mostrarDialogoAccionPendiente(String id, String hora24H, String nombre) {
        new AlertDialog.Builder(this)
                .setTitle("Medicamento pendiente: " + nombre)
                .setMessage("¿Qué deseas registrar para la toma de las " + convertir24H_a_12H(hora24H) + "?")
                .setPositiveButton("Tomada", (dialog, which) -> registrarAccionPendiente(id, hora24H, "tomado"))
                .setNegativeButton("Omitir", (dialog, which) -> registrarAccionPendiente(id, hora24H, "omitido"))
                .setNeutralButton("Cancelar", null)
                .show();
    }

    private void registrarAccionPendiente(String medId, String hora24H, String accion) {
        String fechaHoy = formatoFecha.format(new Date());
        db.collection("usuarios").document(userId)
                .collection("medicamentos").document(medId)
                .collection("horarios")
                .whereEqualTo("hora", hora24H)
                .whereEqualTo("fecha", fechaHoy)
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        doc.getReference().update("estado", accion, "horaTomaReal", new Date())
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(this, "Medicamento " + accion, Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        Toast.makeText(this, "No se encontró el horario", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private String convertir24H_a_12H(String hora24H) {
        try {
            Date d = horaFormato24H.parse(hora24H);
            return new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(d);
        } catch (Exception e) {
            return hora24H;
        }
    }

    private long obtenerTiempoHoy(String hora24H) throws ParseException {
        // Obtenemos la fecha y hora de hoy
        Calendar cal = Calendar.getInstance();
        // Parseamos la hora 24H
        Date date = horaFormato24H.parse(hora24H);
        Calendar h = Calendar.getInstance();
        h.setTime(date);

        // Combinamos la fecha de hoy con la hora programada
        cal.set(Calendar.HOUR_OF_DAY, h.get(Calendar.HOUR_OF_DAY));
        cal.set(Calendar.MINUTE, h.get(Calendar.MINUTE));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0); // Aseguramos que sea el inicio del segundo

        // Devolvemos el tiempo en milisegundos de la hora programada para hoy
        return cal.getTimeInMillis();
    }
}