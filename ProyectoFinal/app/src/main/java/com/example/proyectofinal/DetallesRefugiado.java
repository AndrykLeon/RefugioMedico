package com.example.proyectofinal;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.proyectofinal.database.RefugiadoDAO;
import com.example.proyectofinal.model.Refugiado;

import java.io.File;

public class DetallesRefugiado extends AppCompatActivity {

    private ImageView imgFoto;
    private TextView tvNombre, tvDiagnostico, tvUrgencia;
    private Button btnTraslado, btnEditar, btnEliminar;
    private CardView cardDiagnostico;

    private RefugiadoDAO dao;
    private Refugiado refugiadoActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalles_refugiado);

        imgFoto = findViewById(R.id.imgDetalleFoto);
        tvNombre = findViewById(R.id.tvDetalleNombre);
        tvDiagnostico = findViewById(R.id.tvDetalleDiagnostico);
        tvUrgencia = findViewById(R.id.tvDetalleUrgencia);
        btnTraslado = findViewById(R.id.btnSolicitarTraslado);
        btnEditar = findViewById(R.id.btnEditarRefugiado);
        btnEliminar = findViewById(R.id.btnEliminarRefugiado);
        cardDiagnostico = findViewById(R.id.cardDiagnostico);

        dao = new RefugiadoDAO(this);

        long id = getIntent().getLongExtra("id_refugiado", -1);

        if (id != -1) {
            cargarDatos(id);
        } else {
            Toast.makeText(this, "Error: No se encontró el refugiado", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnTraslado.setOnClickListener(v -> enviarCorreoTraslado());
        btnEditar.setOnClickListener(v -> editarRefugiado());
        btnEliminar.setOnClickListener(v -> eliminarRefugiado());
    }

    private void cargarDatos(long id) {
        refugiadoActual = dao.obtenerPorId(id);

        if (refugiadoActual == null) return;

        tvNombre.setText(refugiadoActual.getNombre());

        if (refugiadoActual.getFotoUri() != null) {
            File imgFile = new File(refugiadoActual.getFotoUri());
            if (imgFile.exists()) {
                Bitmap myBitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                imgFoto.setImageBitmap(myBitmap);
            }
        }

        if (refugiadoActual.isEsPaciente()) {
            cardDiagnostico.setVisibility(View.VISIBLE);
            tvDiagnostico.setText(refugiadoActual.getDiagnostico());
            tvUrgencia.setText("NIVEL DE URGENCIA: " + refugiadoActual.getUrgencia());
            btnTraslado.setVisibility(View.VISIBLE);
        } else {
            cardDiagnostico.setVisibility(View.GONE);
            btnTraslado.setVisibility(View.GONE);
            tvNombre.append("\n(Estado: Sano)");
        }
    }

    private void enviarCorreoTraslado() {
        if (!refugiadoActual.isEsPaciente()) {
            Toast.makeText(this, "Solo se pueden solicitar traslados para pacientes", Toast.LENGTH_SHORT).show();
            return;
        }

        String contenidoCorreo = generarContenidoCorreoCompleto();

        try {
            Intent emailIntent = new Intent(Intent.ACTION_SEND);
            emailIntent.setType("text/plain");
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "SOLICITUD URGENTE DE TRASLADO MÉDICO: " + refugiadoActual.getNombre());
            emailIntent.putExtra(Intent.EXTRA_TEXT, contenidoCorreo);

            startActivity(Intent.createChooser(emailIntent, "Seleccionar aplicación de correo"));

        } catch (Exception e) {
            Toast.makeText(this, "Error al preparar correo: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    private String generarContenidoCorreoCompleto() {
        StringBuilder contenido = new StringBuilder();

        contenido.append("Estimado equipo médico,\n\n");
        contenido.append("Se solicita URGENTEMENTE el traslado de un refugiado que requiere atención médica especializada.\n\n");

        // Información del paciente (adaptando la metodología de generar contenido)
        contenido.append("INFORMACIÓN DEL PACIENTE:\n");
        contenido.append("=======================\n");
        contenido.append("• Nombre: ").append(refugiadoActual.getNombre()).append("\n");
        contenido.append("• Diagnóstico: ").append(refugiadoActual.getDiagnostico()).append("\n");
        contenido.append("• Nivel de Urgencia: ").append(refugiadoActual.getUrgencia()).append("\n");
        contenido.append("• Fecha de Registro: ").append(new java.util.Date(refugiadoActual.getFechaRegistro())).append("\n");
        contenido.append("• ID Refugio: ").append(refugiadoActual.getRefugioId()).append("\n\n");

        contenido.append("Este paciente requiere traslado URGENTE a un centro médico especializado.\n");
        contenido.append("Por favor, coordinar el transporte y la recepción con el equipo del refugio.\n\n");
        contenido.append("¡Agradecemos su pronta atención!\n\n");
        contenido.append("Atentamente,\n");
        contenido.append("Equipo de Refugio Médico\n\n");
        contenido.append("---\n");
        contenido.append("Enviado desde App Refugio Médico\n");
        contenido.append("Fecha: ").append(new java.util.Date()).append("\n");

        return contenido.toString();
    }

    private void editarRefugiado() {
        Intent intent = new Intent(this, EditarRefugiadoActivity.class);
        intent.putExtra("id_refugiado", refugiadoActual.getId());
        startActivityForResult(intent, 1);
    }

    private void eliminarRefugiado() {
        int filasAfectadas = dao.eliminar(refugiadoActual.getId());
        if (filasAfectadas > 0) {
            Toast.makeText(this, "Refugiado eliminado", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Error al eliminar refugiado", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1 && resultCode == RESULT_OK) {
            cargarDatos(refugiadoActual.getId());
            Toast.makeText(this, "Cambios guardados", Toast.LENGTH_SHORT).show();
        }
    }
}