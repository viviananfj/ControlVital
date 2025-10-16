package com.utfv.controlvital;

import androidx.appcompat.app.AppCompatActivity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import com.utfv.controlvital.R;


import com.google.android.material.bottomnavigation.BottomNavigationView;

public class CompartirAppActivity extends AppCompatActivity {

    Button btnMessenger, btnWhatsapp, btnSms, btnCopiar;
    BottomNavigationView bottomNavigationView; // Nuevo

    // Aquí cambiarás tu link real (asegúrate de que el enlace sea válido)
    //String linkApp = "https://mipagina.com/controlvital.apk";
    String mensajeCompartir = "¡Hola! Te recomiendo ControlVital, una app para ayudarte a gestionar tus medicamentos y síntomas. Descárgala en Play Store ";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_compartir_app);

        // Referencias
        btnMessenger = findViewById(R.id.btnMessenger);
        btnWhatsapp = findViewById(R.id.btnWhatsapp);
        btnSms = findViewById(R.id.btnSms);
        btnCopiar = findViewById(R.id.btnCopiar);
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        // Compartir en Messenger
        btnMessenger.setOnClickListener(v -> compartirGeneral("com.facebook.orca"));

        // Compartir en WhatsApp
        btnWhatsapp.setOnClickListener(v -> compartirGeneral("com.whatsapp"));

        // Compartir por SMS
        btnSms.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse("sms:"));
            intent.putExtra("sms_body", mensajeCompartir );
            startActivity(intent);
        });

        // Copiar link al portapapeles
        btnCopiar.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Link App", null);
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "Link copiado al portapapeles", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Error al copiar el link", Toast.LENGTH_SHORT).show();
            }
        });

        // Configurar el Bottom Navigation
        configurarBottomNavigation();
    }


    private void compartirGeneral(String packageName) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, mensajeCompartir );
        intent.setPackage(packageName);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "La aplicación no está instalada o no se pudo abrir.", Toast.LENGTH_SHORT).show();

            // Opcional: Abrir el selector general si la app específica falla
            Intent chooser = Intent.createChooser(intent, "Compartir ControlVital a través de:");
            startActivity(chooser);
        }
    }

    private void configurarBottomNavigation() {
        // Seleccionamos el ítem actual (Compartir)
        bottomNavigationView.setSelectedItemId(R.id.nav_compartir);

        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            // Aquí debes asegurarte de que las Activities existan
            if (itemId == R.id.nav_compartir) {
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
            } else if (itemId == R.id.nav_sintomas) {
                startActivity(new Intent(this, HistorialSintomasActivity.class));
                finish();
                return true;
            }
            return false;
        });
    }
}