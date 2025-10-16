package com.utfv.controlvital;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Button;
import android.view.View;
import com.utfv.controlvital.R;

public class MainActivity extends AppCompatActivity {

    Button btnRegistrarse, btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnRegistrarse = findViewById(R.id.btnRegistrarse);
        btnLogin = findViewById(R.id.btnLogin);

        //obtener el id de ultimo usuario que uso la app
        SharedPreferences prefs = getSharedPreferences("controlvital_prefs", MODE_PRIVATE);
        String userId = prefs.getString("user_id", null);

        if (userId != null) {
            // si hay sesión activa redirigir a la pantalla principal
            startActivity(new Intent(this, PantallaPrincipalActivity.class));
            finish();
            return;
        }

        // si no hay sesion
        btnRegistrarse.setVisibility(View.VISIBLE);
        btnLogin.setVisibility(View.VISIBLE);

        btnRegistrarse.setOnClickListener(v -> {
            Intent intent = new Intent(this, RegistroActivity.class);
            startActivity(intent);
        });

        btnLogin.setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
        });
    }
}