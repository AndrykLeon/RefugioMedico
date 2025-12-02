package com.example.proyectofinal;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.proyectofinal.adapter.RefugiadoAdapter;
import com.example.proyectofinal.database.FirebaseSyncHelper;
import com.example.proyectofinal.database.RefugiadoDAO;
import com.example.proyectofinal.model.Refugiado;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {
    private RecyclerView recyclerRefugiados;
    private FloatingActionButton fabAgregar;
    private DrawerLayout drawer;

    private RefugiadoDAO refugiadoDAO;
    private RefugiadoAdapter adapter;

    private long idRefugioActual;
    private String nombreRefugioActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawer = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawer, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawer.addDrawerListener(toggle);
        toggle.syncState();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawer.isDrawerOpen(GravityCompat.START)) {
                    drawer.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
        recyclerRefugiados = findViewById(R.id.recyclerRefugiados);
        fabAgregar = findViewById(R.id.fabAgregar);

        recyclerRefugiados.setLayoutManager(new LinearLayoutManager(this));

        refugiadoDAO = new RefugiadoDAO(this);

        fabAgregar.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RegistrarPersona.class);
            startActivity(intent);
        });
        cargarDatosDelRefugio();
        actualizarHeaderMenu();

        // Configurar notificaciones
        setupNotifications();
    }

    private void setupNotifications() {
        // Crear canal de notificación
        NotificationHelper.createNotificationChannel(this);

        // Programar notificación diaria a la 1:00 PM
        NotificationHelper.scheduleDailyNotification(this);

        // Verificar si hay permisos de notificación (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Verificar permisos de notificación y pedirlos si no se tienen
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarDatosDelRefugio();
    }

    private void cargarDatosDelRefugio() {
        SharedPreferences prefs = getSharedPreferences("SesionRefugio", MODE_PRIVATE);
        idRefugioActual = prefs.getLong("id_refugio_actual", -1);
        nombreRefugioActual = prefs.getString("nombre_refugio_actual", "Sin Refugio");

        if (idRefugioActual == -1) {
            cambiarRefugio();
            return;
        }

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(nombreRefugioActual);
            getSupportActionBar().setSubtitle("Listado de Personas");
        }
        ArrayList<Refugiado> lista = refugiadoDAO.obtenerPorRefugio(idRefugioActual);

        if (lista.isEmpty()) {
            Toast.makeText(this, "Refugio vacío.", Toast.LENGTH_SHORT).show();
        }

        adapter = new RefugiadoAdapter(lista, this);
        recyclerRefugiados.setAdapter(adapter);
    }

    private void actualizarHeaderMenu() {
        NavigationView navigationView = findViewById(R.id.nav_view);
        View headerView = navigationView.getHeaderView(0);
        TextView navSubtitle = headerView.findViewById(R.id.tvHeaderSubtitle);
        navSubtitle.setText(nombreRefugioActual != null ? nombreRefugioActual : "Seleccione un Refugio");
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_home) {
            // Ya estamos en home
        } else if (id == R.id.nav_upload) {
            subirDatosFirebase();
        } else if (id == R.id.nav_download) {
            bajarDatosFirebase();
        } else if (id == R.id.nav_change_refugio) {
            cambiarRefugio();
        } else if (id == R.id.nav_help) {
            Intent intent = new Intent(this, RecursosActivity.class);
            startActivity(intent);
        } else if (id == R.id.nav_delete_refugio) {
            confirmarEliminacionRefugio();
        } else if (id == R.id.nav_logout) {
            cerrarSesion();
        } else if (id == R.id.nav_bitacora) {
            Intent intent = new Intent(this, BitacoraActivity.class);
            startActivity(intent);
        }

        drawer.closeDrawer(GravityCompat.START);
        return true;
    }

    private void subirDatosFirebase() {
        if (idRefugioActual == -1) {
            Toast.makeText(this, "No hay refugio seleccionado", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Subir Datos")
                .setMessage("¿Estás seguro de que quieres SUBIR los datos locales a Firebase?\n\nEsta acción reemplazará todos los datos del refugio en Firebase con los datos locales.")
                .setPositiveButton("Subir", (dialog, which) -> {
                    Toast.makeText(this, "Subiendo datos...", Toast.LENGTH_SHORT).show();

                    FirebaseSyncHelper syncHelper = new FirebaseSyncHelper(this);
                    syncHelper.subirDatos(idRefugioActual, new FirebaseSyncHelper.SyncCallback() {
                        @Override
                        public void onSyncComplete(int descargados, int subidos, String mensaje) {
                            // GUARDAR HORA DE LA ÚLTIMA SUBIDA
                            NotificationHelper.saveLastUploadTime(MainActivity.this);

                            runOnUiThread(() -> {
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle("Subida Exitosa")
                                        .setMessage(mensaje)
                                        .setPositiveButton("Aceptar", null)
                                        .show();
                            });
                        }

                        @Override
                        public void onSyncError(String error) {
                            runOnUiThread(() -> {
                                Toast.makeText(MainActivity.this,
                                        "Error en subida: " + error,
                                        Toast.LENGTH_LONG).show();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void bajarDatosFirebase() {
        if (idRefugioActual == -1) {
            Toast.makeText(this, "No hay refugio seleccionado", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Bajar Datos")
                .setMessage("¿Estás seguro de que quieres BAJAR los datos de Firebase?\n\nEsta acción reemplazará todos los datos locales con los datos de Firebase.")
                .setPositiveButton("Bajar", (dialog, which) -> {
                    Toast.makeText(this, "Bajando datos...", Toast.LENGTH_SHORT).show();

                    FirebaseSyncHelper syncHelper = new FirebaseSyncHelper(this);
                    syncHelper.bajarDatos(idRefugioActual, new FirebaseSyncHelper.SyncCallback() {
                        @Override
                        public void onSyncComplete(int descargados, int subidos, String mensaje) {
                            runOnUiThread(() -> {
                                // Recargar los datos después de bajar
                                cargarDatosDelRefugio();

                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle("Bajada Exitosa")
                                        .setMessage(mensaje)
                                        .setPositiveButton("Aceptar", null)
                                        .show();
                            });
                        }

                        @Override
                        public void onSyncError(String error) {
                            runOnUiThread(() -> {
                                Toast.makeText(MainActivity.this,
                                        "Error en bajada: " + error,
                                        Toast.LENGTH_LONG).show();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void cambiarRefugio() {
        SharedPreferences prefs = getSharedPreferences("SesionRefugio", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove("id_refugio_actual");
        editor.remove("nombre_refugio_actual");
        editor.apply();

        Intent intent = new Intent(this, SeleccionRefugioActivity.class);
        startActivity(intent);
        finish();
    }

    private void cerrarSesion() {
        SharedPreferences prefs = getSharedPreferences("SesionRefugio", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void confirmarEliminacionRefugio() {
        new AlertDialog.Builder(this)
                .setTitle("¿Eliminar Refugio?")
                .setMessage("Esta acción borrará este refugio del mapa global en la nube para todos.")
                .setPositiveButton("Eliminar", (dialog, which) -> eliminarRefugioDeRealtimeDB())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void eliminarRefugioDeRealtimeDB() {
        if (idRefugioActual == -1) {
            Toast.makeText(this, "No hay refugio seleccionado", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Eliminando refugio...", Toast.LENGTH_SHORT).show();
        DatabaseReference databaseRef = FirebaseDatabase.getInstance().getReference();

        databaseRef.child("refugios")
                .orderByChild("id_numerico")
                .equalTo(idRefugioActual)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            for (DataSnapshot refugioSnapshot : dataSnapshot.getChildren()) {
                                refugioSnapshot.getRef().removeValue()
                                        .addOnSuccessListener(aVoid -> {
                                            Toast.makeText(MainActivity.this,
                                                    "Refugio eliminado correctamente",
                                                    Toast.LENGTH_LONG).show();
                                            limpiarDatosRefugioLocal();
                                            cambiarRefugio();
                                        })
                                        .addOnFailureListener(e -> {
                                            Toast.makeText(MainActivity.this,
                                                    "Error al eliminar: " + e.getMessage(),
                                                    Toast.LENGTH_SHORT).show();
                                        });
                            }
                        } else {
                            Toast.makeText(MainActivity.this,
                                    "Refugio no encontrado en la base de datos",
                                    Toast.LENGTH_LONG).show();
                            cambiarRefugio();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Toast.makeText(MainActivity.this,
                                "Error en la consulta: " + databaseError.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void limpiarDatosRefugioLocal() {
        SharedPreferences prefs = getSharedPreferences("SesionRefugio", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove("id_refugio_actual");
        editor.remove("nombre_refugio_actual");
        editor.apply();
    }
}