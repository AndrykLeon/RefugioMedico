package com.example.proyectofinal.database;

import android.content.Context;
import android.widget.Toast;

import com.example.proyectofinal.model.Refugio;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class RefugioFirebaseDAO {
    private DatabaseReference dbRef;
    private Context context;

    public RefugioFirebaseDAO(Context context) {
        this.context = context;
        dbRef = FirebaseDatabase.getInstance().getReference("refugios");
    }

    public void agregarRefugio(Refugio refugio) {
        String firebaseId = dbRef.push().getKey();
        Map<String, Object> refugioMap = new HashMap<>();
        refugioMap.put("id", refugio.getId());
        refugioMap.put("nombre", refugio.getNombre());
        refugioMap.put("latitud", refugio.getLatitud());
        refugioMap.put("longitud", refugio.getLongitud());

        dbRef.child(firebaseId).setValue(refugioMap)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(context, "Refugio agregado a Firebase", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(context, "Error Firebase: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    public DatabaseReference getReferencia() {
        return dbRef;
    }
}