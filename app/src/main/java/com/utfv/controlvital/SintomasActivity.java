package com.utfv.controlvital;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import android.content.Intent;
import com.utfv.controlvital.R;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class SintomasActivity extends AppCompatActivity {

    private Spinner spinnerMedicamentos;
    private EditText etSintomas;
    private Button btnGuardarSintomas; // Eliminado btnHistorial
    private BottomNavigationView bottomNavigationView; // Nuevo

    private FirebaseFirestore db;
    private ArrayList<String> listaMedicamentos;
    private ArrayAdapter<String> adapterMedicamentos;

    // Constante para el hint del spinner
    private static final String SPINNER_HINT = "Medicamento";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sintomas);

        db = FirebaseFirestore.getInstance();

        spinnerMedicamentos = findViewById(R.id.spinnerMedicamentos);
        etSintomas = findViewById(R.id.etSintomas);
        btnGuardarSintomas = findViewById(R.id.btnGuardarSintomas);
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        listaMedicamentos = new ArrayList<>();
        listaMedicamentos.add(SPINNER_HINT);

        adapterMedicamentos = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, listaMedicamentos);
        adapterMedicamentos.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMedicamentos.setAdapter(adapterMedicamentos);

        cargarMedicamentos();

        btnGuardarSintomas.setOnClickListener(v -> guardarSintoma());

        configurarBottomNavigation();
    }

    private void configurarBottomNavigation() {
        bottomNavigationView.setSelectedItemId(R.id.nav_sintomas);

        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_sintomas) {
                startActivity(new Intent(this, HistorialSintomasActivity.class));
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


    private void cargarMedicamentos() {
        String userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE).getString("user_id", null);
        if (userId == null) return;

        db.collection("usuarios")
                .document(userId)
                .collection("medicamentos")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (listaMedicamentos.size() > 0) {
                        listaMedicamentos.subList(1, listaMedicamentos.size()).clear();
                    }

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String nombreMed = doc.getString("nombre");
                        if (nombreMed != null) {
                            listaMedicamentos.add(nombreMed);
                        }
                    }

                    adapterMedicamentos.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al cargar medicamentos: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void guardarSintoma() {
        String userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE).getString("user_id", null);
        if (userId == null) {
            Toast.makeText(this, "Debes iniciar sesión", Toast.LENGTH_SHORT).show();
            return;
        }

        String medicamentoSeleccionado = spinnerMedicamentos.getSelectedItem() != null ?
                spinnerMedicamentos.getSelectedItem().toString() : "Ninguno";

        if (medicamentoSeleccionado.equals(SPINNER_HINT) || medicamentoSeleccionado.equals("No hay medicamentos registrados")) {
            medicamentoSeleccionado = "";
        }


        String descripcionSintomas = etSintomas.getText().toString().trim();

        if (descripcionSintomas.isEmpty()) {
            Toast.makeText(this, "Escribe al menos un síntoma", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> sintomas = new HashMap<>();
        sintomas.put("medicamento", medicamentoSeleccionado);
        sintomas.put("descripcion", descripcionSintomas);
        sintomas.put("timestamp", System.currentTimeMillis());

        db.collection("usuarios")
                .document(userId)
                .collection("sintomas")
                .add(sintomas)
                .addOnSuccessListener(docRef -> {
                    Toast.makeText(this, "Síntomas guardados", Toast.LENGTH_SHORT).show();
                    // Redirigir al historial después de guardar
                    Intent intent = new Intent(this, HistorialSintomasActivity.class);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}