package com.utfv.controlvital;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.content.Intent;
import android.view.View;
import com.utfv.controlvital.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class PerfilActivity extends AppCompatActivity {

    private EditText etNombreUsuario, etCorreoElectronico;
    private Button btnGuardarPerfil, btnCerrarSesion, btnEditar;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String userId;

    // Variables para almacenar los valores iniciales
    private String nombreOriginal;
    private String correoOriginal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etNombreUsuario = findViewById(R.id.etNombreUsuario);
        etCorreoElectronico = findViewById(R.id.etCorreoElectronico);
        btnGuardarPerfil = findViewById(R.id.btnGuardarPerfil);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnEditar = findViewById(R.id.btnEditar);

        // Obtener el ID del usuario
        userId = getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                .getString("user_id", null);

        if (userId == null || mAuth.getCurrentUser() == null) {
            cerrarSesion();
            return;
        }

        cargarDatosUsuario();

        // 2. Listeners
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());
        btnGuardarPerfil.setOnClickListener(v -> guardarCambios());
        btnEditar.setOnClickListener(v -> toggleModoEdicion());
    }

    /**
     * Alterna la visibilidad y el estado de los campos de edición.
     */
    private void toggleModoEdicion() {
        boolean esEditable = etNombreUsuario.isEnabled();

        // El nuevo estado será el opuesto al actual
        boolean nuevoEstado = !esEditable;

        etNombreUsuario.setEnabled(nuevoEstado);
        etCorreoElectronico.setEnabled(nuevoEstado);

        if (nuevoEstado) {
            btnEditar.setText("Cancelar");
            btnGuardarPerfil.setVisibility(View.VISIBLE);
            Toast.makeText(this, "Modo edición activado", Toast.LENGTH_SHORT).show();
        } else {
            btnEditar.setText("Editar");
            btnGuardarPerfil.setVisibility(View.GONE);
            Toast.makeText(this, "Modo edición desactivado", Toast.LENGTH_SHORT).show();
            // Si cancela, restaurar valores originales
            etNombreUsuario.setText(nombreOriginal);
            etCorreoElectronico.setText(correoOriginal);
        }
    }


    private void cargarDatosUsuario() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            // Cargar correo directamente de Firebase Auth (si existe)
            correoOriginal = user.getEmail();
            etCorreoElectronico.setText(correoOriginal);
        }

        // Cargar nombre de Firestore
        db.collection("usuarios").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        nombreOriginal = documentSnapshot.getString("nombre");
                        if (nombreOriginal != null) {
                            etNombreUsuario.setText(nombreOriginal);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al cargar datos", Toast.LENGTH_SHORT).show();
                });
    }

    private void guardarCambios() {
        String nuevoNombre = etNombreUsuario.getText().toString().trim();
        String nuevoCorreo = etCorreoElectronico.getText().toString().trim();

        if (nuevoNombre.isEmpty() || nuevoCorreo.isEmpty()) {
            Toast.makeText(this, "Nombre y correo no pueden estar vacíos.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean nombreCambiado = !nuevoNombre.equals(nombreOriginal);
        boolean correoCambiado = !nuevoCorreo.equals(correoOriginal);

        if (!nombreCambiado && !correoCambiado) {
            Toast.makeText(this, "No hay cambios para guardar.", Toast.LENGTH_SHORT).show();
            toggleModoEdicion();
            return;
        }

        // 1. Actualizar Nombre en Firestore
        if (nombreCambiado) {
            db.collection("usuarios").document(userId)
                    .update("nombre", nuevoNombre)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(PerfilActivity.this, "Nombre actualizado.", Toast.LENGTH_SHORT).show();
                        nombreOriginal = nuevoNombre;
                        // Si solo cambió el nombre, desactivar edición aquí
                        if (!correoCambiado) toggleModoEdicion();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(PerfilActivity.this, "Error al actualizar nombre.", Toast.LENGTH_SHORT).show();
                    });
        }

        if (correoCambiado) {
            FirebaseUser user = mAuth.getCurrentUser();
            if (user != null) {

                user.verifyBeforeUpdateEmail(nuevoCorreo)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(PerfilActivity.this, "Correo actualizado", Toast.LENGTH_LONG).show();
                                correoOriginal = nuevoCorreo;
                                toggleModoEdicion();
                            } else {
                                Toast.makeText(PerfilActivity.this, "Error al actualizar correo. Intente más tarde.", Toast.LENGTH_LONG).show();
                            }
                        });
            }
        }
    }

    private void cerrarSesion() {
        mAuth.signOut();

        getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                .edit()
                .remove("user_id")
                .apply();

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}