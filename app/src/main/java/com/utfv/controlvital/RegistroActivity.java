package com.utfv.controlvital;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.content.Intent;
import android.util.Log;
import com.utfv.controlvital.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;

import java.util.HashMap;
import java.util.Map;

public class RegistroActivity extends AppCompatActivity {

    private static final String TAG = "RegistroActivity";

    EditText etNombre, etCorreo, etContrasena;
    Button btnRegistrar;
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);

        // inicia authentication y base
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etNombre = findViewById(R.id.etNombre);
        etCorreo = findViewById(R.id.etCorreo);
        etContrasena = findViewById(R.id.etContrasena);
        btnRegistrar = findViewById(R.id.btnRegistrar);

        // botón registrar
        btnRegistrar.setOnClickListener(v -> {
            String nombre = etNombre.getText().toString().trim();
            String correo = etCorreo.getText().toString().trim();
            String contrasena = etContrasena.getText().toString().trim();

            if (nombre.isEmpty() || correo.isEmpty() || contrasena.isEmpty()) {
                Toast.makeText(this, "Por favor, completa todos los campos.", Toast.LENGTH_LONG).show();
                return;
            }

            if (contrasena.length() < 6) {
                Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres.", Toast.LENGTH_LONG).show();
                return;
            }

            btnRegistrar.setEnabled(false);

            // registra usuario en firebase
            mAuth.createUserWithEmailAndPassword(correo, contrasena)
                    .addOnCompleteListener(task -> {
                        btnRegistrar.setEnabled(true);

                        // registro exitoso:
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                String userId = user.getUid();

                                Map<String, Object> usuario = new HashMap<>();
                                usuario.put("nombre", nombre);
                                usuario.put("correo", correo);
                                usuario.put("creado_en", System.currentTimeMillis());

                                // guarda en la base
                                db.collection("usuarios").document(userId)
                                        .set(usuario)
                                        .addOnSuccessListener(aVoid -> {
                                            // Alerta 3: Registro exitoso
                                            Toast.makeText(this, "Registro exitoso. ¡Bienvenido!", Toast.LENGTH_LONG).show();

                                            // Guarda el UID localmente
                                            getSharedPreferences("controlvital_prefs", MODE_PRIVATE)
                                                    .edit()
                                                    .putString("user_id", userId)
                                                    .apply();

                                            startActivity(new Intent(this, PantallaPrincipalActivity.class));
                                            finish();
                                        })
                                        .addOnFailureListener(e -> {
                                            Log.e(TAG, "Error Firestore: ", e);
                                            Toast.makeText(this, "Error al guardar perfil. Intenta de nuevo.", Toast.LENGTH_LONG).show();

                                            user.delete();
                                        });
                            }
                        } else {
                            String mensajeError = "Error en el registro: Utiliza una direccion de correo valida              ";
                            if (task.getException() instanceof FirebaseAuthUserCollisionException) {
                                mensajeError += "El correo electrónico ya está en uso.";
                            } else {
                                Log.e(TAG, "Error Auth: ", task.getException());
                                mensajeError += task.getException().getMessage();
                            }
                            Toast.makeText(this, mensajeError, Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }
}