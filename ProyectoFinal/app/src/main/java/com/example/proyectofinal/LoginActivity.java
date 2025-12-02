package com.example.proyectofinal;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {

    private EditText txtUsername, txtPassword;
    private Button btnLogin, btnRegistrarAdmin;
    private ProgressBar progressBar;
    private DatabaseReference databaseRef;

    private static final String PREFS_NAME = "SesionRefugio";
    private static final String KEY_IS_LOGGED = "is_logged";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_REFUGIO_ID = "id_refugio_actual";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (verificarSesion()) {
            decidirDestino();
            return;
        }

        setContentView(R.layout.activity_login);

        databaseRef = FirebaseDatabase.getInstance().getReference();

        txtUsername = findViewById(R.id.txtUsername);
        txtPassword = findViewById(R.id.txtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegistrarAdmin = findViewById(R.id.btnRegistrarAdmin);
        progressBar = findViewById(R.id.progressBar);

        btnLogin.setOnClickListener(v -> validarLoginRealtimeDB());
        btnRegistrarAdmin.setOnClickListener(v -> crearAdminRealtimeDB());

        crearAdminAutomatico();
    }

    private void validarLoginRealtimeDB() {
        String user = txtUsername.getText().toString().trim();
        String pass = txtPassword.getText().toString().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Complete los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnLogin.setEnabled(false);

        databaseRef.child("usuarios").orderByChild("username").equalTo(user)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        progressBar.setVisibility(View.GONE);
                        btnLogin.setEnabled(true);

                        if (dataSnapshot.exists()) {
                            for (DataSnapshot userSnapshot : dataSnapshot.getChildren()) {
                                String passwordFromDB = userSnapshot.child("password").getValue(String.class);
                                if (pass.equals(passwordFromDB)) {
                                    String nombreCompleto = userSnapshot.child("nombreCompleto").getValue(String.class);
                                    guardarSesion(user, nombreCompleto);
                                    decidirDestino();
                                    return;
                                }
                            }
                            Toast.makeText(LoginActivity.this, "Contraseña incorrecta", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(LoginActivity.this, "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        progressBar.setVisibility(View.GONE);
                        btnLogin.setEnabled(true);
                        Toast.makeText(LoginActivity.this, "Error de conexión: " + databaseError.getMessage(), Toast.LENGTH_LONG).show();
                        Log.e("LoginActivity", "Error Realtime DB: ", databaseError.toException());
                    }
                });
    }

    private void crearAdminRealtimeDB() {
        Toast.makeText(this, "Creando usuario admin...", Toast.LENGTH_SHORT).show();

        databaseRef.child("usuarios").orderByChild("username").equalTo("admin")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        if (!dataSnapshot.exists()) {
                            // Crear admin
                            String adminId = databaseRef.child("usuarios").push().getKey();
                            DatabaseReference adminRef = databaseRef.child("usuarios").child(adminId);

                            adminRef.child("nombreCompleto").setValue("Administrador del Sistema");
                            adminRef.child("username").setValue("admin");
                            adminRef.child("password").setValue("1234");
                            adminRef.child("fechaCreacion").setValue(System.currentTimeMillis());

                            Toast.makeText(LoginActivity.this,
                                    "Admin creado exitosamente!\nUsuario: admin\nContraseña: 1234",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(LoginActivity.this,
                                    "El usuario admin ya existe",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Toast.makeText(LoginActivity.this,
                                "Error: " + databaseError.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void crearAdminAutomatico() {
        databaseRef.child("usuarios").orderByChild("username").equalTo("admin")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        if (!dataSnapshot.exists()) {
                            String adminId = databaseRef.child("usuarios").push().getKey();
                            DatabaseReference adminRef = databaseRef.child("usuarios").child(adminId);

                            adminRef.child("nombreCompleto").setValue("Administrador del Sistema");
                            adminRef.child("username").setValue("admin");
                            adminRef.child("password").setValue("1234");
                            adminRef.child("fechaCreacion").setValue(System.currentTimeMillis());

                            Log.d("LoginActivity", "Admin creado automáticamente");
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Log.e("LoginActivity", "Error creando admin automático: " + databaseError.getMessage());
                    }
                });
    }

    private void guardarSesion(String username, String nombreCompleto) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_LOGGED, true);
        editor.putString(KEY_USERNAME, username);
        editor.putString("nombre_completo", nombreCompleto);
        editor.apply();

        Toast.makeText(this, "Bienvenido " + nombreCompleto, Toast.LENGTH_SHORT).show();
    }

    private boolean verificarSesion() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_IS_LOGGED, false);
    }

    private void decidirDestino() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long idRefugio = prefs.getLong(KEY_REFUGIO_ID, -1);

        Intent intent;
        if (idRefugio != -1) {
            intent = new Intent(this, MainActivity.class);
        } else {
            intent = new Intent(this, SeleccionRefugioActivity.class);
        }
        startActivity(intent);
        finish();
    }
}