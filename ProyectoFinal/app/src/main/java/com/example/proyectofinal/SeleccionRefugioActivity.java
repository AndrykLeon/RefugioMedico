package com.example.proyectofinal;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.FragmentActivity;

import android.app.AlertDialog;
import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class SeleccionRefugioActivity extends FragmentActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private Button btnCrearAqui;
    private FusedLocationProviderClient fusedLocationClient;
    private Location ubicacionActual;
    private DatabaseReference databaseRef;

    private final LatLng LA_PAZ = new LatLng(24.1426, -110.3127);
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_seleccion_refugio);

        // INICIALIZACIÓN Realtime Database
        databaseRef = FirebaseDatabase.getInstance().getReference();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        btnCrearAqui = findViewById(R.id.btnCrearRefugio);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        btnCrearAqui.setOnClickListener(v -> {
            if (ubicacionActual != null) {
                mostrarDialogoNombre();
            } else {
                Toast.makeText(this, "Obteniendo ubicación...", Toast.LENGTH_SHORT).show();
                obtenerUbicacionGPS();
            }
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LA_PAZ, 10));
        mMap.getUiSettings().setZoomControlsEnabled(true);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
            obtenerUbicacionGPS();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        }

        // CARGAR REFUGIOS DESDE Realtime Database
        cargarRefugiosDesdeRealtimeDB();

        mMap.setOnMarkerClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag != null) {
                String idRefugio = String.valueOf(tag);
                String nombre = marker.getTitle();
                entrarRefugio(idRefugio, nombre);
            }
            return true;
        });
    }

    private void cargarRefugiosDesdeRealtimeDB() {
        Log.d("Mapa", "Cargando refugios desde Realtime Database...");

        databaseRef.child("refugios").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                mMap.clear();
                int contador = 0;

                for (DataSnapshot refugioSnapshot : dataSnapshot.getChildren()) {
                    Double lat = refugioSnapshot.child("latitud").getValue(Double.class);
                    Double lon = refugioSnapshot.child("longitud").getValue(Double.class);
                    String nombre = refugioSnapshot.child("nombre").getValue(String.class);
                    Long idNumerico = refugioSnapshot.child("id_numerico").getValue(Long.class);

                    if (lat != null && lon != null && nombre != null && idNumerico != null) {
                        LatLng pos = new LatLng(lat, lon);
                        Marker marker = mMap.addMarker(new MarkerOptions()
                                .position(pos)
                                .title(nombre)
                                .snippet("ID: " + idNumerico));

                        marker.setTag(idNumerico);
                        contador++;
                    }
                }

                Toast.makeText(SeleccionRefugioActivity.this,
                        "✅ " + contador + " refugios cargados",
                        Toast.LENGTH_SHORT).show();
                Log.d("Mapa", "Cargados " + contador + " refugios");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(SeleccionRefugioActivity.this,
                        "❌ Error cargando refugios: " + databaseError.getMessage(),
                        Toast.LENGTH_LONG).show();
                Log.e("Mapa", "Error: ", databaseError.toException());
            }
        });
    }

    private void mostrarDialogoNombre() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Nuevo Refugio");
        builder.setMessage("Nombre del refugio:");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("Ej: Refugio Centro");
        builder.setView(input);

        builder.setPositiveButton("Crear", (dialog, which) -> {
            String nombre = input.getText().toString().trim();
            if (!nombre.isEmpty()) {
                crearRefugioEnRealtimeDB(nombre);
            } else {
                Toast.makeText(this, "El nombre no puede estar vacío", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void crearRefugioEnRealtimeDB(String nombreRefugio) {
        long idNumerico = System.currentTimeMillis();
        String refugioId = databaseRef.child("refugios").push().getKey();

        Map<String, Object> refugioMap = new HashMap<>();
        refugioMap.put("id_numerico", idNumerico);
        refugioMap.put("nombre", nombreRefugio);
        refugioMap.put("latitud", ubicacionActual.getLatitude());
        refugioMap.put("longitud", ubicacionActual.getLongitude());
        refugioMap.put("fechaCreacion", System.currentTimeMillis());
        refugioMap.put("creadoPor", getCurrentUsername());

        Toast.makeText(this, "Creando refugio...", Toast.LENGTH_SHORT).show();

        databaseRef.child("refugios").child(refugioId).setValue(refugioMap)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "¡Refugio creado exitosamente!", Toast.LENGTH_LONG).show();
                    Log.d("Mapa", "Refugio creado con ID: " + refugioId);
                    entrarRefugio(String.valueOf(idNumerico), nombreRefugio);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error creando refugio: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    Log.e("Mapa", "Error creando refugio: ", e);
                });
    }

    private String getCurrentUsername() {
        SharedPreferences prefs = getSharedPreferences("SesionRefugio", MODE_PRIVATE);
        return prefs.getString("username", "admin");
    }

    private void entrarRefugio(String idString, String nombre) {
        try {
            long id = Long.parseLong(idString);

            SharedPreferences prefs = getSharedPreferences("SesionRefugio", Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putLong("id_refugio_actual", id);
            editor.putString("nombre_refugio_actual", nombre);
            editor.apply();

            Toast.makeText(this, "Entrando a: " + nombre, Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Error: ID de refugio inválido", Toast.LENGTH_SHORT).show();
        }
    }

    private void obtenerUbicacionGPS() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        ubicacionActual = location;
                        LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15));
                        Log.d("Mapa", "Ubicación obtenida: " + location.getLatitude() + ", " + location.getLongitude());
                    } else {
                        Toast.makeText(this, "No se pudo obtener la ubicación", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED) {
                    mMap.setMyLocationEnabled(true);
                    obtenerUbicacionGPS();
                }
            } else {
                Toast.makeText(this, "Permiso de ubicación denegado", Toast.LENGTH_LONG).show();
            }
        }
    }
}