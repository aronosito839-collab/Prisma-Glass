package com.prismaglass.browser;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Iconos reales de cada sitio: descarga el icono oficial en grande
 * (servicio de favicons con tamano 128 y, si falla, el apple-touch-icon
 * del propio dominio), con cache en memoria y en disco. El monograma
 * que haya detras solo se ve si la descarga falla de verdad.
 */
public final class FaviconLoader {
    private static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    private static final Map<String, Bitmap> MEM = new ConcurrentHashMap<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private FaviconLoader() { }

    public static String hostOf(String url) {
        if (url == null) return null;
        try {
            String host = Uri.parse(url).getHost();
            if (host == null || host.isEmpty()) return null;
            host = host.toLowerCase(java.util.Locale.US);
            if (host.startsWith("www.")) host = host.substring(4);
            if (host.startsWith("m.")) host = host.substring(2);
            if (host.startsWith("mobile.")) host = host.substring(7);
            return host;
        } catch (Exception e) {
            return null;
        }
    }

    /** Carga el icono real del sitio en la vista; tag = host para no mezclar. */
    public static void load(Context ctx, ImageView view, String url) {
        final String host = hostOf(url);
        if (host == null) { view.setVisibility(android.view.View.GONE); return; }
        view.setTag(host);
        Bitmap cached = MEM.get(host);
        if (cached != null) {
            view.setImageBitmap(cached);
            view.setVisibility(android.view.View.VISIBLE);
            return;
        }
        final Context app = ctx.getApplicationContext();
        POOL.execute(() -> {
            Bitmap bmp = fromDisk(app, host);
            if (bmp == null) bmp = download(host);
            if (bmp != null) {
                MEM.put(host, bmp);
                toDisk(app, host, bmp);
            }
            final Bitmap result = bmp;
            MAIN.post(() -> {
                if (result != null && host.equals(view.getTag())) {
                    view.setImageBitmap(result);
                    view.setVisibility(android.view.View.VISIBLE);
                }
            });
        });
    }

    private static File cacheFile(Context ctx, String host) {
        File dir = new File(ctx.getFilesDir(), "favicons");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, host.replaceAll("[^a-z0-9.-]", "_") + ".png");
    }

    private static Bitmap fromDisk(Context ctx, String host) {
        try {
            File f = cacheFile(ctx, host);
            if (!f.exists()) return null;
            // Refresca iconos de mas de 30 dias en segundo plano la proxima vez.
            Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
            return (b != null && b.getWidth() >= 16) ? b : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static void toDisk(Context ctx, String host, Bitmap bmp) {
        try (FileOutputStream out = new FileOutputStream(cacheFile(ctx, host))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (Exception ignored) { }
    }

    private static Bitmap download(String host) {
        String[] candidates = {
                "https://www.google.com/s2/favicons?domain=" + host + "&sz=128",
                "https://" + host + "/apple-touch-icon.png",
                "https://" + host + "/apple-touch-icon-precomposed.png",
                "https://icons.duckduckgo.com/ip3/" + host + ".ico",
        };
        for (String candidate : candidates) {
            Bitmap b = fetch(candidate);
            if (b != null && b.getWidth() >= 24 && b.getHeight() >= 24) return b;
        }
        return null;
    }

    private static Bitmap fetch(String url) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Mobile Safari/537.36");
            if (conn.getResponseCode() != 200) return null;
            try (InputStream in = conn.getInputStream()) {
                return BitmapFactory.decodeStream(in);
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
