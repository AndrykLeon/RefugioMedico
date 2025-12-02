package com.example.proyectofinal;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.example.proyectofinal.database.FirebaseSyncHelper;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class RecursosActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private WebView webView;
    private VideoView videoView;
    private Button btnWeb, btnVideo;

    private DrawerLayout drawer;
    private long idRefugioActual;
    private String nombreRefugioActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recursos);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawer = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawer, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawer.addDrawerListener(toggle);
        toggle.syncState();

        cargarDatosDelRefugio();
        actualizarHeaderMenu();

        webView = findViewById(R.id.webViewReglamento);
        videoView = findViewById(R.id.videoViewTutorial);
        btnWeb = findViewById(R.id.btnVerReglamento);
        btnVideo = findViewById(R.id.btnVerVideo);

        webView.loadUrl("https://www2.cruzroja.es/cursos-primeros-auxilios");
        webView.getSettings().setJavaScriptEnabled(true);

        String rutaVideo = "android.resource://" + getPackageName() + "/" + R.raw.rcp;
        videoView.setVideoURI(Uri.parse(rutaVideo));

        MediaController mediaController = new MediaController(this);
        videoView.setMediaController(mediaController);
        mediaController.setAnchorView(videoView);

        btnWeb.setOnClickListener(v -> {
            webView.setVisibility(View.VISIBLE);
            videoView.setVisibility(View.GONE);
            videoView.pause();
        });

        btnVideo.setOnClickListener(v -> {
            webView.setVisibility(View.GONE);
            videoView.setVisibility(View.VISIBLE);
            videoView.start();
        });
    }

    private void cargarDatosDelRefugio() {
        SharedPreferences prefs = getSharedPreferences("SesionRefugio", MODE_PRIVATE);
        idRefugioActual = prefs.getLong("id_refugio_actual", -1);
        nombreRefugioActual = prefs.getString("nombre_refugio_actual", "Sin Refugio");

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Recursos - " + nombreRefugioActual);
        }
    }

    private void actualizarHeaderMenu() {
        NavigationView navigationView = findViewById(R.id.nav_view);
        View headerView = navigationView.getHeaderView(0);
        TextView navSubtitle = headerView.findViewById(R.id.tvHeaderSubtitle);
        if (navSubtitle != null) {
            navSubtitle.setText(nombreRefugioActual != null ? nombreRefugioActual : "Seleccione un Refugio");
        }
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_home) {
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
        } else if (id == R.id.nav_upload) {
            subirDatosFirebase();
        } else if (id == R.id.nav_download) {
            bajarDatosFirebase();
        } else if (id == R.id.nav_change_refugio) {
            cambiarRefugio();
        } else if (id == R.id.nav_help) {
            // Ya estamos en RecursosActivity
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
                            NotificationHelper.saveLastUploadTime(RecursosActivity.this);

                            runOnUiThread(() -> {
                                new AlertDialog.Builder(RecursosActivity.this)
                                        .setTitle("Subida Exitosa")
                                        .setMessage(mensaje)
                                        .setPositiveButton("Aceptar", null)
                                        .show();
                            });
                        }

                        @Override
                        public void onSyncError(String error) {
                            runOnUiThread(() -> {
                                Toast.makeText(RecursosActivity.this,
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
                                new AlertDialog.Builder(RecursosActivity.this)
                                        .setTitle("Bajada Exitosa")
                                        .setMessage(mensaje)
                                        .setPositiveButton("Aceptar", null)
                                        .show();
                            });
                        }

                        @Override
                        public void onSyncError(String error) {
                            runOnUiThread(() -> {
                                Toast.makeText(RecursosActivity.this,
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
                                            Toast.makeText(RecursosActivity.this,
                                                    "Refugio eliminado correctamente",
                                                    Toast.LENGTH_LONG).show();
                                            limpiarDatosRefugioLocal();
                                            cambiarRefugio();
                                        })
                                        .addOnFailureListener(e -> {
                                            Toast.makeText(RecursosActivity.this,
                                                    "Error al eliminar: " + e.getMessage(),
                                                    Toast.LENGTH_SHORT).show();
                                        });
                            }
                        } else {
                            Toast.makeText(RecursosActivity.this,
                                    "Refugio no encontrado en la base de datos",
                                    Toast.LENGTH_LONG).show();
                            cambiarRefugio();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Toast.makeText(RecursosActivity.this,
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

    @Override
    public void onBackPressed() {
        if (drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}