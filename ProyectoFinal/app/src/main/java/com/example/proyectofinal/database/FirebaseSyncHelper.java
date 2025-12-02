package com.example.proyectofinal.database;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.proyectofinal.model.Refugiado;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class FirebaseSyncHelper {
    private DatabaseReference databaseRef;
    private RefugiadoDAO refugiadoDAOSQLite;
    private Context context;

    public FirebaseSyncHelper(Context context) {
        this.context = context;
        databaseRef = FirebaseDatabase.getInstance().getReference();
        refugiadoDAOSQLite = new RefugiadoDAO(context);
    }

    public void subirDatos(long refugioId, final SyncCallback callback) {
        Log.d("FirebaseSync", "Iniciando SUBIDA de datos para refugio: " + refugioId);

        ArrayList<Refugiado> locales = refugiadoDAOSQLite.obtenerPorRefugio(refugioId);

        if (locales.isEmpty()) {
            Log.d("FirebaseSync", "No hay datos locales para subir");
            if (callback != null) {
                callback.onSyncComplete(0, 0, "No hay datos locales para subir");
            }
            return;
        }

        eliminarRefugiadosFirebasePorRefugio(refugioId, new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                int subidos = 0;
                for (Refugiado local : locales) {
                    subirRefugiadoIndividual(local);
                    subidos++;
                }

                Log.d("FirebaseSync", "Subida completada: " + subidos + " refugiados subidos a Firebase");
                if (callback != null) {
                    callback.onSyncComplete(0, subidos, "Subida completada: " + subidos + " refugiados");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("FirebaseSync", "Error al eliminar refugiados en Firebase: " + databaseError.getMessage());
                if (callback != null) {
                    callback.onSyncError("Error al eliminar datos antiguos: " + databaseError.getMessage());
                }
            }
        });
    }

    public void bajarDatos(long refugioId, final SyncCallback callback) {
        Log.d("FirebaseSync", "Iniciando BAJADA de datos para refugio: " + refugioId);

        // 1. Obtener todos los refugiados del refugio actual desde Firebase
        databaseRef.child("refugiados")
                .orderByChild("refugioId")
                .equalTo(refugioId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        int eliminadosLocales = refugiadoDAOSQLite.eliminarPorRefugio(refugioId);
                        Log.d("FirebaseSync", "Eliminados " + eliminadosLocales + " refugiados locales");

                        // 3. Insertar los refugiados de Firebase en SQLite
                        int descargados = 0;
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            Refugiado refugiado = mapearSnapshotARefugiado(snapshot);
                            refugiado.setRefugioId(refugioId);

                            long nuevoId = refugiadoDAOSQLite.insertar(refugiado);
                            if (nuevoId != -1) {
                                descargados++;
                            }
                        }

                        Log.d("FirebaseSync", "Bajada completada: " + descargados + " refugiados descargados");
                        if (callback != null) {
                            callback.onSyncComplete(descargados, 0, "Bajada completada: " + descargados + " refugiados");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e("FirebaseSync", "Error al bajar datos: " + databaseError.getMessage());
                        if (callback != null) {
                            callback.onSyncError("Error al bajar datos: " + databaseError.getMessage());
                        }
                    }
                });
    }

    private void eliminarRefugiadosFirebasePorRefugio(long refugioId, ValueEventListener completionListener) {
        databaseRef.child("refugiados")
                .orderByChild("refugioId")
                .equalTo(refugioId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        int eliminados = 0;
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            snapshot.getRef().removeValue();
                            eliminados++;
                        }
                        Log.d("FirebaseSync", "Eliminados " + eliminados + " refugiados de Firebase");
                        completionListener.onDataChange(dataSnapshot);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        completionListener.onCancelled(databaseError);
                    }
                });
    }

    private void subirRefugiadoIndividual(Refugiado r) {
        String refugiadoId = databaseRef.child("refugiados").push().getKey();

        Map<String, Object> refugiadoMap = new HashMap<>();
        refugiadoMap.put("id", r.getId());
        refugiadoMap.put("nombre", r.getNombre());
        refugiadoMap.put("esPaciente", r.isEsPaciente());
        refugiadoMap.put("diagnostico", r.getDiagnostico());
        refugiadoMap.put("urgencia", r.getUrgencia());
        refugiadoMap.put("refugioId", r.getRefugioId());
        refugiadoMap.put("fechaRegistro", r.getFechaRegistro());
        refugiadoMap.put("fotoUri", r.getFotoUri() != null ? r.getFotoUri() : "");

        databaseRef.child("refugiados").child(refugiadoId).setValue(refugiadoMap)
                .addOnSuccessListener(aVoid -> {
                    Log.d("FirebaseSync", "Subido correctamente: " + r.getNombre());
                })
                .addOnFailureListener(e -> {
                    Log.e("FirebaseSync", "Error al subir " + r.getNombre() + ": " + e.getMessage());
                });
    }

    private Refugiado mapearSnapshotARefugiado(DataSnapshot snapshot) {
        Refugiado refugiado = new Refugiado();

        refugiado.setId(snapshot.child("id").getValue(Long.class));
        refugiado.setNombre(snapshot.child("nombre").getValue(String.class));

        Boolean esPaciente = snapshot.child("esPaciente").getValue(Boolean.class);
        refugiado.setEsPaciente(esPaciente != null ? esPaciente : false);

        refugiado.setDiagnostico(snapshot.child("diagnostico").getValue(String.class));
        refugiado.setUrgencia(snapshot.child("urgencia").getValue(String.class));

        Long fechaRegistro = snapshot.child("fechaRegistro").getValue(Long.class);
        refugiado.setFechaRegistro(fechaRegistro != null ? fechaRegistro : System.currentTimeMillis());

        refugiado.setFotoUri(snapshot.child("fotoUri").getValue(String.class));

        Long refugioId = snapshot.child("refugioId").getValue(Long.class);
        refugiado.setRefugioId(refugioId != null ? refugioId : 0);

        return refugiado;
    }

    public interface SyncCallback {
        void onSyncComplete(int descargados, int subidos, String mensaje);
        void onSyncError(String error);
    }
}