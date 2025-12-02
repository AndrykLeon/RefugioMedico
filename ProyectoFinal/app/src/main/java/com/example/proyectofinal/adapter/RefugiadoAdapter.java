package com.example.proyectofinal.adapter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

// Importante: Importa R de tu paquete principal
import com.example.proyectofinal.EditarRefugiadoActivity;
import com.example.proyectofinal.R;
import com.example.proyectofinal.DetallesRefugiado; // Importamos la nueva clase
import com.example.proyectofinal.model.Refugiado;

import java.io.File;
import java.util.ArrayList;

public class RefugiadoAdapter extends RecyclerView.Adapter<RefugiadoAdapter.ViewHolder> {

    private ArrayList<Refugiado> lista;
    private Context context;

    public RefugiadoAdapter(ArrayList<Refugiado> lista, Context context) {
        this.lista = lista;
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_refugiado, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Refugiado r = lista.get(position);

        holder.tvNombre.setText(r.getNombre());

        if (r.isEsPaciente()) {
            holder.tvEstado.setText("Paciente: " + r.getDiagnostico());
            holder.tvUrgencia.setText(r.getUrgencia());
            holder.tvUrgencia.setVisibility(View.VISIBLE);

            if (r.getUrgencia().equals("ALTA")) {
                holder.tvUrgencia.setTextColor(context.getResources().getColor(R.color.error));
            } else {
                holder.tvUrgencia.setTextColor(context.getResources().getColor(R.color.primary_variant));
            }
        } else {
            holder.tvEstado.setText("Refugiado (Estado Sano)");
            holder.tvUrgencia.setVisibility(View.GONE);
        }
        if (r.getFotoUri() != null && !r.getFotoUri().isEmpty()) {
            File imgFile = new File(r.getFotoUri());
            if (imgFile.exists()) {
                Bitmap myBitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                holder.imgFoto.setImageBitmap(myBitmap);
            } else {
                holder.imgFoto.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            holder.imgFoto.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetallesRefugiado.class);
            intent.putExtra("id_refugiado", r.getId());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvEstado, tvUrgencia;
        ImageView imgFoto;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombreItem);
            tvEstado = itemView.findViewById(R.id.tvEstadoItem);
            tvUrgencia = itemView.findViewById(R.id.tvUrgenciaItem);
            imgFoto = itemView.findViewById(R.id.imgFotoItem);
        }
    }
}