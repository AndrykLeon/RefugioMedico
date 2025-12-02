package com.example.proyectofinal;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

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

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

public class BitacoraActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private EditText txtContenidoBitacora;
    private Button btnGuardarBitacora;
    private Button btnLeerAssets;
    private Button btnLeerInterno;
    private TextView txtEstado;

    private static final String NOMBRE_ARCHIVO = "bitacora_inventario.txt";
    private static final String ARCHIVO_ASSETS = "bitacora_plantilla.txt";

    private DrawerLayout drawer;
    private long idRefugioActual;
    private String nombreRefugioActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bitacora);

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

        btnLeerAssets = findViewById(R.id.btnLeerAssets);
        btnGuardarBitacora = findViewById(R.id.btnGuardarBitacora);
        btnLeerInterno = findViewById(R.id.btnLeerInterno);
        txtContenidoBitacora = findViewById(R.id.txtContenidoBitacora);
        txtEstado = findViewById(R.id.txtEstado);

        btnLeerAssets.setOnClickListener(v -> leerArchivoAssets());
        btnLeerInterno.setOnClickListener(v -> leerArchivoInterno());
        btnGuardarBitacora.setOnClickListener(v -> guardarArchivoInterno());

        leerArchivoAssets();
    }

    private void leerArchivoAssets() {
        try {
            InputStream is = getAssets().open(ARCHIVO_ASSETS);
            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            StringBuilder sb = new StringBuilder();
            String linea;

            while ((linea = reader.readLine()) != null) {
                sb.append(linea).append("\n");
            }

            reader.close();
            txtContenidoBitacora.setText(sb.toString());
            txtEstado.setText("Plantilla cargada desde Assets");

        } catch (IOException e) {
            txtEstado.setText("Error al cargar plantilla: " + e.getMessage());
            Toast.makeText(this, "Error al cargar plantilla", Toast.LENGTH_SHORT).show();
        }
    }

    private void guardarArchivoInterno() {
        String texto = txtContenidoBitacora.getText().toString();

        if (texto.isEmpty()) {
            Toast.makeText(this, "No se puede guardar un archivo vacío", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            FileOutputStream fos = openFileOutput(NOMBRE_ARCHIVO, MODE_PRIVATE);
            fos.write(texto.getBytes());
            fos.close();
            txtEstado.setText("Archivo guardado en: " + getFilesDir() + "/" + NOMBRE_ARCHIVO);
            Toast.makeText(this, "Bitácora guardada", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            txtEstado.setText("Error al guardar: " + e.getMessage());
            Toast.makeText(this, "Error al guardar", Toast.LENGTH_SHORT).show();
        }
    }

    private void leerArchivoInterno() {
        try {
            FileInputStream fis = openFileInput(NOMBRE_ARCHIVO);
            BufferedReader reader = new BufferedReader(new InputStreamReader(fis));
            StringBuilder sb = new StringBuilder();
            String linea;

            while ((linea = reader.readLine()) != null) {
                sb.append(linea).append("\n");
            }

            reader.close();
            txtContenidoBitacora.setText(sb.toString());
            txtEstado.setText("Bitácora cargada correctamente");

        } catch (IOException e) {
            txtEstado.setText("Error al leer archivo: " + e.getMessage());
            Toast.makeText(this, "No hay bitácora guardada", Toast.LENGTH_SHORT).show();
        }
    }

    private void cargarDatosDelRefugio() {
        SharedPreferences prefs = getSharedPreferences("SesionRefugio", MODE_PRIVATE);
        idRefugioActual = prefs.getLong("id_refugio_actual", -1);
        nombreRefugioActual = prefs.getString("nombre_refugio_actual", "Sin Refugio");

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Bitácora - " + nombreRefugioActual);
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
            Intent intent = new Intent(this, RecursosActivity.class);
            startActivity(intent);
        } else if (id == R.id.nav_delete_refugio) {
            confirmarEliminacionRefugio();
        } else if (id == R.id.nav_logout) {
            cerrarSesion();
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
                            NotificationHelper.saveLastUploadTime(BitacoraActivity.this);

                            runOnUiThread(() -> {
                                new AlertDialog.Builder(BitacoraActivity.this)
                                        .setTitle("Subida Exitosa")
                                        .setMessage(mensaje)
                                        .setPositiveButton("Aceptar", null)
                                        .show();
                            });
                        }

                        @Override
                        public void onSyncError(String error) {
                            runOnUiThread(() -> {
                                Toast.makeText(BitacoraActivity.this,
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
                                new AlertDialog.Builder(BitacoraActivity.this)
                                        .setTitle("Bajada Exitosa")
                                        .setMessage(mensaje)
                                        .setPositiveButton("Aceptar", null)
                                        .show();
                            });
                        }

                        @Override
                        public void onSyncError(String error) {
                            runOnUiThread(() -> {
                                Toast.makeText(BitacoraActivity.this,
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
                                            Toast.makeText(BitacoraActivity.this,
                                                    "Refugio eliminado correctamente",
                                                    Toast.LENGTH_LONG).show();
                                            limpiarDatosRefugioLocal();
                                            cambiarRefugio();
                                        })
                                        .addOnFailureListener(e -> {
                                            Toast.makeText(BitacoraActivity.this,
                                                    "Error al eliminar: " + e.getMessage(),
                                                    Toast.LENGTH_SHORT).show();
                                        });
                            }
                        } else {
                            Toast.makeText(BitacoraActivity.this,
                                    "Refugio no encontrado en la base de datos",
                                    Toast.LENGTH_LONG).show();
                            cambiarRefugio();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Toast.makeText(BitacoraActivity.this,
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

    @Override
    protected void onPause() {
        super.onPause();
        if (!txtContenidoBitacora.getText().toString().isEmpty()) {
            guardarArchivoInterno();
        }
    }
}