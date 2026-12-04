package br.vet.mapa;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Persistência em SQLite (arquivo mapavet.db na área privada do app).
 * Tabela única "items": (collection, id) -> json.
 * Coleções: patients, prescriptions, schedules, records, settings.
 */
public class DbBridge {

    private final Context ctx;
    private final Helper helper;

    DbBridge(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.helper = new Helper(this.ctx);
    }

    static class Helper extends SQLiteOpenHelper {
        Helper(Context c) { super(c, "mapavet.db", null, 1); }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE items (" +
                    "collection TEXT NOT NULL, " +
                    "id TEXT NOT NULL, " +
                    "json TEXT NOT NULL, " +
                    "updated_at INTEGER NOT NULL, " +
                    "PRIMARY KEY (collection, id))");
            db.execSQL("CREATE INDEX idx_items_collection ON items(collection)");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldV, int newV) { }
    }

    @JavascriptInterface
    public String all(String collection) {
        StringBuilder sb = new StringBuilder("[");
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT json FROM items WHERE collection = ?", new String[]{collection})) {
            boolean first = true;
            while (c.moveToNext()) {
                if (!first) sb.append(',');
                sb.append(c.getString(0));
                first = false;
            }
        }
        return sb.append(']').toString();
    }

    @JavascriptInterface
    public void putMany(String collection, String jsonArray) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            JSONArray arr = new JSONArray(jsonArray);
            long now = System.currentTimeMillis();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                ContentValues cv = new ContentValues();
                cv.put("collection", collection);
                cv.put("id", o.getString("id"));
                cv.put("json", o.toString());
                cv.put("updated_at", now);
                db.insertWithOnConflict("items", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            db.endTransaction();
        }
    }

    @JavascriptInterface
    public void delMany(String collection, String jsonIds) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            JSONArray arr = new JSONArray(jsonIds);
            for (int i = 0; i < arr.length(); i++) {
                db.delete("items", "collection = ? AND id = ?", new String[]{collection, arr.getString(i)});
            }
            db.setTransactionSuccessful();
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            db.endTransaction();
        }
    }

    /** versionCode do app instalado (= número do build no GitHub). */
    @JavascriptInterface
    public int versionCode() {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? (int) pi.getLongVersionCode() : pi.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /** Abre um link no navegador (usado para baixar a atualização). */
    @JavascriptInterface
    public void openUrl(String url) {
        if (url == null || !url.startsWith("https://")) return;
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(i);
    }

    /** Salva um arquivo de texto (backup) na pasta Download/MapaVet. Retorna mensagem para o usuário. */
    @JavascriptInterface
    public String saveFile(String name, String content) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
                cv.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MapaVet");
                Uri uri = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) throw new Exception("sem acesso a Downloads");
                try (OutputStream os = ctx.getContentResolver().openOutputStream(uri)) {
                    if (os == null) throw new Exception("falha ao abrir arquivo");
                    os.write(bytes);
                }
                return "Backup salvo em Download/MapaVet/" + name;
            } else {
                File dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                if (dir == null) dir = ctx.getFilesDir();
                File f = new File(dir, name);
                try (FileOutputStream fos = new FileOutputStream(f)) { fos.write(bytes); }
                return "Backup salvo em " + f.getAbsolutePath();
            }
        } catch (Exception e) {
            return "Erro ao salvar backup: " + e.getMessage();
        }
    }
}
