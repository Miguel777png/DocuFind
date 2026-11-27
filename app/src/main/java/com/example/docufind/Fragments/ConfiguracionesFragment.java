package com.example.docufind.Fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.docufind.R;
import com.example.docufind.Vistas.Activitys.Login.HubActivity;
import com.google.firebase.auth.FirebaseAuth;

/**
 * Fragmento de configuraciones de usuario que gestiona el cierre de sesión seguro
 * limpiando tanto el token de FirebaseAuth como la sesión local en SharedPreferences.
 */
public class ConfiguracionesFragment extends Fragment {

    private Button btnCerrarSesion;

    public ConfiguracionesFragment() {
        // Constructor público vacío requerido
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_configuraciones, container, false);

        // Asegúrate de que tu botón en fragment_configuraciones.xml tenga este ID (o ajusta el ID aquí)
        btnCerrarSesion = view.findViewById(R.id.btnCerrarSesion);

        if (btnCerrarSesion != null) {
            btnCerrarSesion.setOnClickListener(v -> cerrarSesion());
        }

        return view;
    }

    private void cerrarSesion() {
        // 1. Cerrar sesión en Firebase Authentication
        FirebaseAuth.getInstance().signOut();

        // 2. Limpiar sesión local en SharedPreferences
        if (getActivity() != null) {
            SharedPreferences prefs = getActivity().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
            prefs.edit().clear().apply();

            Toast.makeText(getContext(), "Sesión cerrada correctamente", Toast.LENGTH_SHORT).show();

            // 3. Redirigir a HubActivity limpiando el historial de navegación
            Intent intent = new Intent(getActivity(), HubActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            getActivity().finish();
        }
    }
}