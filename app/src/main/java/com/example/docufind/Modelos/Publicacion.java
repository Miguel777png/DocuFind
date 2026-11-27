package com.example.docufind.Modelos;

public class Publicacion {
    private int id;
    private String mensaje;
    private String nombreUsuario;
    private String nombreDocumento;
    private String rutaDocumento; // Ruta local (SQLite) o URL https:// (Firebase Storage)
    private int idUsuario;
    private int idDocumento;

    // Campos adicionales para sincronización en Firebase Realtime Database
    private String idFirebase;
    private String uidUsuario;
    private int idCategoria;

    // 1. CONSTRUCTOR VACÍO OBLIGATORIO para Firebase Realtime Database (evita crash al leer)
    public Publicacion() {
    }

    // 2. Constructor original (mantiene compatibilidad total con tus consultas SQLite actuales)
    public Publicacion(int id, String mensaje, String nombreUsuario, String nombreDocumento, String rutaDocumento, int idUsuario, int idDocumento) {
        this.id = id;
        this.mensaje = mensaje;
        this.nombreUsuario = nombreUsuario;
        this.nombreDocumento = nombreDocumento;
        this.rutaDocumento = rutaDocumento;
        this.idUsuario = idUsuario;
        this.idDocumento = idDocumento;
    }

    // 3. Constructor completo para publicaciones en la nube (Firebase)
    public Publicacion(String idFirebase, String mensaje, String nombreUsuario, String nombreDocumento, String rutaDocumento, String uidUsuario, int idCategoria) {
        this.idFirebase = idFirebase;
        this.mensaje = mensaje;
        this.nombreUsuario = nombreUsuario;
        this.nombreDocumento = nombreDocumento;
        this.rutaDocumento = rutaDocumento;
        this.uidUsuario = uidUsuario;
        this.idCategoria = idCategoria;
    }

    // Getters y Setters públicos requeridos por Firebase
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String nombreUsuario) { this.nombreUsuario = nombreUsuario; }

    public String getNombreDocumento() { return nombreDocumento; }
    public void setNombreDocumento(String nombreDocumento) { this.nombreDocumento = nombreDocumento; }

    public String getRutaDocumento() { return rutaDocumento; }
    public void setRutaDocumento(String rutaDocumento) { this.rutaDocumento = rutaDocumento; }

    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }

    public int getIdDocumento() { return idDocumento; }
    public void setIdDocumento(int idDocumento) { this.idDocumento = idDocumento; }

    public String getIdFirebase() { return idFirebase; }
    public void setIdFirebase(String idFirebase) { this.idFirebase = idFirebase; }

    public String getUidUsuario() { return uidUsuario; }
    public void setUidUsuario(String uidUsuario) { this.uidUsuario = uidUsuario; }

    public int getIdCategoria() { return idCategoria; }
    public void setIdCategoria(int idCategoria) { this.idCategoria = idCategoria; }
}