package com.example.docufind.Vistas.Activitys.Login;

import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.docufind.R;
import com.example.docufind.Vistas.Activitys.Navegation.MainActivity;
import com.example.docufind.database.DocuFindContract;
import com.example.docufind.database.DocuFindDbHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    private EditText editgetMail, editgetPassword;
    private AppCompatButton btnLogin, btnredirectReg;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        );

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();

        editgetMail = findViewById(R.id.editgetMail);
        editgetPassword = findViewById(R.id.editgetPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnredirectReg = findViewById(R.id.btnredirectReg);

        btnLogin.setOnClickListener(v -> procesarLogin());

        btnredirectReg.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });
    }

    /**
     * Autentica las credenciales mediante FirebaseAuth y sincroniza la sesión local en SQLite.
     */
    private void procesarLogin() {
        String correo = editgetMail.getText().toString().trim();
        String password = editgetPassword.getText().toString().trim();

        if (correo.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "¡Error! Los campos no pueden estar vacíos", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!correo.matches("^[a-zA-Z0-9._%+-]+@gmail\\.com$")) {
            Toast.makeText(this, "Error: El correo no cumple con el formato requerido", Toast.LENGTH_SHORT).show();
            return;
        }

        btnLogin.setEnabled(false);

        // 1. Autenticación en Firebase Authentication
        mAuth.signInWithEmailAndPassword(correo, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser firebaseUser = mAuth.getCurrentUser();
                    if (firebaseUser != null) {
                        sincronizarSesionLocal(firebaseUser);
                    }
                })
                .addOnFailureListener(e -> {
                    btnLogin.setEnabled(true);
                    Toast.makeText(LoginActivity.this, "¡Error! Credenciales inválidas: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Obtiene o crea el registro local del usuario en SQLite para mantener integridad referencial
     * en publicaciones locales y guarda los datos en SharedPreferences.
     */
    private void sincronizarSesionLocal(FirebaseUser firebaseUser) {
        String correo = firebaseUser.getEmail();
        String nombreFirebase = (firebaseUser.getDisplayName() != null && !firebaseUser.getDisplayName().isEmpty())
                ? firebaseUser.getDisplayName()
                : (correo != null ? correo.split("@")[0] : "Usuario");

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            DocuFindDbHelper dbHelper = new DocuFindDbHelper(LoginActivity.this);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            int localUserId = -1;
            String nombreLocal = nombreFirebase;

            Cursor cursor = db.query(
                    DocuFindContract.TablaUsuarios.TABLE_NAME,
                    new String[]{DocuFindContract.TablaUsuarios.COLUMN_ID, DocuFindContract.TablaUsuarios.COLUMN_NAME},
                    DocuFindContract.TablaUsuarios.COLUMN_MAIL + " = ?",
                    new String[]{correo},
                    null, null, null
            );

            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    localUserId = cursor.getInt(0);
                    nombreLocal = cursor.getString(1);
                }
                cursor.close();
            }

            // Si el usuario existe en Firebase pero aún no en este dispositivo, lo creamos en SQLite
            if (localUserId == -1) {
                ContentValues values = new ContentValues();
                values.put(DocuFindContract.TablaUsuarios.COLUMN_NAME, nombreFirebase);
                values.put(DocuFindContract.TablaUsuarios.COLUMN_MAIL, correo);
                values.put(DocuFindContract.TablaUsuarios.COLUMN_PASSWORD, "FIREBASE_MANAGED");
                values.put(DocuFindContract.TablaUsuarios.COLUMN_STATE, 1);
                values.put(DocuFindContract.TablaUsuarios.COLUMN_ROLE, 2);

                long insertedId = db.insert(DocuFindContract.TablaUsuarios.TABLE_NAME, null, values);
                localUserId = (int) insertedId;
            }
            db.close();

            final int finalUserId = localUserId;
            final String finalNombre = nombreLocal;

            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;

                SharedPreferences preferences = getSharedPreferences("UserSession", MODE_PRIVATE);
                SharedPreferences.Editor editor = preferences.edit();
                editor.putBoolean("isLoggedIn", true);
                editor.putInt("loggedUserId", finalUserId);
                editor.putString("firebaseUid", firebaseUser.getUid());
                editor.putString("loggedUserName", finalNombre);
                editor.apply();

                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            });
        });
    }
}