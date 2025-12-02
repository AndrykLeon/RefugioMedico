package com.example.proyectofinal.model;

public class Refugiado {
    private long id;
    private String nombre;
    private boolean esPaciente;
    private String diagnostico;
    private String urgencia;
    private String fotoUri;
    private long fechaRegistro;
    private long refugioId;

    public Refugiado() {}

    // Getters y Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public boolean isEsPaciente() { return esPaciente; }
    public void setEsPaciente(boolean esPaciente) { this.esPaciente = esPaciente; }
    public String getDiagnostico() { return diagnostico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }
    public String getUrgencia() { return urgencia; }
    public void setUrgencia(String urgencia) { this.urgencia = urgencia; }
    public String getFotoUri() { return fotoUri; }
    public void setFotoUri(String fotoUri) { this.fotoUri = fotoUri; }
    public long getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(long fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public long getRefugioId() { return refugioId; }
    public void setRefugioId(long refugioId) { this.refugioId = refugioId; }
}