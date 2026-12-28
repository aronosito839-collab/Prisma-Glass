package com.prismaglass.browser;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Compatibilidad PARCIAL y honesta con extensiones de Chrome.
 * WebView no soporta extensiones completas: aquí se importan .zip/.crx
 * con manifest.json y se ejecutan sus content_scripts (js/css según
 * matches) con un shim básico chrome.runtime/storage/tabs persistente.
 * No hay background/service worker, popup ni APIs completas: muchas
 * extensiones no funcionarán o lo harán a medias.
 */
public final class ChromeExtensions {
    private ChromeExtensions() { }

    private static File rootDir(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "chrome_ext");
        dir.mkdirs();
        return dir;
    }

    public static JSONArray list(SharedPreferences prefs) {
        try {
            return new JSONArray(prefs.getString("chrome_exts", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static void saveList(SharedPreferences prefs, JSONArray arr) {
        prefs.edit().putString("chrome_exts", arr.toString()).apply();
    }

    /** Importa un .zip/.crx. Devuelve el nombre o lanza con mensaje claro. */
    public static String importFrom(Context ctx, SharedPreferences prefs, InputStream in)
            throws Exception {
        byte[] data = readAll(in, 24 * 1024 * 1024);
        int zipStart = findZipStart(data);
        if (zipStart < 0) throw new Exception("No parece un .zip ni un .crx válido");
        String id = "ext" + Long.toHexString(System.currentTimeMillis());
        File dir = new File(rootDir(ctx), id);
        dir.mkdirs();
        String manifestText = null;
        int files = 0;
        try (ZipInputStream zip = new ZipInputStream(
                new java.io.ByteArrayInputStream(data, zipStart, data.length - zipStart))) {
            ZipEntry entry;
            byte[] buf = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                if (++files > 600) throw new Exception("Demasiados archivos en la extensión");
                String name = entry.getName().replace('\\', '/');
                if (name.startsWith("/") || name.contains("../")) continue;
                File out = new File(dir, name);
                if (!out.getCanonicalPath().startsWith(dir.getCanonicalPath())) continue;
                if (entry.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                out.getParentFile().mkdirs();
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                int n;
                long total = 0;
                while ((n = zip.read(buf)) > 0) {
                    total += n;
                    if (total > 12 * 1024 * 1024) throw new Exception("Archivo demasiado grande: " + name);
                    bos.write(buf, 0, n);
                }
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(bos.toByteArray());
                }
                if (name.equals("manifest.json") || name.endsWith("/manifest.json")) {
                    if (manifestText == null || name.equals("manifest.json")) {
                        manifestText = new String(bos.toByteArray(), StandardCharsets.UTF_8);
                        if (name.contains("/")) {
                            // manifest en subcarpeta: esa es la raíz real
                            String prefix = name.substring(0, name.length() - "manifest.json".length());
                            prefs.edit().putString("chrome_ext_root_" + id, prefix).apply();
                        }
                    }
                }
            }
        }
        if (manifestText == null) {
            deleteRec(dir);
            throw new Exception("No tiene manifest.json: no es una extensión de Chrome");
        }
        JSONObject manifest = new JSONObject(manifestText);
        String rootPrefix = prefs.getString("chrome_ext_root_" + id, "");
        String name = resolveMessage(ctx, dir, rootPrefix, manifest.optString("name", "Extensión"));
        JSONObject meta = new JSONObject();
        meta.put("id", id);
        meta.put("name", name);
        meta.put("version", manifest.optString("version", ""));
        meta.put("desc", resolveMessage(ctx, dir, rootPrefix, manifest.optString("description", "")));
        meta.put("enabled", true);
        meta.put("root", rootPrefix);
        JSONArray perms = new JSONArray();
        JSONArray rawPerms = manifest.optJSONArray("permissions");
        if (rawPerms != null) for (int i = 0; i < rawPerms.length(); i++) perms.put(rawPerms.optString(i));
        JSONArray hostPerms = manifest.optJSONArray("host_permissions");
        if (hostPerms != null) for (int i = 0; i < hostPerms.length(); i++) perms.put(hostPerms.optString(i));
        meta.put("permissions", perms);
        JSONArray scripts = new JSONArray();
        JSONArray rawScripts = manifest.optJSONArray("content_scripts");
        if (rawScripts != null) {
            for (int i = 0; i < rawScripts.length(); i++) {
                JSONObject cs = rawScripts.optJSONObject(i);
                if (cs == null) continue;
                JSONObject out = new JSONObject();
                out.put("matches", cs.optJSONArray("matches") == null
                        ? new JSONArray().put("<all_urls>") : cs.optJSONArray("matches"));
                out.put("js", cs.optJSONArray("js") == null ? new JSONArray() : cs.optJSONArray("js"));
                out.put("css", cs.optJSONArray("css") == null ? new JSONArray() : cs.optJSONArray("css"));
                scripts.put(out);
            }
        }
        meta.put("content_scripts", scripts);
        JSONObject icons = manifest.optJSONObject("icons");
        if (icons != null && icons.length() > 0) {
            String best = "";
            java.util.Iterator<String> keys = icons.keys();
            while (keys.hasNext()) best = icons.optString(keys.next(), best);
            meta.put("icon", best);
        }
        JSONArray arr = list(prefs);
        arr.put(meta);
        saveList(prefs, arr);
        return name;
    }

    public static void setEnabled(SharedPreferences prefs, String id, boolean enabled) {
        JSONArray arr = list(prefs);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) {
                try { o.put("enabled", enabled); } catch (Exception ignored) { }
            }
        }
        saveList(prefs, arr);
    }

    public static void remove(Context ctx, SharedPreferences prefs, String id) {
        JSONArray arr = list(prefs);
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && !id.equals(o.optString("id"))) out.put(o);
        }
        saveList(prefs, out);
        deleteRec(new File(rootDir(ctx), id));
        prefs.edit().remove("chrome_ext_storage_" + id)
                .remove("chrome_ext_root_" + id).apply();
    }

    public static Bitmap icon(Context ctx, JSONObject meta) {
        String icon = meta.optString("icon", "");
        if (icon.isEmpty()) return null;
        File f = new File(new File(rootDir(ctx), meta.optString("id")),
                meta.optString("root", "") + icon);
        if (!f.exists()) return null;
        return BitmapFactory.decodeFile(f.getAbsolutePath());
    }

    /** JS a inyectar en una página: shim + content scripts que coinciden. */
    public static String injectionJs(Context ctx, SharedPreferences prefs, String url) {
        JSONArray arr = list(prefs);
        StringBuilder js = new StringBuilder();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject meta = arr.optJSONObject(i);
            if (meta == null || !meta.optBoolean("enabled", true)) continue;
            JSONArray scripts = meta.optJSONArray("content_scripts");
            if (scripts == null) continue;
            for (int j = 0; j < scripts.length(); j++) {
                JSONObject cs = scripts.optJSONObject(j);
                if (cs == null || !matchesAny(cs.optJSONArray("matches"), url)) continue;
                js.append(shim(meta));
                JSONArray cssFiles = cs.optJSONArray("css");
                if (cssFiles != null) {
                    for (int k = 0; k < cssFiles.length(); k++) {
                        String css = readFile(ctx, meta, cssFiles.optString(k));
                        if (css != null) {
                            js.append("(function(){var s=document.createElement('style');")
                                    .append("s.textContent=").append(JSONObject.quote(css)).append(";")
                                    .append("document.documentElement.appendChild(s);})();\n");
                        }
                    }
                }
                JSONArray jsFiles = cs.optJSONArray("js");
                if (jsFiles != null) {
                    for (int k = 0; k < jsFiles.length(); k++) {
                        String code = readFile(ctx, meta, jsFiles.optString(k));
                        if (code != null) {
                            js.append("(function(){try{\n").append(code)
                                    .append("\n}catch(e){console.log('Prisma ext',e);}})();\n");
                        }
                    }
                }
            }
        }
        return js.toString();
    }

    private static String shim(JSONObject meta) {
        String id = meta.optString("id");
        return "(function(){if(window.__prismaChromeShim)return;window.__prismaChromeShim=1;"
                + "var EXT=" + JSONObject.quote(id) + ";"
                + "function store(){try{return JSON.parse(PrismaExtBridge.getStorage(EXT)||'{}');}catch(e){return{};}}"
                + "function save(o){try{PrismaExtBridge.setStorage(EXT,JSON.stringify(o));}catch(e){}}"
                + "var area={get:function(keys,cb){var all=store(),out={};"
                + "if(!keys)out=all;else if(typeof keys==='string')out[keys]=all[keys];"
                + "else if(Array.isArray(keys))keys.forEach(function(k){out[k]=all[k];});"
                + "else Object.keys(keys).forEach(function(k){out[k]=k in all?all[k]:keys[k];});"
                + "if(cb)setTimeout(function(){cb(out);},0);return Promise.resolve(out);},"
                + "set:function(items,cb){var all=store();Object.assign(all,items);save(all);"
                + "if(cb)setTimeout(cb,0);return Promise.resolve();},"
                + "remove:function(keys,cb){var all=store();"
                + "(Array.isArray(keys)?keys:[keys]).forEach(function(k){delete all[k];});save(all);"
                + "if(cb)setTimeout(cb,0);return Promise.resolve();},"
                + "clear:function(cb){save({});if(cb)setTimeout(cb,0);return Promise.resolve();}};"
                + "window.chrome=window.chrome||{};"
                + "chrome.runtime={id:EXT,getManifest:function(){return{name:"
                + JSONObject.quote(meta.optString("name")) + ",version:"
                + JSONObject.quote(meta.optString("version")) + "};},"
                + "sendMessage:function(m,cb){if(cb)setTimeout(function(){cb(undefined);},0);},"
                + "onMessage:{addListener:function(){}},onInstalled:{addListener:function(){}},"
                + "getURL:function(p){return p;}};"
                + "chrome.storage={local:area,sync:area,session:area};"
                + "chrome.tabs={query:function(q,cb){var t=[{id:1,url:location.href,title:document.title,active:true}];"
                + "if(cb)setTimeout(function(){cb(t);},0);return Promise.resolve(t);},"
                + "create:function(o){if(o&&o.url)location.href=o.url;}};"
                + "chrome.i18n={getMessage:function(k){return k;}};"
                + "chrome.extension={getURL:function(p){return p;}};"
                + "})();\n";
    }

    static boolean matchesAny(JSONArray patterns, String url) {
        if (patterns == null || url == null) return false;
        for (int i = 0; i < patterns.length(); i++) {
            if (matches(patterns.optString(i), url)) return true;
        }
        return false;
    }

    static boolean matches(String pattern, String url) {
        if (pattern == null || pattern.isEmpty()) return false;
        if ("<all_urls>".equals(pattern)) return url.startsWith("http");
        // scheme://host/path con * comodín
        String regex = "^" + pattern
                .replace(".", "\\.")
                .replace("*://", "(https?|ftp)://")
                .replace("\\*\\.", "([^/]+\\.)?")
                .replace("*", ".*") + "$";
        try {
            return url.matches(regex);
        } catch (Exception e) {
            return false;
        }
    }

    private static String readFile(Context ctx, JSONObject meta, String rel) {
        try {
            File f = new File(new File(rootDir(ctx), meta.optString("id")),
                    meta.optString("root", "") + rel);
            if (!f.exists() || f.length() > 2 * 1024 * 1024) return null;
            return new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    private static String resolveMessage(Context ctx, File dir, String root, String value) {
        if (value == null || !value.startsWith("__MSG_")) return value == null ? "" : value;
        String key = value.substring(6, value.length() - 2);
        for (String loc : new String[]{"es", "en", "en_US"}) {
            try {
                File f = new File(dir, root + "_locales/" + loc + "/messages.json");
                if (!f.exists()) continue;
                JSONObject msgs = new JSONObject(new String(
                        java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
                JSONObject entry = msgs.optJSONObject(key);
                if (entry != null) return entry.optString("message", key);
            } catch (Exception ignored) { }
        }
        return key;
    }

    private static byte[] readAll(InputStream in, int max) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            bos.write(buf, 0, n);
            if (bos.size() > max) throw new Exception("Archivo demasiado grande (máx. 24 MB)");
        }
        return bos.toByteArray();
    }

    private static int findZipStart(byte[] data) {
        for (int i = 0; i + 4 <= Math.min(data.length, 4096); i++) {
            if (data[i] == 'P' && data[i + 1] == 'K' && data[i + 2] == 3 && data[i + 3] == 4) return i;
        }
        return -1;
    }

    private static void deleteRec(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRec(k);
        f.delete();
    }

    public static List<String> permissionsOf(JSONObject meta) {
        List<String> out = new ArrayList<>();
        JSONArray perms = meta.optJSONArray("permissions");
        if (perms != null) {
            for (int i = 0; i < perms.length(); i++) {
                String p = perms.optString(i).toLowerCase(Locale.US);
                if (!p.isEmpty()) out.add(p);
            }
        }
        return out;
    }
}
