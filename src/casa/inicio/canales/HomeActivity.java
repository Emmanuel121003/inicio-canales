package casa.inicio.canales;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;
import android.os.LocaleList;
import android.provider.Settings;
import android.view.View;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends Activity {
    private HomeView view;
    private LocaleList locales;
    private final ExecutorService loader = Executors.newSingleThreadExecutor();

    private final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { reload(); }
    };
    private final BroadcastReceiver clock = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { view.invalidate(); }
    };
    private static final int PHOTO = 1, PHOTO_SIZE = 256;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(null);
        view = new HomeView(this);
        locales = getResources().getConfiguration().getLocales();
        setContentView(view);
        view.requestFocus();
        IntentFilter f = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(packages, f);
        reload();
    }

    /** Al cambiar el idioma de la tele, los nombres de las apps se vuelven a leer. */
    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (c.getLocales().equals(locales)) return;
        locales = c.getLocales();
        reload();
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(clock, f);
        loadPhoto();
    }

    @Override protected void onStop() {
        super.onStop();
        unregisterReceiver(clock);
    }

    @Override protected void onDestroy() {
        unregisterReceiver(packages);
        loader.shutdownNow();
        super.onDestroy();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.hasCategory(Intent.CATEGORY_HOME)) view.goHome();
    }

    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override public void onBackPressed() { }   // Es el inicio: no hay a dónde volver.

    private void reload() {
        if (loader.isShutdown()) return;
        int w = Math.round(HomeView.TILE_W * view.scale() * 1.1f), h = Math.round(HomeView.TILE_H * view.scale() * 1.1f);
        loader.execute(() -> {
            List<App> all = App.loadAll(this, w, h);
            Bitmap store = App.storeIcon(this);
            runOnUiThread(() -> view.setApps(all, store));
        });
    }

    // ---- Foto de la cuenta: Android no deja leer la de Google, así que es una imagen elegida o copiada aquí ----

    private File photoFile() {
        File dir = getExternalFilesDir(null);
        return dir == null ? null : new File(dir, "cuenta.jpg");
    }

    private void loadPhoto() {
        if (loader.isShutdown()) return;
        loader.execute(() -> {
            File f = photoFile();
            Bitmap b = null;
            if (f != null && f.exists()) {
                try (InputStream bounds = new FileInputStream(f); InputStream in = new FileInputStream(f)) {
                    b = square(bounds, in);
                } catch (IOException | RuntimeException | OutOfMemoryError e) { b = null; }
            }
            final Bitmap done = b;
            runOnUiThread(() -> view.setPhoto(done));
        });
    }

    /** Lee una imagen de cualquier tamaño sin gastar memoria y la deja cuadrada. */
    private static Bitmap square(InputStream bounds, InputStream in) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeStream(bounds, null, o);
        o.inJustDecodeBounds = false;
        for (o.inSampleSize = 1; Math.min(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= PHOTO_SIZE; ) o.inSampleSize *= 2;
        Bitmap b = BitmapFactory.decodeStream(in, null, o);
        if (b == null) return null;
        int n = Math.min(b.getWidth(), b.getHeight());
        Matrix m = new Matrix();
        m.setScale(PHOTO_SIZE / (float) n, PHOTO_SIZE / (float) n);
        return Bitmap.createBitmap(b, (b.getWidth() - n) / 2, (b.getHeight() - n) / 2, n, n, m, true);
    }

    void pickPhoto() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
                    .addCategory(Intent.CATEGORY_OPENABLE), PHOTO);
        } catch (RuntimeException e) {
            Toast.makeText(this, R.string.no_picker, Toast.LENGTH_LONG).show();
        }
    }

    void removePhoto() {
        File f = photoFile();
        if (f != null) f.delete();
        loadPhoto();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request != PHOTO || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        loader.execute(() -> {
            boolean ok = false;
            File f = photoFile();
            try (InputStream bounds = getContentResolver().openInputStream(uri);
                    InputStream in = getContentResolver().openInputStream(uri)) {
                Bitmap b = square(bounds, in);
                if (b != null && f != null) {
                    f.delete();
                    try (OutputStream out = new FileOutputStream(f)) { ok = b.compress(Bitmap.CompressFormat.JPEG, 92, out); }
                }
            } catch (IOException | RuntimeException | OutOfMemoryError e) { ok = false; }
            final boolean saved = ok;
            runOnUiThread(() -> {
                if (!saved) Toast.makeText(this, R.string.bad_photo, Toast.LENGTH_LONG).show();
                loadPhoto();
            });
        });
    }

    // ---- Abrir cosas --------------------------------------------------------------------------------------

    void openStore() {
        Intent i = getPackageManager().getLeanbackLaunchIntentForPackage(App.STORE);
        if (i == null) i = getPackageManager().getLaunchIntentForPackage(App.STORE);
        if (i == null) Toast.makeText(this, R.string.no_store, Toast.LENGTH_LONG).show();
        else start(i);
    }

    /** Las cuentas de la tele; si el sistema no tiene esa pantalla, los ajustes. */
    void openAccounts() {
        Intent i = new Intent(Settings.ACTION_SYNC_SETTINGS);
        start(i.resolveActivity(getPackageManager()) != null ? i : new Intent(Settings.ACTION_SETTINGS));
    }

    void open(App a) {
        start(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.component)
                .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
    }

    void info(App a) { start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg))); }

    void open(String action) { start(new Intent(action)); }

    /** La pantalla de inicio que traía la caja; sigue instalada. */
    void openOriginal() {
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(q, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || pkg.contains("settings") || r.priority < 0) continue;
            start(new Intent(Intent.ACTION_MAIN).setClassName(pkg, r.activityInfo.name));
            return;
        }
        Toast.makeText(this, R.string.no_original, Toast.LENGTH_LONG).show();
    }

    /** Android pide confirmación; al quitarlo, el botón Inicio vuelve al original. */
    void uninstall() { start(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + getPackageName()))); }

    private void start(Intent i) {
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_LONG).show();
        }
    }
}
