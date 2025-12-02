package com.example.proyectofinal.database;

import android.content.Context;
import android.widget.Toast;

import com.example.proyectofinal.model.Refugiado;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class RefugiadoFirebaseDAO {
    private DatabaseReference dbRef;
    private Context context;

    public RefugiadoFirebaseDAO(Context context) {
        this.context = context;
        dbRef = FirebaseDatabase.getInstance().getReference("refugiados");
    }

    public void agregarRefugiado(Refugiado refugiado) {
        String firebaseId = dbRef.push().getKey();
        Map<String, Object> refugiadoMap = new HashMap<>();
        refugiadoMap.put("id", refugiado.getId());
        refugiadoMap.put("nombre", refugiado.getNombre());
        refugiadoMap.put("esPaciente", refugiado.isEsPaciente());
        refugiadoMap.put("diagnostico", refugiado.getDiagnostico());
        refugiadoMap.put("urgencia", refugiado.getUrgencia());
        refugiadoMap.put("fotoUri", refugiado.getFotoUri());
        refugiadoMap.put("fechaRegistro", refugiado.getFechaRegistro());
        refugiadoMap.put("refugioId", refugiado.getRefugioId());

        dbRef.child(firebaseId).setValue(refugiadoMap)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(context, "Refugiado agregado a Firebase", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(context, "Error Firebase: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    public void actualizarRefugiado(String firebaseId, Refugiado refugiado) {
        Map<String, Object> datosActualizados = new HashMap<>();
        datosActualizados.put("nombre", refugiado.getNombre());
        datosActualizados.put("esPaciente", refugiado.isEsPaciente());
        datosActualizados.put("diagnostico", refugiado.getDiagnostico());
        datosActualizados.put("urgencia", refugiado.getUrgencia());
        datosActualizados.put("fotoUri", refugiado.getFotoUri());

        dbRef.child(firebaseId).updateChildren(datosActualizados)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(context, "Refugiado actualizado en Firebase", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(context, "Error actualizar Firebase: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    public void eliminarRefugiado(String firebaseId) {
        dbRef.child(firebaseId).removeValue()
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(context, "Refugiado eliminado de Firebase", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(context, "Error eliminar Firebase: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    public DatabaseReference getReferencia() {
        return dbRef;
    }
}