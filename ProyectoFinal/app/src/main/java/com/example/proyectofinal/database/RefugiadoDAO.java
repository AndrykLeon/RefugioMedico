package com.example.proyectofinal.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.proyectofinal.model.Refugiado;

import java.util.ArrayList;

public class RefugiadoDAO {
    private DBHelper dbHelper;

    public RefugiadoDAO(Context context) {
        dbHelper = new DBHelper(context);
    }

    public long insertar(Refugiado refugiado) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(DBHelper.nombre, refugiado.getNombre());

        values.put(DBHelper.esPaciente, refugiado.isEsPaciente() ? 1 : 0);
        values.put(DBHelper.diagnostico, refugiado.getDiagnostico());
        values.put(DBHelper.urgencia, refugiado.getUrgencia());
        values.put(DBHelper.fotoUri, refugiado.getFotoUri());
        values.put(DBHelper.fechaRegistro, System.currentTimeMillis());

        values.put(DBHelper.fkRefugioId, refugiado.getRefugioId());

        long id = db.insert(DBHelper.tablaRefugiados, null, values);
        db.close();
        return id;
    }


    public ArrayList<Refugiado> obtenerPorRefugio(long refugioIdSeleccionado) {
        ArrayList<Refugiado> lista = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();


        String selection = DBHelper.fkRefugioId + " = ?";
        String[] selectionArgs = { String.valueOf(refugioIdSeleccionado) };

        String orderBy = DBHelper.fechaRegistro + " DESC";

        Cursor cursor = db.query(
                DBHelper.tablaRefugiados,
                null,
                selection,
                selectionArgs,
                null,
                null,
                orderBy
        );

        if (cursor.moveToFirst()) {
            do {
                Refugiado r = mapearCursorARefugiado(cursor);
                lista.add(r);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return lista;
    }


    public Refugiado obtenerPorId(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DBHelper.tablaRefugiados,
                null,
                DBHelper.id + "=?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null
        );

        Refugiado r = null;
        if (cursor.moveToFirst()) {
            r = mapearCursorARefugiado(cursor);
        }

        cursor.close();
        db.close();
        return r;
    }

    private Refugiado mapearCursorARefugiado(Cursor cursor) {
        Refugiado r = new Refugiado();

        r.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DBHelper.id)));
        r.setNombre(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.nombre)));
        r.setEsPaciente(cursor.getInt(cursor.getColumnIndexOrThrow(DBHelper.esPaciente)) == 1);
        r.setDiagnostico(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.diagnostico)));
        r.setUrgencia(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.urgencia)));
        r.setFotoUri(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.fotoUri)));
        r.setFechaRegistro(cursor.getLong(cursor.getColumnIndexOrThrow(DBHelper.fechaRegistro)));
        r.setRefugioId(cursor.getLong(cursor.getColumnIndexOrThrow(DBHelper.fkRefugioId)));
        return r;
    }

    public boolean existeRefugiado(String nombre, long refugioId, long fechaRegistro) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = DBHelper.nombre + " = ? AND " +
                DBHelper.fkRefugioId + " = ? AND " +
                DBHelper.fechaRegistro + " = ?";
        String[] selectionArgs = { nombre, String.valueOf(refugioId), String.valueOf(fechaRegistro) };

        Cursor cursor = db.query(
                DBHelper.tablaRefugiados,
                null,
                selection,
                selectionArgs,
                null,
                null,
                null
        );

        boolean existe = cursor.getCount() > 0;
        cursor.close();
        db.close();
        return existe;
    }
    public int actualizar(Refugiado refugiado) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(DBHelper.nombre, refugiado.getNombre());
        values.put(DBHelper.esPaciente, refugiado.isEsPaciente() ? 1 : 0);
        values.put(DBHelper.diagnostico, refugiado.getDiagnostico());
        values.put(DBHelper.urgencia, refugiado.getUrgencia());
        values.put(DBHelper.fotoUri, refugiado.getFotoUri());

        int filasAfectadas = db.update(DBHelper.tablaRefugiados, values,
                DBHelper.id + " = ?",
                new String[]{String.valueOf(refugiado.getId())});
        db.close();
        return filasAfectadas;
    }

    public int eliminar(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int filasAfectadas = db.delete(DBHelper.tablaRefugiados,
                DBHelper.id + " = ?",
                new String[]{String.valueOf(id)});
        db.close();
        return filasAfectadas;
    }
    public int eliminarPorRefugio(long refugioId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int filasAfectadas = db.delete(DBHelper.tablaRefugiados,
                DBHelper.fkRefugioId + " = ?",
                new String[]{String.valueOf(refugioId)});
        db.close();
        return filasAfectadas;
    }
}