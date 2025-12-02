package com.example.proyectofinal.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.example.proyectofinal.model.Refugio;
import java.util.ArrayList;

public class RefugioDAO {
    private DBHelper dbHelper;

    public RefugioDAO(Context context) {
        dbHelper = new DBHelper(context);
    }

    public long crearRefugio(Refugio refugio) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DBHelper.refugioNombre, refugio.getNombre());
        values.put(DBHelper.refugioLat, refugio.getLatitud());
        values.put(DBHelper.refugioLong, refugio.getLongitud());
        long id = db.insert(DBHelper.tablaRefugios, null, values);
        db.close();
        return id;
    }

    public ArrayList<Refugio> obtenerTodos() {
        ArrayList<Refugio> lista = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + DBHelper.tablaRefugios, null);
        if (cursor.moveToFirst()) {
            do {
                Refugio r = new Refugio();
                r.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DBHelper.refugioId)));
                r.setNombre(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.refugioNombre)));
                r.setLatitud(cursor.getDouble(cursor.getColumnIndexOrThrow(DBHelper.refugioLat)));
                r.setLongitud(cursor.getDouble(cursor.getColumnIndexOrThrow(DBHelper.refugioLong)));
                lista.add(r);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return lista;
    }
}