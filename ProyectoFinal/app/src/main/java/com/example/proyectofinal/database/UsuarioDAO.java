package com.example.proyectofinal.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.example.proyectofinal.model.Usuario;

public class UsuarioDAO {
    private DBHelper dbHelper;

    public UsuarioDAO(Context context) {
        dbHelper = new DBHelper(context);
    }

    public boolean login(String usernameEntrada, String passwordEntrada) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT * FROM " + DBHelper.tablaUsuarios +
                        " WHERE " + DBHelper.username + "=? AND " + DBHelper.password + "=?",
                new String[]{usernameEntrada, passwordEntrada});

        boolean loginExitoso = false;
        if (cursor.moveToFirst()) {
            loginExitoso = true;
        }
        cursor.close();
        db.close();
        return loginExitoso;
    }

    public long registrarUsuario(Usuario usuario) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(DBHelper.nombreCompleto, usuario.getNombreCompleto());
        values.put(DBHelper.username, usuario.getUsername());
        values.put(DBHelper.password, usuario.getPassword());

        long id = db.insert(DBHelper.tablaUsuarios, null, values);
        db.close();
        return id;
    }
}