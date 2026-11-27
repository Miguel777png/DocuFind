package com.example.docufind.Vistas.Activitys.Login;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.docufind.R;
import com.example.docufind.database.DocuFindContract;
import com.example.docufind.database.DocuFindDbHelper;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText editNombreUsuario, editCorreo, editPassword;
    private AppCompatButton btnRegistrarse, btnIrLogin;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        );

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        editNombreUsuario = findViewById(R.id.editTextText);
        editCorreo = findViewById(R.id.editTextText2);
        editPassword = findViewById(R.id.editTextText3);
        btnRegistrarse = findViewById(R.id.button2);
        btnIrLogin = findViewById(R.id.button);

        btnRegistrarse.setOnClickListener(v -> registrarNuevoUsuario());
        btnIrLogin.setOnClickListener(v -> finish());
    }

    /**
     * Valida el formulario, crea el usuario en Firebase Authentication, registra su nodo
     * en Realtime Database y sincroniza una copia sin contraseña en SQLite.
     */
    private void registrarNuevoUsuario() {
        String nombre = editNombreUsuario.getText().toString().trim();
        String correo = editCorreo.getText().toString().trim();
        String password = editPassword.getText().toString().trim();

        if (nombre.isEmpty() || correo.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Por favor, completa todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!correo.matches("^[a-zA-Z0-9._%+-]+@gmail\\.com$")) {
            Toast.makeText(this, "Error: El correo debe tener formato @gmail.com", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show();
            return;
        }

        btnRegistrarse.setEnabled(false);

        // 1. Registro seguro en Firebase Authentication
        mAuth.createUserWithEmailAndPassword(correo, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            // Asignar displayName al perfil de FirebaseAuth
                            UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                    .setDisplayName(nombre)
                                    .build();
                            user.updateProfile(profileUpdates);

                            // 2. Guardar nodo de usuario en Firebase Realtime Database
                            Map<String, Object> datosUsuario = new HashMap<>();
                            datosUsuario.put("uid", user.getUid());
                            datosUsuario.put("nombre", nombre);
                            datosUsuario.put("correo", correo);
                            datosUsuario.put("estado", 1);
                            datosUsuario.put("rol", 2);

                            mDatabase.child("usuarios").child(user.getUid()).setValue(datosUsuario);

                            // 3. Sincronizar perfil en SQLite local (sin contraseña) en segundo plano
                            guardarUsuarioEnSQLiteLocal(nombre, correo);
                        }
                    } else {
                        btnRegistrarse.setEnabled(true);
                        String errorMsg = (task.getException() != null)
                                ? task.getException().getMessage()
                                : "Error al registrar en Firebase";
                        Toast.makeText(RegisterActivity.this, "Fallo: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void guardarUsuarioEnSQLiteLocal(String nombre, String correo) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            DocuFindDbHelper dbHelper = new DocuFindDbHelper(RegisterActivity.this);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            ContentValues values = new ContentValues();
            values.put(DocuFindContract.TablaUsuarios.COLUMN_NAME, nombre);
            values.put(DocuFindContract.TablaUsuarios.COLUMN_MAIL, correo);
            values.put(DocuFindContract.TablaUsuarios.COLUMN_PASSWORD, "FIREBASE_MANAGED");
            values.put(DocuFindContract.TablaUsuarios.COLUMN_STATE, 1);
            values.put(DocuFindContract.TablaUsuarios.COLUMN_ROLE, 2);

            db.insert(DocuFindContract.TablaUsuarios.TABLE_NAME, null, values);
            db.close();

            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                // Cerramos sesión automática tras registro para que inicie sesión explícitamente,
                // o puedes navegar directo a MainActivity si prefieres autologin.
                mAuth.signOut();
                Toast.makeText(RegisterActivity.this, "¡Cuenta creada con éxito!", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}