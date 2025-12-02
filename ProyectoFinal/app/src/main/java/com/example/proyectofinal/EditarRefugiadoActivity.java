package com.example.proyectofinal;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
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
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.proyectofinal.database.RefugiadoDAO;
import com.example.proyectofinal.model.Refugiado;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class EditarRefugiadoActivity extends AppCompatActivity {

    private EditText etNombre, etDiagnostico;
    private CheckBox chkEsPaciente;
    private LinearLayout contenedorMedico;
    private Spinner spinnerUrgencia;
    private Button btnTomarFoto, btnGuardarCambios, btnEliminar;
    private ImageView imgFotoPreview;

    private RefugiadoDAO refugiadoDAO;
    private Refugiado refugiadoActual;
    private String rutaFotoActual = "";
    private static final int REQUEST_CAMERA = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editar_refugiado);

        refugiadoDAO = new RefugiadoDAO(this);

        // Obtener el ID del refugiado desde el Intent
        long idRefugiado = getIntent().getLongExtra("id_refugiado", -1);
        if (idRefugiado == -1) {
            Toast.makeText(this, "Error: Refugiado no encontrado", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Cargar datos del refugiado
        refugiadoActual = refugiadoDAO.obtenerPorId(idRefugiado);
        if (refugiadoActual == null) {
            Toast.makeText(this, "Error: Refugiado no encontrado", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        cargarDatosRefugiado();
        setupListeners();
    }

    private void initViews() {
        etNombre = findViewById(R.id.etNombreEdit);
        etDiagnostico = findViewById(R.id.etDiagnosticoEdit);
        chkEsPaciente = findViewById(R.id.chkEsPacienteEdit);
        contenedorMedico = findViewById(R.id.contenedorMedicoEdit);
        spinnerUrgencia = findViewById(R.id.spinnerUrgenciaEdit);
        btnTomarFoto = findViewById(R.id.btnTomarFotoEdit);
        btnGuardarCambios = findViewById(R.id.btnGuardarCambios);
        btnEliminar = findViewById(R.id.btnEliminarRefugiado);
        imgFotoPreview = findViewById(R.id.imgFotoPreviewEdit);

        // Configurar spinner
        String[] opciones = {"BAJA", "MEDIA", "ALTA"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, opciones);
        spinnerUrgencia.setAdapter(adapter);
    }

    private void cargarDatosRefugiado() {
        etNombre.setText(refugiadoActual.getNombre());
        chkEsPaciente.setChecked(refugiadoActual.isEsPaciente());

        if (refugiadoActual.isEsPaciente()) {
            contenedorMedico.setVisibility(View.VISIBLE);
            etDiagnostico.setText(refugiadoActual.getDiagnostico());

            // Seleccionar la urgencia en el spinner
            String urgencia = refugiadoActual.getUrgencia();
            if (urgencia != null && !urgencia.equals("N/A")) {
                for (int i = 0; i < spinnerUrgencia.getCount(); i++) {
                    if (spinnerUrgencia.getItemAtPosition(i).toString().equals(urgencia)) {
                        spinnerUrgencia.setSelection(i);
                        break;
                    }
                }
            }
        } else {
            contenedorMedico.setVisibility(View.GONE);
        }

        // Cargar foto si existe
        if (refugiadoActual.getFotoUri() != null && !refugiadoActual.getFotoUri().isEmpty()) {
            File imgFile = new File(refugiadoActual.getFotoUri());
            if (imgFile.exists()) {
                Bitmap myBitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                imgFotoPreview.setImageBitmap(myBitmap);
                rutaFotoActual = refugiadoActual.getFotoUri();
            }
        }
    }

    private void setupListeners() {
        chkEsPaciente.setOnCheckedChangeListener((v, isChecked) -> {
            contenedorMedico.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (!isChecked) {
                etDiagnostico.setText("");
            }
        });

        btnTomarFoto.setOnClickListener(v -> abrirCamara());

        btnGuardarCambios.setOnClickListener(v -> guardarCambios());

        btnEliminar.setOnClickListener(v -> eliminarRefugiado());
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
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Error guardando foto", Toast.LENGTH_SHORT).show();
        }
    }

    private void guardarCambios() {
        String nombre = etNombre.getText().toString();
        if (nombre.isEmpty()) {
            etNombre.setError("Requerido");
            return;
        }

        // Actualizar objeto refugiado
        refugiadoActual.setNombre(nombre);
        refugiadoActual.setEsPaciente(chkEsPaciente.isChecked());

        if (chkEsPaciente.isChecked()) {
            refugiadoActual.setDiagnostico(etDiagnostico.getText().toString());
            refugiadoActual.setUrgencia(spinnerUrgencia.getSelectedItem().toString());
        } else {
            refugiadoActual.setDiagnostico("N/A");
            refugiadoActual.setUrgencia("N/A");
        }

        // Actualizar foto si se tomó una nueva
        if (!rutaFotoActual.isEmpty()) {
            refugiadoActual.setFotoUri(rutaFotoActual);
        }

        // Guardar en base de datos
        int filasAfectadas = refugiadoDAO.actualizar(refugiadoActual);
        if (filasAfectadas > 0) {
            Toast.makeText(this, "Cambios guardados correctamente", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Error al guardar cambios", Toast.LENGTH_SHORT).show();
        }
    }

    private void eliminarRefugiado() {
        int filasAfectadas = refugiadoDAO.eliminar(refugiadoActual.getId());
        if (filasAfectadas > 0) {
            Toast.makeText(this, "Refugiado eliminado", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Error al eliminar refugiado", Toast.LENGTH_SHORT).show();
        }
    }
}