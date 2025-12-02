package com.example.proyectofinal;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.proyectofinal.database.RefugiadoDAO;
import com.example.proyectofinal.model.Refugiado;

import java.io.FileOutputStream;
import java.io.IOException;

public class RegistrarPersona extends AppCompatActivity {

    private EditText etNombre, etDiagnostico;
    private CheckBox chkEsPaciente;
    private LinearLayout contenedorMedico;
    private Spinner spinnerUrgencia;
    private Button btnTomarFoto, btnGuardar;
    private ImageView imgFotoPreview;
    private RefugiadoDAO refugiadoDAO;
    private String rutaFotoActual = "";
    private static final int REQUEST_CAMERA = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar_persona);

        refugiadoDAO = new RefugiadoDAO(this);


        etNombre = findViewById(R.id.etNombre);
        etDiagnostico = findViewById(R.id.etDiagnostico);
        chkEsPaciente = findViewById(R.id.chkEsPaciente);
        contenedorMedico = findViewById(R.id.contenedorMedico);
        spinnerUrgencia = findViewById(R.id.spinnerUrgencia);
        btnTomarFoto = findViewById(R.id.btnTomarFoto);
        btnGuardar = findViewById(R.id.btnGuardar);
        imgFotoPreview = findViewById(R.id.imgFotoPreview);

        String[] opciones = {"BAJA", "MEDIA", "ALTA"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, opciones);
        spinnerUrgencia.setAdapter(adapter);

        chkEsPaciente.setOnCheckedChangeListener((v, isChecked) -> {
            contenedorMedico.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (!isChecked) etDiagnostico.setText("");
        });

        btnTomarFoto.setOnClickListener(v -> abrirCamara());
        btnGuardar.setOnClickListener(v -> guardarRegistro());
    }

    private void abrirCamara() {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            startActivityForResult(intent, REQUEST_CAMERA);
        } else {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAMERA && resultCode == RESULT_OK) {
            Bitmap foto = (Bitmap) data.getExtras().get("data");
            imgFotoPreview.setImageBitmap(foto);
            guardarImagenLocal(foto);
        }
    }

    private void guardarImagenLocal(Bitmap bitmap) {
        String nombre = "img_" + System.currentTimeMillis() + ".png";
        try {
            FileOutputStream fos = openFileOutput(nombre, MODE_PRIVATE);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            rutaFotoActual = getFilesDir() + "/" + nombre;
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void guardarRegistro() {
        String nombre = etNombre.getText().toString();
        if (nombre.isEmpty()) { etNombre.setError("Requerido"); return; }

        SharedPreferences prefs = getSharedPreferences("SesionRefugio", MODE_PRIVATE);
        long idRefugio = prefs.getLong("id_refugio_actual", -1);

        if (idRefugio == -1) {
            Toast.makeText(this, "Error: No hay refugio seleccionado", Toast.LENGTH_SHORT).show();
            return;
        }

        Refugiado r = new Refugiado();
        r.setNombre(nombre);
        r.setEsPaciente(chkEsPaciente.isChecked());
        r.setDiagnostico(chkEsPaciente.isChecked() ? etDiagnostico.getText().toString() : "N/A");
        r.setUrgencia(chkEsPaciente.isChecked() ? spinnerUrgencia.getSelectedItem().toString() : "N/A");
        r.setFotoUri(rutaFotoActual);
        r.setRefugioId(idRefugio); // ASIGNAMOS AL REFUGIO

        refugiadoDAO.insertar(r);
        Toast.makeText(this, "Guardado en Refugio!", Toast.LENGTH_SHORT).show();
        finish();
    }
}