package com.example.proyectofinal.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import androidx.annotation.Nullable;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "refugiomedico.db";
    private static final int DATABASE_VERSION = 6;

    // Tabla Refugios
    public static final String tablaRefugios = "refugios";
    public static final String refugioId = "id";
    public static final String refugioNombre = "nombre";
    public static final String refugioLat = "latitud";
    public static final String refugioLong = "longitud";

    // Tabla Refugiados
    public static final String tablaRefugiados = "refugiados";
    public static final String id = "id";
    public static final String nombre = "nombre";
    public static final String esPaciente = "esPaciente";
    public static final String diagnostico = "diagnostico";
    public static final String urgencia = "urgencia";
    public static final String fotoUri = "fotoUri";
    public static final String fechaRegistro = "fechaRegistro";
    public static final String fkRefugioId = "refugio_id";

    public static final String userId = "id";

    public static final String tablaUsuarios = "usuarios";
    public static final String nombreCompleto = "nombreCompleto";
    public static final String username = "username";
    public static final String password = "password";

    public DBHelper(@Nullable Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String crearRefugios = "CREATE TABLE " + tablaRefugios + " (" +
                refugioId + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                refugioNombre + " TEXT NOT NULL, " +
                refugioLat + " REAL, " +
                refugioLong + " REAL)";
        db.execSQL(crearRefugios);

        String crearRefugiados = "CREATE TABLE " + tablaRefugiados + " (" +
                id + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                nombre + " TEXT NOT NULL, " +
                esPaciente + " INTEGER, " +
                diagnostico + " TEXT, " +
                urgencia + " TEXT, " +
                fotoUri + " TEXT, " +
                fechaRegistro + " INTEGER, " +
                fkRefugioId + " INTEGER)";
        db.execSQL(crearRefugiados);

        String crearUsuarios = "CREATE TABLE " + tablaUsuarios + " (" +
                userId + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                nombreCompleto + " TEXT, " +
                username + " TEXT UNIQUE, " +
                password + " TEXT)";
        db.execSQL(crearUsuarios);

        // Creación de un Usuario Admin por defecto para pruebas
        ContentValues values = new ContentValues();
        values.put(nombreCompleto, "Administrador");
        values.put(username, "admin");
        values.put(password, "1234");
        db.insert(tablaUsuarios, null, values);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + tablaRefugiados);
        db.execSQL("DROP TABLE IF EXISTS " + tablaUsuarios);
        db.execSQL("DROP TABLE IF EXISTS " + tablaRefugios);
        onCreate(db);
    }
}