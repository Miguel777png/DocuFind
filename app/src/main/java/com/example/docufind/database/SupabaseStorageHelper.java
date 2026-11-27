package com.example.docufind.database;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;

public class SupabaseStorageHelper {

    // Reemplaza estos dos valores con los de tu proyecto en Supabase
    private static final String SUPABASE_URL = "https://gnbllebtwotwpbiswrtv.supabase.co";
    private static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImduYmxsZWJ0d290d3BiaXN3cnR2Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTU3OTk5NTQsImV4cCI6MjExMTM3NTk1NH0.1-DBIZkxUzk9tOSmJn6WdKDNViTrXh0L-Uzrs_MLXZA";
    private static final String BUCKET_NAME = "docufind";

    /**
     * Sube un archivo físico (JPG o PDF) a Supabase Storage mediante HTTP POST.
     * Debe ejecutarse siempre dentro de un hilo secundario (ExecutorService).
     *
     * @param archivoLocal Archivo físico ubicado en almacenamiento interno.
     * @param nombreEnNube Nombre único con extensión para guardar en el bucket.
     * @return URL pública HTTPS del archivo subido, o null si ocurre un error.
     */
    public static String subirArchivo(File archivoLocal, String nombreEnNube) {
        if (archivoLocal == null || !archivoLocal.exists()) return null;

        HttpURLConnection conn = null;
        try {
            // Endpoint REST de Supabase Storage
            String endpoint = SUPABASE_URL + "/storage/v1/object/" + BUCKET_NAME + "/" + nombreEnNube;
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);

            // Detectar tipo MIME (image/jpeg o application/pdf)
            String mimeType = URLConnection.guessContentTypeFromName(archivoLocal.getName());
            if (mimeType == null) {
                mimeType = nombreEnNube.endsWith(".pdf") ? "application/pdf" : "image/jpeg";
            }

            // Cabeceras requeridas por Supabase Storage API
            conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
            conn.setRequestProperty("Content-Type", mimeType);
            conn.setRequestProperty("x-upsert", "true");

            // Escribir bytes del archivo en el cuerpo de la petición
            try (FileInputStream fis = new FileInputStream(archivoLocal);
                 DataOutputStream dos = new DataOutputStream(conn.getOutputStream())) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    dos.write(buffer, 0, bytesRead);
                }
                dos.flush();
            }

            int responseCode = conn.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                // Retorna la URL pública HTTPS lista para guardarse en Firebase Realtime Database
                return SUPABASE_URL + "/storage/v1/object/public/" + BUCKET_NAME + "/" + nombreEnNube;
            } else {
                return null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}