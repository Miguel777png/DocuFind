package com.example.docufind.Adaptadores;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.docufind.Modelos.Publicacion;
import com.example.docufind.R;

import java.io.File;
import java.util.List;

/**
 * Adaptador para el {@link RecyclerView} encargado de gestionar y renderizar la lista de publicaciones.
 * Soporta rutas locales (SQLite/FileProvider) y enlaces HTTPS remotos (Supabase Storage / Firebase).
 */
public class PublicacionAdapter extends RecyclerView.Adapter<PublicacionAdapter.PublicacionViewHolder> {

    private final List<Publicacion> listaPublicaciones;
    private final Context context;
    private final boolean esVistaPropia;
    private final OnPublicacionListener listener;

    public interface OnPublicacionListener {
        void onEditar(Publicacion publicacion);
        void onEliminar(Publicacion publicacion);
    }

    public PublicacionAdapter(List<Publicacion> listaPublicaciones, Context context, boolean esVistaPropia, OnPublicacionListener listener) {
        this.listaPublicaciones = listaPublicaciones;
        this.context = context;
        this.esVistaPropia = esVistaPropia;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PublicacionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_publicacion, parent, false);
        return new PublicacionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PublicacionViewHolder holder, int position) {
        Publicacion pub = listaPublicaciones.get(position);

        holder.textAutor.setText(pub.getNombreUsuario());
        holder.textMensaje.setText(pub.getMensaje());
        holder.textDocNombre.setText(pub.getNombreDocumento());

        String ruta = pub.getRutaDocumento();
        if (ruta != null && !ruta.isEmpty()) {
            String rutaLower = ruta.toLowerCase();
            // Limpiar posibles parámetros de consulta en URLs para evaluar la extensión
            String rutaSinQuery = rutaLower.contains("?") ? rutaLower.substring(0, rutaLower.indexOf("?")) : rutaLower;
            boolean esUrlRemota = rutaLower.startsWith("http://") || rutaLower.startsWith("https://");

            if (rutaSinQuery.endsWith(".pdf")) {
                holder.layoutDocContainer.setVisibility(View.VISIBLE);
                if (holder.imgFotoFull != null) holder.imgFotoFull.setVisibility(View.GONE);

                if (holder.imgDocPreview != null) {
                    holder.imgDocPreview.setImageResource(android.R.drawable.ic_menu_agenda);
                    holder.imgDocPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
                }
            } else if (rutaSinQuery.endsWith(".jpg") || rutaSinQuery.endsWith(".jpeg") || rutaSinQuery.endsWith(".png") || rutaSinQuery.endsWith(".webp")) {
                holder.layoutDocContainer.setVisibility(View.GONE);

                if (holder.imgFotoFull != null) {
                    if (esUrlRemota) {
                        // Carga asíncrona desde URL HTTPS (Supabase Storage)
                        holder.imgFotoFull.setVisibility(View.VISIBLE);
                        Glide.with(context)
                                .load(ruta)
                                .into(holder.imgFotoFull);
                    } else {
                        // Carga segura desde archivo local del dispositivo
                        File archivoFoto = new File(ruta);
                        if (archivoFoto.exists()) {
                            holder.imgFotoFull.setVisibility(View.VISIBLE);
                            Glide.with(context)
                                    .load(archivoFoto)
                                    .into(holder.imgFotoFull);
                        } else {
                            holder.imgFotoFull.setVisibility(View.GONE);
                        }
                    }
                }
            } else {
                holder.layoutDocContainer.setVisibility(View.VISIBLE);
                if (holder.imgFotoFull != null) holder.imgFotoFull.setVisibility(View.GONE);
            }
        } else {
            holder.layoutDocContainer.setVisibility(View.GONE);
            if (holder.imgFotoFull != null) holder.imgFotoFull.setVisibility(View.GONE);
        }

        if (esVistaPropia) {
            holder.btnEditar.setVisibility(View.VISIBLE);
            holder.btnEliminar.setVisibility(View.VISIBLE);

            holder.btnEditar.setOnClickListener(v -> {
                if (listener != null) listener.onEditar(pub);
            });

            holder.btnEliminar.setOnClickListener(v -> {
                if (listener != null) listener.onEliminar(pub);
            });
        } else {
            holder.btnEditar.setVisibility(View.GONE);
            holder.btnEliminar.setVisibility(View.GONE);
        }

        holder.layoutDocContainer.setOnClickListener(v -> abrirDocumento(pub.getRutaDocumento()));
        if (holder.imgFotoFull != null) {
            holder.imgFotoFull.setOnClickListener(v -> abrirDocumento(pub.getRutaDocumento()));
        }
    }

    /**
     * Abre tanto URLs públicas HTTPS (nube) como archivos locales mediante FileProvider.
     *
     * @param rutaArchivo Ruta física absoluta o URL HTTPS del archivo.
     */
    private void abrirDocumento(String rutaArchivo) {
        if (rutaArchivo == null || rutaArchivo.isEmpty()) {
            Toast.makeText(context, "Esta publicación no incluye archivo adjunto", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // 1. Si es un enlace en la nube (Supabase Storage), abrir mediante Intent ACTION_VIEW
            if (rutaArchivo.startsWith("http://") || rutaArchivo.startsWith("https://")) {
                Intent intentWeb = new Intent(Intent.ACTION_VIEW, Uri.parse(rutaArchivo));
                context.startActivity(intentWeb);
                return;
            }

            // 2. Si es un archivo local, validar existencia y compartir URI con FileProvider
            File archivo = new File(rutaArchivo);
            if (!archivo.exists()) {
                Toast.makeText(context, "El archivo físico ya no existe", Toast.LENGTH_SHORT).show();
                return;
            }

            Uri uriSegura = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", archivo);
            Intent intent = new Intent(Intent.ACTION_VIEW);

            String mimeType = "*/*";
            String rutaLowerCase = rutaArchivo.toLowerCase();

            if (rutaLowerCase.endsWith(".pdf")) {
                mimeType = "application/pdf";
            } else if (rutaLowerCase.endsWith(".jpg") || rutaLowerCase.endsWith(".jpeg")) {
                mimeType = "image/jpeg";
            } else if (rutaLowerCase.endsWith(".png")) {
                mimeType = "image/png";
            }

            intent.setDataAndType(uriSegura, mimeType);
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            context.startActivity(intent);

        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, "No tienes una app instalada para abrir este tipo de archivo", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(context, "Error al intentar abrir el archivo", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public int getItemCount() {
        return listaPublicaciones.size();
    }

    public static class PublicacionViewHolder extends RecyclerView.ViewHolder {
        TextView textAutor, textMensaje, textDocNombre;
        View layoutDocContainer;
        ImageButton btnEditar, btnEliminar;
        ImageView imgDocPreview, imgFotoFull;

        public PublicacionViewHolder(@NonNull View itemView) {
            super(itemView);
            textAutor = itemView.findViewById(R.id.textPubAutor);
            textMensaje = itemView.findViewById(R.id.textPubMensaje);
            textDocNombre = itemView.findViewById(R.id.textPubDocNombre);
            layoutDocContainer = itemView.findViewById(R.id.layoutDocContainer);
            btnEditar = itemView.findViewById(R.id.btnEditarPub);
            btnEliminar = itemView.findViewById(R.id.btnEliminarPub);
            imgDocPreview = itemView.findViewById(R.id.imgDocPreview);
            imgFotoFull = itemView.findViewById(R.id.imgFotoFull);
        }
    }
}