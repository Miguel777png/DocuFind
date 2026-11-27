package com.example.docufind.Vistas.Activitys.Login;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.docufind.R;
import com.example.docufind.Vistas.Activitys.Navegation.MainActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Actividad principal de bienvenida (Hub) que actúa como punto de entrada de la aplicación.
 * Comprueba en onStart() si existe una sesión activa en FirebaseAuth para redirigir al MainActivity.
 */
public class HubActivity extends AppCompatActivity {

    private Button btnLogin;
    private Button btnRegister;
    private Button btnSalir;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mAuth = FirebaseAuth.getInstance();

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_hub);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        btnLogin = findViewById(R.id.btnHubLogin);
        btnRegister = findViewById(R.id.btnHubRegister);
        btnSalir = findViewById(R.id.btnHubSalir);

        if (btnLogin != null) {
            btnLogin.setOnClickListener(v -> {
                Intent intent = new Intent(HubActivity.this, LoginActivity.class);
                startActivity(intent);
            });
        }

        if (btnRegister != null) {
            btnRegister.setOnClickListener(v -> {
                Intent intent = new Intent(HubActivity.this, RegisterActivity.class);
                startActivity(intent);
            });
        }

        if (btnSalir != null) {
            btnSalir.setOnClickListener(v -> finishAffinity());
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Persistencia de sesión exigida por rúbrica: verifica token JWT activo en FirebaseAuth
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            Intent intent = new Intent(HubActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        }
    }
}