package com.utfv.controlvital;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;
import androidx.core.content.ContextCompat;
import android.content.Intent;
import android.view.View;
import android.graphics.Typeface;
import com.utfv.controlvital.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class HistorialSintomasActivity extends AppCompatActivity {

    LinearLayout layoutHistorial;
    FirebaseFirestore db;
    String userId;
    ArrayList<String> listaMedicamentos = new ArrayList<>();
    Button btnOrdenar;
    BottomNavigationView bottomNavigationView;

    Query.Direction currentDirection = Query.Direction.DESCENDING;
    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historial_sintomas);

        layoutHistorial = findViewById(R.id.layoutHistorial);
        btnOrdenar = findViewById(R.id.btnOrdenar);
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        db = FirebaseFirestore.getInstance();

        userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                .getString("user_id", null);

        if (userId == null) {
            Toast.makeText(this, "Debes iniciar sesión", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // 1. Configurar el botón "Agregar Síntoma"
        Button btnAgregarSintoma = findViewById(R.id.btnAgregarSintoma);
        btnAgregarSintoma.setOnClickListener(v -> {
            // Asume que SintomasActivity es la pantalla de registro
            startActivity(new Intent(HistorialSintomasActivity.this, SintomasActivity.class));
        });

        // 2. Configurar el listener del botón ordenar
        btnOrdenar.setOnClickListener(v -> toggleOrden());
        // Establece el texto inicial del botón
        btnOrdenar.setText("Orden: Más Reciente");

        // 3. Configurar el Bottom Navigation
        configurarBottomNavigation();

        // Cargar datos
        cargarMedicamentos();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recargar la lista si el usuario regresa de agregar/editar un síntoma
        if (userId != null) {
            cargarMedicamentos();
        }
    }

    private void configurarBottomNavigation() {
        bottomNavigationView.setSelectedItemId(R.id.nav_sintomas);

        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_sintomas) {
                return true;
            } else if (itemId == R.id.nav_home) {
                startActivity(new Intent(this, PantallaPrincipalActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_calendario) {
                startActivity(new Intent(this, CalendarioActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_medicamento) {
                startActivity(new Intent(this, ListaMedicamentosActivity.class));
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

    /**
     * Alterna la dirección de ordenamiento y actualiza la lista.
     */
    private void toggleOrden() {
        if (currentDirection == Query.Direction.DESCENDING) {
            currentDirection = Query.Direction.ASCENDING;
            btnOrdenar.setText("Orden: Más Antiguo");
        } else {
            currentDirection = Query.Direction.DESCENDING;
            btnOrdenar.setText("Orden: Más Reciente");
        }
        // Recarga los síntomas con el nuevo criterio de orden
        cargarSintomas();
    }

    private void cargarMedicamentos() {
        db.collection("usuarios")
                .document(userId)
                .collection("medicamentos")
                .get()
                .addOnSuccessListener(query -> {
                    listaMedicamentos.clear();
                    for (QueryDocumentSnapshot doc : query) {
                        String nombre = doc.getString("nombre");
                        if (nombre != null) listaMedicamentos.add(nombre);
                    }
                    cargarSintomas();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al cargar medicamentos", Toast.LENGTH_SHORT).show()
                );
    }

    private void cargarSintomas() {
        db.collection("usuarios")
                .document(userId)
                .collection("sintomas")
                // Utiliza la dirección de ordenamiento actual (currentDirection)
                .orderBy("timestamp", currentDirection)
                .get()
                .addOnSuccessListener(query -> {
                    layoutHistorial.removeAllViews();

                    if (query.isEmpty()) {
                        TextView tv = new TextView(this);
                        tv.setText("No hay síntomas registrados.");
                        // Asegúrate de que el color exista en res/values/colors.xml
                        tv.setTextColor(ContextCompat.getColor(this, R.color.colorGrisOscuroTexto));
                        tv.setTextSize(16f);
                        tv.setGravity(Gravity.CENTER_HORIZONTAL);
                        tv.setPadding(0, 50, 0, 0);
                        layoutHistorial.addView(tv);
                        return;
                    }


                    for (QueryDocumentSnapshot doc : query) {
                        String id = doc.getId();
                        String medicamento = doc.getString("medicamento");
                        String descripcion = doc.getString("descripcion");
                        Long timestamp = doc.getLong("timestamp");

                        String fecha = timestamp != null ? sdf.format(new Date(timestamp)) : "Sin fecha";

                        layoutHistorial.addView(crearTarjetaSintoma(id, fecha, medicamento, descripcion));
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al cargar síntomas", Toast.LENGTH_SHORT).show()
                );
    }

    /**
     * Crea una tarjeta con diseño moderno para cada registro de síntoma.
     */
    private View crearTarjetaSintoma(String id, String fecha, String medicamento, String descripcion) {
        LinearLayout cardLayout = new LinearLayout(this);
        cardLayout.setOrientation(LinearLayout.VERTICAL);

        // Usar el drawable blanco moderno (asegúrate de que exista)
        cardLayout.setBackgroundResource(R.drawable.recuadro_blanco_moderno);
        cardLayout.setPadding(20, 20, 20, 20);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 16);
        cardLayout.setLayoutParams(params);

        // Fecha y Hora (Título)
        TextView tvFecha = new TextView(this);
        // Asegúrate de que el color exista en res/values/colors.xml
        tvFecha.setText("📅 " + fecha);
        tvFecha.setTextColor(ContextCompat.getColor(this, R.color.colorRosaPrimario));
        tvFecha.setTextSize(16f);
        tvFecha.setTypeface(null, Typeface.BOLD);
        tvFecha.setPadding(0, 0, 0, 8);

        // Medicamento
        TextView tvMedicamento = new TextView(this);
        tvMedicamento.setText("💊 Medicamento: " + (medicamento != null ? medicamento : "No registrado"));
        tvMedicamento.setTextColor(ContextCompat.getColor(this, R.color.colorGrisOscuroTexto));
        tvMedicamento.setTextSize(14f);
        tvMedicamento.setPadding(0, 0, 0, 4);

        // Descripción
        TextView tvDescripcion = new TextView(this);
        tvDescripcion.setText("📝 Síntoma: " + (descripcion != null ? descripcion : "Sin descripción"));
        tvDescripcion.setTextColor(ContextCompat.getColor(this, R.color.colorDetalleTarjeta));
        tvDescripcion.setTextSize(14f);

        cardLayout.addView(tvFecha);
        cardLayout.addView(tvMedicamento);
        cardLayout.addView(tvDescripcion);

        // Acción de clic para editar/eliminar
        cardLayout.setOnClickListener(v -> mostrarDialogoOpciones(id, medicamento, descripcion));

        return cardLayout;
    }


    private void mostrarDialogoOpciones(String id, String medicamentoActual, String descripcionActual) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Opciones del síntoma");
        builder.setItems(new CharSequence[]{"Editar", "Eliminar", "Cancelar"}, (dialog, which) -> {
            switch (which) {
                case 0:
                    mostrarDialogoEditar(id, medicamentoActual, descripcionActual);
                    break;
                case 1:
                    eliminarSintoma(id);
                    break;
                default:
                    dialog.dismiss();
                    break;
            }
        });
        builder.show();
    }

    private void mostrarDialogoEditar(String id, String medicamentoActual, String descripcionActual) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 30, 40, 10);

        Spinner spinnerMedicamentos = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, listaMedicamentos);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMedicamentos.setAdapter(adapter);

        if (medicamentoActual != null && listaMedicamentos.contains(medicamentoActual)) {
            spinnerMedicamentos.setSelection(listaMedicamentos.indexOf(medicamentoActual));
        }

        EditText etDescripcion = new EditText(this);
        etDescripcion.setHint("Descripción del síntoma");
        etDescripcion.setText(descripcionActual);

        layout.addView(spinnerMedicamentos);
        layout.addView(etDescripcion);

        new AlertDialog.Builder(this)
                .setTitle("Editar síntoma")
                .setView(layout)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String nuevoMedicamento = spinnerMedicamentos.getSelectedItem() != null ? spinnerMedicamentos.getSelectedItem().toString() : "";
                    String nuevaDescripcion = etDescripcion.getText().toString().trim();

                    if (nuevaDescripcion.isEmpty()) {
                        Toast.makeText(this, "Agrega una descripción", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (nuevoMedicamento.isEmpty() && !listaMedicamentos.isEmpty()) {
                        nuevoMedicamento = listaMedicamentos.get(0);
                    }


                    actualizarSintoma(id, nuevoMedicamento, nuevaDescripcion);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void actualizarSintoma(String id, String medicamento, String descripcion) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("medicamento", medicamento);
        datos.put("descripcion", descripcion);
        datos.put("timestamp", System.currentTimeMillis());

        db.collection("usuarios")
                .document(userId)
                .collection("sintomas")
                .document(id)
                .update(datos)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Síntoma actualizado", Toast.LENGTH_SHORT).show();
                    cargarSintomas();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al actualizar", Toast.LENGTH_SHORT).show()
                );
    }

    private void eliminarSintoma(String id) {
        db.collection("usuarios")
                .document(userId)
                .collection("sintomas")
                .document(id)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Síntoma eliminado", Toast.LENGTH_SHORT).show();
                    cargarSintomas();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al eliminar", Toast.LENGTH_SHORT).show()
                );
    }

}