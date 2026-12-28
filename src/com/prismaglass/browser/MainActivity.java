package com.prismaglass.browser;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.role.RoleManager;
import android.provider.Settings;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.SslErrorHandler;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.RenderProcessGoneDetail;
import android.view.PixelCopy;
import android.graphics.Rect;
import android.webkit.JavascriptInterface;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.content.res.Configuration;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Environment;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.content.ContentValues;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.MotionEvent;
import android.widget.HorizontalScrollView;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.UnsupportedEncodingException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Prisma Glass 1.0: navegador original "liquid glass".
 * Cristal translucido multicapa, iconos vectoriales propios (cero emojis),
 * Google como buscador por defecto, ajustes completos y todo en local.
 * Sin recursos ni marca de terceros.
 */
public class MainActivity extends Activity {

    private static final String HOME_URL = "prisma://inicio";
    private static final String VERSION = "1.8.4";
    private static final String CHROME_UA_FALLBACK =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Mobile Safari/537.36";
    private static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36";

    /** UA de Chrome Android: el del WebView sin la marca «wv» que delata WebView. */
    private String chromeUa(String webViewUa) {
        if (webViewUa == null || !webViewUa.contains("Chrome/")) return CHROME_UA_FALLBACK;
        return webViewUa.replace("; wv)", ")").replace(" wv)", ")");
    }
    private static final int REQ_FILE = 42;
    private static final int REQ_VOICE = 43;
    private static final int REQ_EXPORT = 44;
    private static final int REQ_IMPORT = 45;
    private static final int REQ_ROLE = 46;
    private static final int REQ_EXT_IMPORT = 47;

    // Buscadores: clave, nombre, URL de busqueda, URL principal
    private static final String[][] ENGINES = {
            {"google", "Google", "https://www.google.com/search?q=", "https://www.google.com"},
            {"duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=", "https://duckduckgo.com"},
            {"bing", "Bing", "https://www.bing.com/search?q=", "https://www.bing.com"},
            {"brave", "Brave", "https://search.brave.com/search?q=", "https://search.brave.com"},
            {"ecosia", "Ecosia", "https://www.ecosia.org/search?q=", "https://www.ecosia.org"},
    };

    private static class Theme {
        final String key, name;
        final int[] base, orbs;
        final int accent;
        final boolean darkPanel;
        final int wallpaper; // drawable de fondo de la foto del tema, 0 = degradado
        Theme(String key, String name, int[] base, int[] orbs, int accent, boolean darkPanel) {
            this(key, name, base, orbs, accent, darkPanel, 0);
        }
        Theme(String key, String name, int[] base, int[] orbs, int accent, boolean darkPanel, int wallpaper) {
            this.key = key; this.name = name; this.base = base; this.orbs = orbs;
            this.accent = accent; this.darkPanel = darkPanel; this.wallpaper = wallpaper;
        }
    }

    private static final Theme[] THEMES = {
            new Theme("aurora", "Aurora",
                    new int[]{Color.rgb(124,44,214), Color.rgb(216,27,122), Color.rgb(20,80,126)},
                    new int[]{Color.rgb(139,61,255), Color.rgb(255,46,136), Color.rgb(14,124,134),
                            Color.rgb(234,88,12), Color.rgb(37,99,235)},
                    Color.rgb(124,58,237), false),
            new Theme("rosa", "Rosa",
                    new int[]{Color.rgb(190,24,93), Color.rgb(219,39,119), Color.rgb(131,24,67)},
                    new int[]{Color.rgb(244,114,182), Color.rgb(236,72,153), Color.rgb(192,38,211),
                            Color.rgb(251,113,133), Color.rgb(168,28,102)},
                    Color.rgb(244,114,182), false, R.drawable.bg_rosa),
            new Theme("oceano", "Azul",
                    new int[]{Color.rgb(29,78,216), Color.rgb(37,99,235), Color.rgb(30,58,138)},
                    new int[]{Color.rgb(96,165,250), Color.rgb(59,130,246), Color.rgb(99,102,241),
                            Color.rgb(147,197,253), Color.rgb(29,78,216)},
                    Color.rgb(96,165,250), false, R.drawable.bg_azul),
            new Theme("bosque", "Verde",
                    new int[]{Color.rgb(4,120,87), Color.rgb(13,148,136), Color.rgb(6,78,59)},
                    new int[]{Color.rgb(45,212,191), Color.rgb(16,185,129), Color.rgb(34,211,238),
                            Color.rgb(110,231,183), Color.rgb(5,150,105)},
                    Color.rgb(45,212,191), false, R.drawable.bg_verde),
            new Theme("plata", "Plata",
                    new int[]{Color.rgb(71,85,105), Color.rgb(100,116,139), Color.rgb(51,65,85)},
                    new int[]{Color.rgb(203,213,225), Color.rgb(148,163,184), Color.rgb(125,211,252),
                            Color.rgb(226,232,240), Color.rgb(100,116,139)},
                    Color.rgb(203,213,225), false, R.drawable.bg_plata),
            new Theme("grafito", "Grafito",
                    new int[]{Color.rgb(39,39,42), Color.rgb(24,24,27), Color.rgb(63,63,70)},
                    new int[]{Color.rgb(113,113,122), Color.rgb(82,82,91), Color.rgb(148,163,184),
                            Color.rgb(63,63,70), Color.rgb(161,161,170)},
                    Color.rgb(228,228,231), true, R.drawable.bg_grafito),
    };

    private static class Tab {
        WebView web;
        String title = "Nueva pestaña";
        String url = HOME_URL;
        boolean isHome = true;
        Bitmap favicon;
        Bitmap thumbnail;
        boolean privateMode = false;
        boolean pinned = false;
        int blockedAds = 0;
        long createdAt = System.currentTimeMillis();
    }

    private final List<Tab> tabs = new ArrayList<>();
    private int activeIndex = 0;
    private String defaultUa = "";
    private SharedPreferences prefs;

    private FrameLayout root;
    private FrameLayout backdropLayer; // aurora+web+inicio: fuente del cristal QWEA0
    private AuroraBackground aurora;
    private FrameLayout webContainer;
    private FrameLayout overlay;
    private FrameLayout fullscreenBox;
    private GlassDock bottomPanel; // pildora central
    private LinearLayout barContainer;
    private GlassDock backCircle;
    private GlassDock tabsCircle;
    private TextView tabsCount;
    private FrameLayout homeLayer;
    private ViewGroup addressRow;
    private boolean barMinimized = false;
    private TextToSpeech tts;
    private String readerText = "";
    private int suggestionSeq = 0;
    private int newsSeq = 0;
    private LinearLayout suggestionsBox;
    private TextView focusBadge;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private long focusUntil = 0L;
    private Runnable focusTicker;
    private boolean dockCompact = false;
    private EditText addressBar;
    private IconView backBtn, forwardBtn, homeBtn, tabsBtn, menuBtn, reloadBtn, starBtn, lockIcon;
    private ImageView faviconView;
    private ProgressBar progress;
    private ValueCallback<Uri[]> fileCallback;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private View fullscreenView;
    private ScrollView settingsScroll;
    private boolean settingsOpen = false;
    private int pendingSettingsScroll = 0;
    private long lastBackdropAt = 0L;
    private boolean backdropQueued = false;
    private LinearLayout menuCard;
    private final List<LiquidGlassLayout> homeGlassViews = new ArrayList<>();
    private final List<LiquidGlassLayout> sceneGlassViews = new ArrayList<>();

    // ---------- ajustes (con valores por defecto) ----------
    private String engineKey() { return prefs.getString("search_engine", "google"); }
    private String[] engine() {
        for (String[] e : ENGINES) if (e[0].equals(engineKey())) return e;
        return ENGINES[0]; // Google
    }
    /** Opacidad del cristal 30-100 (antes era transparencia; se migra). */
    private int glassOpacity() {
        if (!prefs.contains("glass_opacity") && prefs.contains("glass_transparency")) {
            int migrated = 100 - prefs.getInt("glass_transparency", 55) / 2;
            prefs.edit().putInt("glass_opacity", migrated).apply();
            return migrated;
        }
        return Math.max(94, prefs.getInt("glass_opacity", 96));
    }
    private boolean glassEnabled() { return prefs.getBoolean("glass_enabled", true); }
    /** Desenfoque del cristal 0-100 (prototipo aprobado). */
    private int glassBlur() { return Math.max(75, prefs.getInt("glass_blur", 85)); }
    private String appearanceMode() { return prefs.getString("appearance_mode", "auto"); }
    private boolean darkUi() { return !"light".equals(appearanceMode()); }
    /** Cristal oscuro como el de la referencia, salvo en modo claro. */
    private boolean glassDark() { return !"light".equals(appearanceMode()); }
    private Theme theme() {
        String key = prefs.getString("theme", "aurora");
        if ("custom".equals(key)) {
            int c1 = prefs.getInt("grad_c1", Color.rgb(11, 16, 38));
            int c2 = prefs.getInt("grad_c2", Color.rgb(91, 42, 134));
            int accent = prefs.getInt("grad_accent", Color.rgb(56, 189, 248));
            return new Theme("custom", "Mi degradado",
                    new int[]{c1, blend(c1, c2, 0.4f), c2, blend(c2, accent, 0.35f)},
                    new int[]{accent, c2, blend(accent, c2, 0.5f)}, accent, true);
        }
        for (Theme t : THEMES) if (t.key.equals(key)) return t;
        return THEMES[0];
    }
    private static int blend(int a, int b, float t) {
        return Color.rgb(
                Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }
    private static int lighten(int c, float t) { return blend(c, Color.WHITE, t); }
    // Paleta unica del tema: TODO elemento nuevo sale de aqui, para que al
    // cambiar de tema cambie la app entera (antes habia morados fijos).
    private int tA() { return theme().base[0]; }
    private int tB() { return theme().base[Math.min(1, theme().base.length - 1)]; }
    private int tC() { return theme().base[theme().base.length - 1]; }
    private int tOrb(int i) { return theme().orbs[Math.min(i, theme().orbs.length - 1)]; }
    private static int deep(int c, float t) { return blend(c, Color.BLACK, t); }
    private static int argbOf(int alpha, int c) {
        return Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c));
    }
    private boolean showQuickLinks() { return prefs.getBoolean("quick_links", true); }
    private String homeChoice() { return prefs.getString("home_choice", "prisma"); }
    private boolean restoreTabsSetting() { return prefs.getBoolean("restore_tabs", true); }
    private boolean saveHistorySetting() { return prefs.getBoolean("save_history", true); }
    private boolean desktopMode() { return prefs.getBoolean("desktop", false); }
    private int textZoom() { return prefs.getInt("text_zoom", 100); }
    private boolean blockPopups() { return prefs.getBoolean("block_popups", false); }
    private boolean adBlockEnabled() { return prefs.getBoolean("adblock", true); }
    private boolean adBlockStrict() { return prefs.getBoolean("adblock_strict", false); }
    private boolean extEnabled(String key, boolean def) { return prefs.getBoolean("ext_" + key, def); }
    /** Webs oscuras cuando la app está en oscuro (interruptor en Ajustes). */
    private boolean webDarkEnabled() {
        return darkUi() && (prefs.getBoolean("dark_webs", true) || extEnabled("dark_web", false));
    }
    private void applyWebDarkening(WebSettings s) {
        boolean on = webDarkEnabled();
        try {
            if (Build.VERSION.SDK_INT >= 33) s.setAlgorithmicDarkeningAllowed(on);
            else if (Build.VERSION.SDK_INT >= 29) {
                s.setForceDark(on ? WebSettings.FORCE_DARK_ON : WebSettings.FORCE_DARK_OFF);
            }
        } catch (Throwable ignored) { }
    }
    private boolean focusActive() { return System.currentTimeMillis() < focusUntil; }

    // ---------- colores derivados del tema y del cristal ----------
    private int ink() { return Color.WHITE; }
    private int inkSub() { return Color.argb(228, 255, 255, 255); }
    /** Acento legible como texto: oscurecido en claro, aclarado en oscuro. */
    private int accentInk() {
        return darkUi() ? lighten(theme().accent, 0.35f) : blend(theme().accent, Color.BLACK, 0.42f);
    }
    /** Color de baldosa estilo iOS para cada icono de ajustes/menú. */
    private int iconTileColor(IconView.Kind kind) {
        switch (kind) {
            case MOON: case PRIVATE: return Color.rgb(88, 86, 214);
            case SUN: case STAR: case STAR_FILL: return Color.rgb(255, 159, 10);
            case SHIELD: case LOCK: return Color.rgb(52, 199, 89);
            case DOWNLOAD: case ENGINE: case GLOBE: return Color.rgb(10, 132, 255);
            case TRASH: case CLOSE: case WARN: return Color.rgb(255, 59, 48);
            case PUZZLE: case SPARKLE: case PALETTE: return Color.rgb(191, 90, 242);
            case GAME: case PLAY: return Color.rgb(255, 55, 95);
            case HISTORY: case TIMER: case RESTORE: return Color.rgb(255, 149, 0);
            case BOOKMARK: case READER: case LIST: return Color.rgb(0, 199, 190);
            case USER: case MIC: return Color.rgb(100, 210, 255);
            case NEWS: case IMAGE: return Color.rgb(255, 100, 130);
            case DESKTOP: case WINDOW: case TABS: return Color.rgb(90, 200, 250);
            case HOME: case HOME_GRID: return Color.rgb(48, 209, 88);
            case SETTINGS: case EDIT: return Color.rgb(142, 142, 147);
            default: return blend(theme().accent, tA(), 0.45f);
        }
    }
    /** Baldosa squircle de color con glifo blanco, como Ajustes de iOS. */
    private FrameLayout iconTile(IconView.Kind kind, int sizeDp) {
        FrameLayout box = new FrameLayout(this);
        int c = iconTileColor(kind);
        box.setBackground(new G2.DrawableG2(
                new int[]{lighten(c, 0.18f), c, blend(c, Color.BLACK, 0.12f)},
                dp(sizeDp * 0.30f), Color.argb(70, 255, 255, 255), Math.max(1, dp(1)), true));
        IconView icon = new IconView(this, kind);
        icon.setIconColor(Color.WHITE);
        icon.setFilled(true, c);
        int inner = Math.round(sizeDp * 0.80f);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(inner), dp(inner));
        lp.gravity = Gravity.CENTER;
        icon.setLayoutParams(lp);
        box.addView(icon);
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return box;
    }
    /** Tarjeta de cristal real (shader sobre captura) registrada para refresco. */
    private LiquidGlassLayout glassCard(float radiusDp, float tint, boolean home) {
        LiquidGlassLayout card = new LiquidGlassLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setRadiusDp(radiusDp);
        card.setTintStrength(tint);
        card.setGlass(glassOpacity(), darkUi(), theme().accent, !glassEnabled());
        card.setBlur(glassBlur());
        card.setGradientColors(tA(), tB());
        card.setElevation(dp(14));
        (home ? homeGlassViews : sceneGlassViews).add(card);
        return card;
    }
    /** Tinta sobre el cristal de la barra (oscuro salvo modo claro). */
    private int barInk() { return glassDark() ? Color.WHITE : Color.rgb(15, 23, 42); }
    private int barInkSub() { return glassDark() ? Color.argb(190, 255, 255, 255) : Color.rgb(100, 116, 139); }
    private int panelAlpha() { return Math.round(glassOpacity() * 2.55f); }
    private int panelFill() {
        return glassDark()
                ? argbOf(Math.max(242, panelAlpha()), deep(tC(), 0.30f))
                : Color.argb(panelAlpha(), 240, 246, 252);
    }
    private int innerFill() {
        int a = Math.max(30, panelAlpha() - 70);
        return Color.argb(a, 255, 255, 255);
    }
    /** Superficie solida para ajustes, menus y listas: no se ve lo de detras. */
    private int solidFill() { return argbOf(246, deep(tA(), 0.12f)); }
    private int solidRowFill() { return argbOf(228, blend(tC(), tA(), 0.45f)); }
    private Drawable solidDrawable(int fill, float radiusDp) {
        // Grupo ligero estilo iOS: translúcido, squircle G2, brillo y filo.
        int a = Color.alpha(fill);
        int top = Color.argb(Math.min(255, a + 14), Color.red(fill), Color.green(fill), Color.blue(fill));
        int bottom = Color.argb(Math.max(0, a - 18), Color.red(fill), Color.green(fill), Color.blue(fill));
        return new G2.DrawableG2(new int[]{top, fill, bottom}, dp(radiusDp),
                darkUi() ? Color.argb(96, 255, 255, 255) : Color.argb(52, 15, 40, 70),
                Math.max(1, dp(1)), true);
    }

    // ---------- utilidades de diseno ----------
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    /** Cristal G2: degradado, brillo especular, reflejo y filo. */
    private Drawable glassDrawable(int fill, float radiusDp) {
        int r = Color.red(fill), g = Color.green(fill), b = Color.blue(fill), a = Color.alpha(fill);
        return new G2.DrawableG2(new int[]{
                Color.argb(Math.min(255, a + 24), r, g, b), fill,
                Color.argb(Math.max(0, a - 30), r, g, b)},
                dp(radiusDp), Color.argb(150, 255, 255, 255), Math.max(1, dp(1)), true);
    }

    private Drawable glassOnDark(int alpha, float radiusDp) {
        return glassDrawable(Color.argb(alpha, 255, 255, 255), radiusDp);
    }

    private Drawable ripple(Drawable content, float radiusDp) {
        G2.DrawableG2 mask = new G2.DrawableG2(new int[]{Color.WHITE}, dp(radiusDp), 0, 0, false);
        int rippleColor = darkUi()
                ? Color.argb(70, 255, 255, 255) : Color.argb(60, 15, 23, 42);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    /** Idioma de la interfaz: "es" o "en", persistente. */
    private String lang() { return prefs == null ? "es" : prefs.getString("lang", "es"); }
    private boolean english() { return "en".equals(lang()); }
    /** Traduce un texto de UI al idioma elegido (diccionario en Strings). */
    private String t(String text) {
        if (text == null || !english()) return text;
        return Strings.en(text);
    }
    private TextView label(String text, float sizeSp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(t(text));
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(bold ? Typeface.create("sans-serif-medium", Typeface.BOLD) : Typeface.DEFAULT);
        return t;
    }

    private IconView iconButton(IconView.Kind kind, int sizeDp) {
        IconView b = new IconView(this, kind);
        b.setIconColor(ink());
        b.setBackground(ripple(glassDrawable(innerFill(), sizeDp / 2f), sizeDp / 2f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        lp.setMargins(dp(3), 0, dp(3), 0);
        b.setLayoutParams(lp);
        b.setClickable(true);
        b.setContentDescription(kind.name());
        return b;
    }

    private void roundClip(View v, float radiusDp) {
        final int r = dp(radiusDp);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r);
            }
        });
        v.setClipToOutline(true);
    }

    private void toast(String msg) { Toast.makeText(this, t(msg), Toast.LENGTH_SHORT).show(); }

    private String hex(int color) {
        return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
    }

    // ---------- ciclo de vida ----------
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        prefs = getSharedPreferences("prisma_glass", MODE_PRIVATE);
        buildUi();
        applyChromeStyle();
        restoreTabs();
        Intent intent = getIntent();
        if (intent != null && Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null) {
            openInNewTab(intent.getData().toString(), true);
        }
        if (!prefs.getBoolean("onboarded_v3", false) && !prefs.getBoolean("onboarded_v4", false)) {
            root.postDelayed(() -> showOnboarding(0), 650);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null
                && ("http".equals(intent.getData().getScheme())
                || "https".equals(intent.getData().getScheme()))) {
            hideOverlay();
            openInNewTab(intent.getData().toString(), true);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        for (Tab t : tabs) if (t.web != null) t.web.onPause();
        saveTabs();
    }

    @Override
    protected void onResume() {
        super.onResume();
        for (Tab t : tabs) if (t.web != null) t.web.onResume();
        // Si venimos del diálogo del sistema de navegador predeterminado,
        // refresca el estado en Ajustes al volver.
        if (settingsOpen && overlay != null && overlay.getVisibility() == View.VISIBLE) {
            reopenSettings();
        }
    }

    @Override
    protected void onDestroy() {
        saveTabs();
        for (Tab t : tabs) {
            try {
                if (t.web.getParent() instanceof ViewGroup) {
                    ((ViewGroup) t.web.getParent()).removeView(t.web);
                }
                t.web.stopLoading();
                t.web.destroy();
            } catch (Throwable ignored) { }
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (fullscreenView != null) { exitFullscreen(); return; }
        if (suggestionsBox != null && suggestionsBox.getVisibility() == View.VISIBLE) {
            hideSuggestions(); addressBar.clearFocus(); return;
        }
        if (overlay.getVisibility() == View.VISIBLE) { hideOverlay(); return; }
        Tab t = activeTab();
        if (t != null && !t.isHome && t.web.canGoBack()) { t.web.goBack(); return; }
        if (t != null && !t.isHome) { goHome(t); return; }
        if (tabs.size() > 1) { closeTab(activeIndex); return; }
        super.onBackPressed();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) navigate(results.get(0));
            return;
        }
        if (requestCode == REQ_EXPORT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            writeBackup(data.getData());
            return;
        }
        if (requestCode == REQ_IMPORT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            readBackup(data.getData());
            return;
        }
        if (requestCode == REQ_EXT_IMPORT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            importChromeExtension(data.getData());
            return;
        }
        if (requestCode == REQ_ROLE) {
            toast(isDefaultBrowser()
                    ? "Prisma Glass ya es tu navegador predeterminado"
                    : "Prisma Glass aún no es el predeterminado");
            if (settingsOpen) reopenSettings();
            return;
        }
        if (requestCode == REQ_FILE && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount();
                    result = new Uri[n];
                    for (int i = 0; i < n; i++) result[i] = data.getClipData().getItemAt(i).getUri();
                } else if (data.getData() != null) {
                    result = new Uri[]{data.getData()};
                }
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }

    // ---------- interfaz principal ----------
    /**
     * Una sola pildora inferior de cristal liquido con todo integrado:
     * atras, candado, direccion, recargar, pestanas y menu. Sin segunda
     * fila debajo y sin franjas: el progreso va dentro del borde inferior.
     * La pildora vive en una posicion fija; los menus se abren por encima
     * sin moverla ni cambiar su tamano.
     */
    private void buildUi() {
        root = new FrameLayout(this);
        // Todo lo que va detras de la barra, en una capa: es la fuente
        // de fondo que refracta el cristal QWEA0 (sin ella salia negro).
        backdropLayer = new FrameLayout(this);
        root.addView(backdropLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        aurora = new AuroraBackground(this);
        backdropLayer.addView(aurora, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        webContainer = new FrameLayout(this);
        backdropLayer.addView(webContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        homeLayer = new FrameLayout(this);
        homeLayer.setVisibility(View.GONE);
        backdropLayer.addView(homeLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Sugerencias sobre la pildora (historial, favoritos, busquedas)
        suggestionsBox = new LinearLayout(this);
        suggestionsBox.setOrientation(LinearLayout.VERTICAL);
        suggestionsBox.setPadding(dp(8), dp(8), dp(8), dp(8));
        suggestionsBox.setElevation(dp(26));
        suggestionsBox.setVisibility(View.GONE);
        FrameLayout.LayoutParams sugLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sugLp.gravity = Gravity.BOTTOM;
        sugLp.setMargins(dp(12), 0, dp(12), dp(92));
        root.addView(suggestionsBox, sugLp);

        // Distintivo de enfoque, flotando sobre la pildora sin moverla
        focusBadge = label("", 12, Color.WHITE, true);
        focusBadge.setPadding(dp(14), dp(6), dp(14), dp(6));
        focusBadge.setVisibility(View.GONE);
        focusBadge.setElevation(dp(24));
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        badgeLp.setMargins(0, 0, 0, dp(92));
        root.addView(focusBadge, badgeLp);

        // Barra de cristal en tres piezas separadas, como la referencia:
        // circulo de atras, pildora central con candado + dominio + menu,
        // y circulo de pestanas con el contador dentro de un cuadrado.
        barContainer = new LinearLayout(this);
        barContainer.setOrientation(LinearLayout.HORIZONTAL);
        barContainer.setGravity(Gravity.CENTER_VERTICAL);
        barContainer.setElevation(dp(24));
        barContainer.setClipToPadding(false);
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(60));
        barLp.gravity = Gravity.BOTTOM;
        barLp.setMargins(dp(14), 0, dp(14), dp(16));
        root.addView(barContainer, barLp);

        backCircle = new GlassDock(this);
        backCircle.setGravity(Gravity.CENTER);
        backCircle.setElevation(dp(18));
        backCircle.setClickable(true);
        backCircle.setContentDescription(t("Atrás"));
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(dp(60), dp(60));
        barContainer.addView(backCircle, backLp);
        backBtn = new IconView(this, IconView.Kind.BACK);
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(34)));
        backBtn.setContentDescription(t("Atrás"));
        backCircle.addView(backBtn);
        backCircle.setOnClickListener(v -> {
            backCircle.rippleWater();
            Tab t = activeTab();
            if (t != null && !t.isHome && t.web.canGoBack()) t.web.goBack();
            else if (t != null && !t.isHome) goHome(t);
        });
        backCircle.setOnLongClickListener(v -> {
            Tab t = activeTab();
            if (t != null && t.web.canGoForward()) { t.web.goForward(); return true; }
            showHistoryQuick();
            return true;
        });

        bottomPanel = new GlassDock(this);
        bottomPanel.setOrientation(LinearLayout.HORIZONTAL);
        bottomPanel.setGravity(Gravity.CENTER_VERTICAL);
        bottomPanel.setPadding(dp(16), dp(4), dp(8), dp(4));
        bottomPanel.setElevation(dp(18));
        LinearLayout.LayoutParams panelLp = new LinearLayout.LayoutParams(
                0, dp(60), 1f);
        panelLp.setMargins(dp(10), 0, dp(10), 0);
        barContainer.addView(bottomPanel, panelLp);
        addressRow = bottomPanel;

        lockIcon = new IconView(this, IconView.Kind.GLOBE);
        lockIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(20), dp(20)));
        lockIcon.setContentDescription(t("Seguridad del sitio"));
        lockIcon.setClickable(true);
        lockIcon.setOnClickListener(v -> showSiteInfo());
        bottomPanel.addView(lockIcon);

        faviconView = new ImageView(this);
        LinearLayout.LayoutParams favLp = new LinearLayout.LayoutParams(dp(18), dp(18));
        favLp.leftMargin = dp(5);
        faviconView.setLayoutParams(favLp);
        faviconView.setVisibility(View.GONE);
        bottomPanel.addView(faviconView);

        addressBar = new EditText(this);
        addressBar.setHint(t("Buscar o escribir"));
        addressBar.setTextSize(15f);
        addressBar.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        addressBar.setEllipsize(android.text.TextUtils.TruncateAt.END);
        addressBar.setSingleLine(true);
        addressBar.setGravity(Gravity.CENTER);
        addressBar.setBackgroundColor(Color.TRANSPARENT);
        addressBar.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        addressBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        addressBar.setSelectAllOnFocus(true);
        addressBar.setPadding(dp(6), 0, dp(2), 0);
        addressBar.setContentDescription(t("Barra de dirección y búsqueda"));
        bottomPanel.addView(addressBar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        addressBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                navigate(addressBar.getText().toString());
                hideSuggestions();
                addressBar.clearFocus();
                hideKeyboard();
                return true;
            }
            return false;
        });
        addressBar.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                setBarMinimized(false);
                Tab t = activeTab();
                if (t != null && !t.isHome) addressBar.setText(t.url);
                addressBar.post(() -> addressBar.selectAll());
                showSuggestions(addressBar.getText().toString());
            } else {
                hideSuggestions();
                updateChrome();
            }
        });
        addressBar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (addressBar.hasFocus()) showSuggestions(s.toString());
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        // Deslizar la pildora cambia de pestana; tocarla minimizada la expande.
        final float[] touchX = {0f};
        View.OnTouchListener pillSwipe = (v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) touchX[0] = event.getX();
            if (event.getAction() == MotionEvent.ACTION_UP && !addressBar.hasFocus()) {
                float dx = event.getX() - touchX[0];
                if (barMinimized) { setBarMinimized(false); return true; }
                if (Math.abs(dx) > dp(70) && tabs.size() > 1) {
                    int next = activeIndex + (dx < 0 ? 1 : -1);
                    if (next < 0) next = tabs.size() - 1;
                    if (next >= tabs.size()) next = 0;
                    switchTab(next);
                    toast(t("Pestaña ") + (next + 1) + t(" de ") + tabs.size());
                    return true;
                }
            }
            return false;
        };
        bottomPanel.setOnTouchListener(pillSwipe);
        addressBar.setOnTouchListener((v, event) -> {
            if (barMinimized && event.getAction() == MotionEvent.ACTION_UP) {
                setBarMinimized(false);
                return true;
            }
            return pillSwipe.onTouch(v, event);
        });

        menuBtn = dockButton(IconView.Kind.MORE, "Menú");
        menuBtn.setOnClickListener(v -> { bottomPanel.rippleWater(); showMenu(); });
        bottomPanel.addView(menuBtn);

        tabsCircle = new GlassDock(this);
        tabsCircle.setGravity(Gravity.CENTER);
        tabsCircle.setElevation(dp(18));
        tabsCircle.setClickable(true);
        tabsCircle.setContentDescription(t("Pestañas"));
        barContainer.addView(tabsCircle, new LinearLayout.LayoutParams(dp(60), dp(60)));
        tabsCount = label("1", 15, Color.WHITE, true);
        tabsCount.setMinWidth(dp(30));
        tabsCount.setHeight(dp(30));
        tabsCount.setGravity(Gravity.CENTER);
        tabsCircle.addView(tabsCount);
        tabsCircle.setOnClickListener(v -> { tabsCircle.rippleWater(); showTabs(); });
        tabsCircle.setOnLongClickListener(v -> {
            openInNewTab(HOME_URL, true);
            toast("Nueva pestaña");
            return true;
        });
        // Fuente del cristal: SOLO la aurora (vista nativa). Nunca la
        // capa con el WebView: dibujarlo fuera de pantalla en bucle
        // produce el parpadeo negro (pagina/negro/pagina) y crashes.
        backCircle.setBackdropSource(aurora);
        bottomPanel.setBackdropSource(aurora);
        tabsCircle.setBackdropSource(aurora);

        reloadBtn = dockButton(IconView.Kind.RELOAD, "Recargar");

        // Botones que viven en el menu, no en la barra
        tabsBtn = new IconView(this, IconView.Kind.TABS);
        forwardBtn = iconButton(IconView.Kind.FORWARD, 47);
        forwardBtn.setContentDescription(t("Adelante"));
        homeBtn = iconButton(IconView.Kind.HOME, 47);
        homeBtn.setContentDescription(t("Inicio"));
        starBtn = new IconView(this, IconView.Kind.STAR);
        starBtn.setContentDescription(t("Favorito"));

        // Progreso invisible como vista: se dibuja dentro de la pildora
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.GONE);
        root.addView(progress, new FrameLayout.LayoutParams(dp(1), dp(1)));

        overlay = new FrameLayout(this);
        overlay.setVisibility(View.GONE);
        root.addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        fullscreenBox = new FrameLayout(this);
        fullscreenBox.setBackgroundColor(Color.BLACK);
        fullscreenBox.setVisibility(View.GONE);
        root.addView(fullscreenBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        root.setFocusableInTouchMode(true);
        root.requestFocus();
        barContainer.setTranslationY(dp(90));
        barContainer.setAlpha(0f);
        barContainer.animate().translationY(0).alpha(1f).setDuration(480)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    private IconView dockButton(IconView.Kind kind, String description) {
        IconView b = new IconView(this, kind);
        b.setIconColor(barInk());
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(50)));
        b.setClickable(true);
        b.setFocusable(true);
        b.setContentDescription(description);
        return b;
    }

    /**
     * La barra se minimiza al bajar por la pagina (queda una pildora
     * pequena con el dominio, sin tapar botones) y vuelve al subir o
     * al tocarla. Comportamiento configurable en Ajustes.
     */
    private void setDockCompact(boolean compact) { setBarMinimized(compact); }

    private void setBarMinimized(boolean minimized) {
        if (barContainer == null) return;
        String behavior = prefs == null ? "minimizar" : prefs.getString("bar_behavior", "minimizar");
        if (prefs != null && prefs.getBoolean("dock_always_expanded", false)) behavior = "nunca";
        if (minimized && "nunca".equals(behavior)) return;
        if (minimized && addressBar != null && addressBar.hasFocus()) return;
        if (barMinimized == minimized) return;
        barMinimized = minimized;
        boolean small = minimized && "minimizar".equals(behavior);
        barContainer.animate()
                .scaleX(minimized ? (small ? 0.58f : 0.86f) : 1f)
                .scaleY(minimized ? 0.8f : 1f)
                .translationY(minimized ? dp(8) : 0)
                .alpha(minimized ? 0.94f : 1f)
                .setDuration(280)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
        float sideAlpha = small ? 0f : 1f;
        backCircle.animate().alpha(sideAlpha).setDuration(220).start();
        tabsCircle.animate().alpha(sideAlpha).setDuration(220).start();
        backCircle.setClickable(!small);
        tabsCircle.setClickable(!small);
        if (addressBar != null) {
            addressBar.setFocusable(!minimized);
            addressBar.setFocusableInTouchMode(!minimized);
        }
    }

    /** Reaplica tema, cristal liquido y acentos a la interfaz visible. */
    private void applyChromeStyle() {
        Theme th = theme();
        aurora.setTheme(th.base, th.orbs, th.wallpaper);
        boolean solid = !glassEnabled();
        bottomPanel.setGlass(glassOpacity(), glassDark(), th.accent, solid);
        backCircle.setGlass(glassOpacity(), glassDark(), th.accent, solid);
        tabsCircle.setGlass(glassOpacity(), glassDark(), th.accent, solid);
        bottomPanel.setBlur(glassBlur());
        backCircle.setBlur(glassBlur());
        tabsCircle.setBlur(glassBlur());
        bottomPanel.setGradientColors(blend(tC(), tOrb(4), 0.45f), deep(tC(), 0.12f));
        backCircle.setGradientColors(blend(tC(), tOrb(4), 0.40f), deep(tC(), 0.14f));
        tabsCircle.setGradientColors(blend(tC(), tOrb(4), 0.40f), deep(tC(), 0.14f));
        suggestionsBox.setBackground(vivid(deep(tA(), 0.08f), deep(tC(), 0.10f), 26, 248));
        focusBadge.setBackground(solidDrawable(
                Color.argb(240, Color.red(th.accent), Color.green(th.accent), Color.blue(th.accent)), 20));
        focusBadge.setTextColor(Color.rgb(8, 20, 35));
        addressBar.setTextColor(barInk());
        addressBar.setHintTextColor(Color.argb(242, 255, 255, 255));
        addressBar.setHint(t("Buscar o escribir"));
        backBtn.setIconColor(barInk());
        menuBtn.setIconColor(barInk());
        if (tabsCount != null) {
            tabsCount.setTextColor(barInk());
            GradientDrawable box = new GradientDrawable();
            box.setColor(Color.TRANSPARENT);
            box.setCornerRadius(dp(9));
            box.setStroke(Math.max(2, dp(2)), barInk());
            tabsCount.setBackground(box);
        }
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(th.base[0]);
            getWindow().setNavigationBarColor(deep(tC(), 0.35f));
            if (!darkUi() && Build.VERSION.SDK_INT >= 23) {
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            } else if (darkUi()) {
                getWindow().getDecorView().setSystemUiVisibility(0);
            }
        }
        updateChrome();
        if (root != null) root.postDelayed(this::captureBackdrop, 80);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && addressBar != null) imm.hideSoftInputFromWindow(addressBar.getWindowToken(), 0);
    }

    // ---------- pestañas ----------
    private Tab activeTab() {
        if (tabs.isEmpty()) return null;
        if (activeIndex < 0) activeIndex = 0;
        if (activeIndex >= tabs.size()) activeIndex = tabs.size() - 1;
        return tabs.get(activeIndex);
    }

    private void applyWebSettings(WebView web) { applyWebSettings(web, false); }

    private void applyWebSettings(WebView web, boolean privateMode) {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportZoom(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        boolean popups = blockPopups() || extEnabled("popup_block", false);
        s.setJavaScriptCanOpenWindowsAutomatically(!popups);
        s.setSupportMultipleWindows(!popups);
        if (privateMode) {
            s.setCacheMode(WebSettings.LOAD_NO_CACHE);
            s.setDomStorageEnabled(false);
            s.setDatabaseEnabled(false);
            s.setSaveFormData(false);
        }
        applyWebDarkening(s);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setSafeBrowsingEnabled(true);
        s.setTextZoom(textZoom());
        if (defaultUa.isEmpty()) defaultUa = s.getUserAgentString();
        s.setUserAgentString(desktopMode() ? DESKTOP_UA : chromeUa(defaultUa));
    }

    /** Puente chrome.storage para extensiones importadas (persistente). */
    public class ExtBridge {
        @JavascriptInterface
        public String getStorage(String extId) {
            return prefs.getString("chrome_ext_storage_" + extId, "{}");
        }

        @JavascriptInterface
        public void setStorage(String extId, String json) {
            prefs.edit().putString("chrome_ext_storage_" + extId, json).apply();
        }
    }

    private Tab createTab() { return createTab(false); }

    private Tab createTab(boolean privateMode) {
        final Tab tab = new Tab();
        tab.privateMode = privateMode;
        if (privateMode) tab.title = "Pestaña privada";
        BrowserWebView web = new BrowserWebView(this);
        tab.web = web;
        web.setBackgroundColor(deep(theme().base[0], 0.55f)); // opaco: sin flashes al componer
        web.setPadding(0, 0, 0, dp(30));
        web.setClipToPadding(false);
        web.setScrollListener((dy, scrollY) -> {
            if (tab != activeTab() || tab.isHome) return;
            if (dy > dp(10) && scrollY > dp(140)) setBarMinimized(true);
            else if (dy < -dp(8) || scrollY < dp(50)) setBarMinimized(false);
        });
        applyWebSettings(web, privateMode);
        web.addJavascriptInterface(new ExtBridge(), "PrismaExtBridge");
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, !privateMode);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("prisma://")) return handlePrismaLink(url);
                if (request.isForMainFrame() && focusActive() && isDistraction(url)) {
                    toast("Modo enfoque activo: sitio en pausa");
                    return true;
                }
                return handleUrl(url);
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (!request.isForMainFrame() && shouldBlockAd(url, tab)) {
                    tab.blockedAds++;
                    int total = prefs.getInt("ads_blocked_total", 0) + 1;
                    prefs.edit().putInt("ads_blocked_total", total).apply();
                    return new WebResourceResponse("text/plain", "UTF-8",
                            new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                // about:blank es el lienzo vacio bajo la inicio nativa:
                // nunca debe convertir la pestaña en "web" ni salir en la barra.
                if ("about:blank".equals(url) && !tab.isHome
                        && tab.url != null && tab.url.startsWith("http")) {
                    // Atras hasta el lienzo vacio: eso es la inicio.
                    view.post(() -> goHome(tab));
                    return;
                }
                if (url != null && !url.startsWith("data:") && !"about:blank".equals(url)) {
                    tab.url = url;
                    tab.isHome = HOME_URL.equals(url);
                    if (!tab.isHome && favicon == null) tab.favicon = null;
                }
                if (tab == activeTab()) updateChrome();
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (url != null && !url.startsWith("data:") && !"about:blank".equals(url)) {
                    tab.url = url;
                    tab.isHome = HOME_URL.equals(url);
                }
                String title = view.getTitle();
                if (!tab.isHome && title != null && !title.trim().isEmpty()) tab.title = title.trim();
                if (!tab.isHome && !tab.privateMode && url != null
                        && (url.startsWith("http://") || url.startsWith("https://"))
                        && saveHistorySetting()) {
                    addHistory(tab.title, url);
                }
                applySiteSettings(tab);
                applyExtensions(tab);
                if (tab == activeTab()) {
                    updateChrome();
                    view.postDelayed(() -> { if (tab == activeTab()) captureThumbnail(tab); }, 900);
                }
                saveTabs();
            }

            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                // El motor web murio (memoria/GPU): recuperar la pestana
                // en vez de crashear toda la app.
                final String url = tab.url;
                final boolean wasHome = tab.isHome;
                view.post(() -> {
                    int idx = tabs.indexOf(tab);
                    if (idx < 0) return;
                    closeTab(idx);
                    if (!wasHome && url != null && url.startsWith("http")) {
                        openInNewTab(url, true);
                    }
                    toast(t("La página se ha recargado"));
                });
                return true;
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.cancel();
                toast("Conexión no segura: certificado no válido");
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame() && tab == activeTab() && !tab.isHome) {
                    showOffline(tab.url);
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (tab == activeTab()) bottomPanel.setLoadProgress(newProgress);
            }

            @Override
            public void onReceivedTitle(WebView view, String title) {
                if (!tab.isHome && title != null && !title.trim().isEmpty()) tab.title = title.trim();
                if (tab == activeTab()) updateChrome();
            }

            @Override
            public void onReceivedIcon(WebView view, Bitmap icon) {
                tab.favicon = icon;
                if (tab == activeTab()) updateChrome();
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture,
                                          android.os.Message resultMsg) {
                if (blockPopups() || extEnabled("popup_block", false)) return false;
                Tab newTab = openInNewTab(HOME_URL, true);
                newTab.isHome = false;
                newTab.url = "";
                newTab.title = "Cargando…";
                updateChrome();
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(newTab.web);
                resultMsg.sendToTarget();
                return true;
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                enterFullscreen(view, callback);
            }

            @Override
            public void onHideCustomView() {
                exitFullscreen();
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                try {
                    startActivityForResult(Intent.createChooser(intent, "Elige un archivo"), REQ_FILE);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                request.deny();
                toast("Permiso de cámara/micrófono denegado en Prisma Glass");
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, false, false);
            }
        });

        web.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) ->
                startDownload(url, userAgent, contentDisposition, mimeType));

        webContainer.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        tabs.add(tab);
        return tab;
    }

    private Tab openInNewTab(String url, boolean switchToIt) {
        return openInNewTab(url, switchToIt, false);
    }

    private Tab openInNewTab(String url, boolean switchToIt, boolean privateMode) {
        Tab tab = createTab(privateMode);
        if (HOME_URL.equals(url)) {
            goHome(tab);
        } else {
            tab.isHome = false;
            tab.url = url;
            tab.title = prettyDomain(url);
            applyDesktopForUrl(tab, url);
            tab.web.loadUrl(url);
        }
        if (switchToIt) switchTab(tabs.size() - 1);
        else updateChrome();
        saveTabs();
        return tab;
    }

    private void switchTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        Tab previous = activeTab();
        if (previous != null && previous != tabs.get(index)) captureThumbnail(previous);
        activeIndex = index;
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).web.setVisibility(i == index ? View.VISIBLE : View.GONE);
            if (i == index) tabs.get(i).web.bringToFront();
        }
        hideOverlay();
        setBarMinimized(false);
        if (tabs.get(index).isHome) refreshHome();
        updateChrome();
        root.postDelayed(this::captureBackdrop, 60);
        saveTabs();
    }

    private void closeTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        Tab removed = tabs.remove(index);
        if (!removed.privateMode && !removed.isHome) {
            JSONArray closed = readArray("closed_tabs");
            JSONArray out = new JSONArray();
            JSONObject o = new JSONObject();
            try {
                o.put("title", removed.title);
                o.put("url", removed.url);
                o.put("time", System.currentTimeMillis());
            } catch (Exception ignored) { }
            out.put(o);
            for (int i = 0; i < closed.length() && out.length() < 15; i++) out.put(closed.opt(i));
            prefs.edit().putString("closed_tabs", out.toString()).apply();
        }
        webContainer.removeView(removed.web);
        try { removed.web.stopLoading(); } catch (Throwable ignored) { }
        if (removed.privateMode) {
            removed.web.clearCache(true);
            removed.web.clearHistory();
            removed.web.clearFormData();
            removed.web.loadUrl("about:blank");
        }
        try {
            removed.web.removeJavascriptInterface("PrismaExtBridge");
            removed.web.setWebViewClient(null);
            removed.web.setWebChromeClient(null);
            removed.web.destroy();
        } catch (Throwable ignored) { }
        if (tabs.isEmpty()) {
            openInNewTab(HOME_URL, true);
            return;
        }
        if (activeIndex >= tabs.size()) activeIndex = tabs.size() - 1;
        if (index < activeIndex) activeIndex--;
        switchTab(activeIndex);
    }

    private void restoreTabs() {
        List<String> urls = new ArrayList<>();
        if (restoreTabsSetting()) {
            try {
                JSONArray arr = new JSONArray(prefs.getString("tabs", "[]"));
                for (int i = 0; i < arr.length() && urls.size() < 10; i++) urls.add(arr.getString(i));
            } catch (Exception ignored) { }
        }
        if (urls.isEmpty()) {
            openInNewTab(HOME_URL, true);
            return;
        }
        int saved = prefs.getInt("active_tab", 0);
        for (String url : urls) {
            if (url == null || "about:blank".equals(url) || url.startsWith("about:")) url = HOME_URL;
            openInNewTab(url, false);
        }
        switchTab(Math.max(0, Math.min(saved, tabs.size() - 1)));
    }

    private void saveTabs() {
        if (prefs == null) return;
        if (!restoreTabsSetting()) {
            prefs.edit().remove("tabs").remove("active_tab").apply();
            return;
        }
        JSONArray arr = new JSONArray();
        for (Tab t : tabs) if (!t.privateMode) {
            String u = (t.isHome || t.url == null || t.url.startsWith("about:")) ? HOME_URL : t.url;
            arr.put(u);
        }
        prefs.edit().putString("tabs", arr.toString()).putInt("active_tab", activeIndex).apply();
    }

    /** Miniatura de la pestaña. Web: PixelCopy de la ventana (la forma
     *  correcta de capturar un WebView; web.draw() fuera de pantalla
     *  provoca parpadeo negro y a veces crash del motor). */
    private void captureThumbnail(Tab tab) {
        try {
            WebView web = tab.web;
            if (web.getWidth() <= 0 || web.getHeight() <= 0) return;
            int w = dp(170), h = dp(120);
            if (tab.isHome && homeLayer != null) {
                Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bmp);
                canvas.drawColor(theme().base[1]);
                float scale = (float) w / Math.max(1, homeLayer.getWidth());
                canvas.scale(scale, scale);
                homeLayer.draw(canvas);
                tab.thumbnail = bmp;
                return;
            }
            if (tab != activeTab() || !web.isShown()) return;
            int[] loc = new int[2];
            web.getLocationInWindow(loc);
            Rect src = new Rect(loc[0], loc[1],
                    loc[0] + web.getWidth(), loc[1] + Math.min(web.getHeight(),
                            Math.round(web.getWidth() * (float) h / w)));
            Bitmap full = Bitmap.createBitmap(src.width(), src.height(),
                    Bitmap.Config.ARGB_8888);
            PixelCopy.request(getWindow(), src, full, result -> {
                if (result == PixelCopy.SUCCESS) {
                    try {
                        tab.thumbnail = Bitmap.createScaledBitmap(full, w, h, true);
                    } catch (Throwable ignored) { }
                }
                full.recycle();
            }, mainHandler);
        } catch (Throwable ignored) { }
    }

    // ---------- pantalla completa de video ----------
    private void enterFullscreen(View view, WebChromeClient.CustomViewCallback callback) {
        if (fullscreenView != null) {
            if (callback != null) callback.onCustomViewHidden();
            return;
        }
        fullscreenView = view;
        fullscreenCallback = callback;
        fullscreenBox.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        fullscreenBox.setVisibility(View.VISIBLE);
        barContainer.setVisibility(View.GONE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    private void exitFullscreen() {
        if (fullscreenView == null) return;
        fullscreenBox.removeView(fullscreenView);
        fullscreenBox.setVisibility(View.GONE);
        barContainer.setVisibility(View.VISIBLE);
        fullscreenView = null;
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        if (fullscreenCallback != null) {
            fullscreenCallback.onCustomViewHidden();
            fullscreenCallback = null;
        }
    }

    // ---------- navegación ----------
    private boolean handleUrl(String url) {
        if (url == null) return true;
        String lower = url.toLowerCase(Locale.US);
        if (lower.startsWith("http://") || lower.startsWith("https://")
                || lower.startsWith("about:") || lower.startsWith("data:") || lower.startsWith("blob:")) {
            return false;
        }
        try {
            Intent intent;
            if (lower.startsWith("intent://")) {
                intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
            } else {
                intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            }
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
            } else {
                toast("No hay ninguna app para abrir este enlace");
            }
        } catch (Exception e) {
            toast("No se pudo abrir el enlace externo");
        }
        return true;
    }

    private String searchUrl(String query) {
        try {
            return engine()[2] + URLEncoder.encode(query, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return engine()[2] + query;
        }
    }

    private void navigate(String input) {
        Tab tab = activeTab();
        if (tab == null || input == null) return;
        String text = input.trim();
        if (text.isEmpty()) return;
        String url;
        String lower = text.toLowerCase(Locale.US);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            url = text;
        } else if (!text.contains(" ") && text.contains(".")
                && !text.startsWith(".") && !text.endsWith(".")) {
            url = "https://" + text;
        } else if (!text.contains(" ") && lower.startsWith("localhost")) {
            url = "http://" + text;
        } else {
            url = searchUrl(text); // Google por defecto
            if (!tab.privateMode) recordRecentSearch(text);
        }
        tab.isHome = false;
        tab.url = url;
        applyDesktopForUrl(tab, url);
        tab.web.loadUrl(url);
        setBarMinimized(false);
        updateChrome();
    }

    /** Boton de inicio segun el ajuste: Prisma, buscador o URL personalizada. */
    private void goHome(Tab tab) {
        String choice = homeChoice();
        if ("engine".equals(choice)) {
            tab.isHome = false;
            tab.url = engine()[3];
            tab.title = engine()[1];
            tab.web.loadUrl(engine()[3]);
        } else if ("custom".equals(choice)) {
            String custom = prefs.getString("home_custom_url", "").trim();
            if (custom.isEmpty()) {
                loadPrismaHome(tab);
            } else {
                String url = custom.toLowerCase(Locale.US).startsWith("http") ? custom : "https://" + custom;
                tab.isHome = false;
                tab.url = url;
                tab.web.loadUrl(url);
            }
        } else {
            loadPrismaHome(tab);
        }
        if (tab == activeTab()) updateChrome();
        saveTabs();
    }

    private void loadPrismaHome(Tab tab) {
        tab.isHome = true;
        tab.url = HOME_URL;
        tab.title = "Inicio · Prisma Glass";
        tab.favicon = null;
        tab.web.stopLoading();
        tab.web.loadUrl("about:blank");
        if (tab == activeTab()) {
            refreshHome();
            updateChrome();
        }
    }

    // ---------- página de inicio nativa ----------
    private int homeInk() { return Color.WHITE; }
    private int homeInkSub() { return Color.argb(232, 255, 255, 255); }

    private Drawable homeCardDrawable(float radiusDp) {
        return new G2.DrawableG2(new int[]{argbOf(196, blend(tA(), tC(), 0.35f)),
                        argbOf(182, blend(tC(), tB(), 0.30f)), argbOf(196, deep(tC(), 0.18f))},
                dp(radiusDp), Color.argb(150, 255, 255, 255), Math.max(1, dp(1)), true);
    }

    private static final String[][] HOME_SECTIONS = {
            {"accesos", "Accesos directos"},
            {"noticias", "Noticias"},
            {"favoritos", "Favoritos"},
            {"lectura", "Lista de lectura"},
            {"recientes", "Recientes"},
    };

    private List<String> sectionOrder() {
        List<String> order = new ArrayList<>();
        String saved = prefs.getString("home_sections_order", "");
        if (!saved.isEmpty()) {
            for (String k : saved.split(",")) {
                for (String[] sec : HOME_SECTIONS) if (sec[0].equals(k) && !order.contains(k)) order.add(k);
            }
        }
        for (String[] sec : HOME_SECTIONS) if (!order.contains(sec[0])) order.add(sec[0]);
        return order;
    }

    private boolean sectionVisible(String key) {
        return prefs.getBoolean("home_sec_" + key, true);
    }

    private JSONArray shortcuts() {
        JSONArray arr = readArray("shortcuts");
        if (arr.length() == 0 && !prefs.getBoolean("shortcuts_init", false)) {
            String[][] def = {
                    {"YouTube", "https://m.youtube.com", "#E62117"},
                    {"Google", "https://www.google.com", "#4285F4"},
                    {"Wikipedia", "https://es.wikipedia.org", "#111111"},
                    {"Twitch", "https://www.twitch.tv", "#9146FF"},
                    {"Spotify", "https://open.spotify.com", "#1DB954"},
                    {"GitHub", "https://github.com", "#24292F"},
                    {"Reddit", "https://www.reddit.com", "#FF4500"},
            };
            for (String[] d : def) {
                JSONObject o = new JSONObject();
                try { o.put("name", d[0]); o.put("url", d[1]); o.put("color", d[2]); }
                catch (Exception ignored) { }
                arr.put(o);
            }
            prefs.edit().putString("shortcuts", arr.toString())
                    .putBoolean("shortcuts_init", true).apply();
        }

        if (!prefs.getBoolean("vivid_shortcuts_v11", false)) {
            String oldNames = "Google,YouTube,Wikipedia,GitHub,Mapas,Traductor,AliExpress";
            boolean onlyOld = arr.length() > 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null || !oldNames.contains(o.optString("name"))) onlyOld = false;
            }
            if (onlyOld) {
                JSONArray fresh = new JSONArray();
                String[][] def2 = {
                        {"YouTube", "https://m.youtube.com", "#E62117"},
                        {"Google", "https://www.google.com", "#4285F4"},
                        {"Wikipedia", "https://es.wikipedia.org", "#111111"},
                        {"Twitch", "https://www.twitch.tv", "#9146FF"},
                        {"Spotify", "https://open.spotify.com", "#1DB954"},
                        {"GitHub", "https://github.com", "#24292F"},
                        {"Reddit", "https://www.reddit.com", "#FF4500"}};
                for (String[] d : def2) {
                    JSONObject o = new JSONObject();
                    try { o.put("name", d[0]); o.put("url", d[1]); o.put("color", d[2]); }
                    catch (Exception ignored) { }
                    fresh.put(o);
                }
                arr = fresh;
                prefs.edit().putString("shortcuts", arr.toString()).apply();
            }
            prefs.edit().putBoolean("vivid_shortcuts_v11", true).apply();
        }
        return arr;
    }

    private void saveShortcuts(JSONArray arr) {
        prefs.edit().putString("shortcuts", arr.toString())
                .putBoolean("shortcuts_init", true).apply();
    }

    private String greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String base = hour < 7 ? "Buenas noches" : hour < 13 ? "Buenos días"
                : hour < 21 ? "Buenas tardes" : "Buenas noches";
        String name = prefs.getString("profile_name", "").trim();
        return name.isEmpty() ? base : base + ", " + name;
    }


    /** Degradado saturado del HTML (morado/rosa/azul), con filo luminoso. */
    private Drawable vivid(int a, int b, float radiusDp) { return vivid(a, b, radiusDp, 238); }
    private Drawable vivid(int a, int b, float radiusDp, int alpha) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.argb(alpha, Color.red(a), Color.green(a), Color.blue(a)),
                        Color.argb(alpha, Color.red(b), Color.green(b), Color.blue(b))});
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(Math.max(1, dp(1)), Color.argb(165, 255, 255, 255));
        return g;
    }

    /** Barra superior del HTML: Inicio · Menú · Pestañas · Ajustes. */
    private LinearLayout topSegmented(String selected) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(5), dp(5), dp(5), dp(5));
        bar.setBackground(vivid(blend(tA(), tOrb(0), 0.55f), tB(), 30, 244));
        bar.setElevation(dp(16));
        String[] names = {"Inicio", "Menú", "Pestañas", "Ajustes"};
        for (String name : names) {
            boolean sel = name.equals(selected);
            TextView item = label(name, 14.5f, Color.WHITE, true);
            item.setEllipsize(android.text.TextUtils.TruncateAt.END);
            item.setGravity(Gravity.CENTER);
            item.setSingleLine(true);
            item.setPadding(dp(2), dp(13), dp(2), dp(13));
            if (sel) {
                GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{Color.argb(150, 255, 255, 255), Color.argb(105, 255, 255, 255)});
                bg.setCornerRadius(dp(26));
                bg.setStroke(Math.max(1, dp(1)), Color.argb(180, 255, 255, 255));
                item.setBackground(bg);
            }
            item.setClickable(true);
            item.setContentDescription(name);
            item.setOnClickListener(v -> {
                if ("Inicio".equals(name)) { hideOverlay(); Tab t = activeTab(); if (t != null) goHome(t); }
                else if ("Menú".equals(name)) showMenu();
                else if ("Pestañas".equals(name)) showTabs();
                else showSettings();
            });
            bar.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return bar;
    }

    /** Tiempo real según la ubicación aproximada de la conexión (MET Norway, sin clave). Si falla, se dice. */
    private void loadWeather(TextView temp, TextView sub, IconView icon) {
        long last = prefs.getLong("weather_time", 0L);
        if (System.currentTimeMillis() - last < 30 * 60 * 1000L
                && !prefs.getString("weather_temp", "").isEmpty()) return;
        new Thread(() -> {
            try {
                double lat = 0, lon = 0; String city = "";
                HttpURLConnection geo = (HttpURLConnection) new URL("https://ipapi.co/json/")
                        .openConnection();
                geo.setConnectTimeout(6000); geo.setReadTimeout(6000);
                geo.setRequestProperty("User-Agent", CHROME_UA_FALLBACK);
                StringBuilder gb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                        new InputStreamReader(geo.getInputStream(), "UTF-8"))) {
                    String line; while ((line = r.readLine()) != null) gb.append(line);
                }
                JSONObject gj = new JSONObject(gb.toString());
                lat = gj.getDouble("latitude"); lon = gj.getDouble("longitude");
                city = gj.optString("city", "");
                String url = "https://api.met.no/weatherapi/locationforecast/2.0/compact"
                        + "?lat=" + lat + "&lon=" + lon;
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(6000); conn.setReadTimeout(6000);
                conn.setRequestProperty("User-Agent", CHROME_UA_FALLBACK);
                StringBuilder body = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                    String line; while ((line = r.readLine()) != null) body.append(line);
                }
                JSONObject data = new JSONObject(body.toString())
                        .getJSONObject("properties").getJSONArray("timeseries")
                        .getJSONObject(0).getJSONObject("data");
                double t = data.getJSONObject("instant").getJSONObject("details")
                        .getDouble("air_temperature");
                String symbol = "";
                if (data.has("next_1_hours")) {
                    symbol = data.getJSONObject("next_1_hours")
                            .getJSONObject("summary").optString("symbol_code", "");
                }
                String cond = symbol.startsWith("clearsky") ? "Soleado"
                        : symbol.startsWith("fair") ? "Poco nuboso"
                        : symbol.startsWith("partlycloudy") ? "Intervalos nubosos"
                        : symbol.startsWith("cloudy") ? "Nublado"
                        : symbol.contains("fog") ? "Niebla"
                        : symbol.contains("thunder") ? "Tormenta"
                        : symbol.contains("snow") ? "Nieve"
                        : symbol.contains("rain") ? "Lluvia"
                        : symbol.contains("sleet") ? "Aguanieve" : "Variable";
                String tempText = Math.round(t) + "°";
                String subText = (city.isEmpty() ? "" : city + " · ") + cond;
                prefs.edit().putString("weather_temp", tempText)
                        .putString("weather_sub", subText)
                        .putLong("weather_time", System.currentTimeMillis()).apply();
                final String cityF = city;
                mainHandler.post(() -> { temp.setText(tempText); sub.setText((cityF.isEmpty() ? "" : cityF + " · ") + t(cond)); });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if ("--°".equals(temp.getText().toString())) {
                        sub.setText(t("Sin conexión"));
                    }
                });
            }
        }).start();
    }

    private void refreshHome() {
        if (homeLayer == null) return;
        homeGlassViews.clear();
        homeLayer.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        if (Build.VERSION.SDK_INT >= 23) {
            final int[] lastY = {0};
            scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> {
                scheduleBackdrop();
                int dy = y - lastY[0];
                lastY[0] = y;
                if (dy > dp(10) && y > dp(160)) setBarMinimized(true);
                else if (dy < -dp(8) || y < dp(60)) setBarMinimized(false);
            });
        }
        homeLayer.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(44), dp(18), dp(130));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Inicio como el HTML: barra superior, saludo grande, hora/tiempo,
        // buscador de colores, chips y accesos grandes.
        content.addView(topSegmented("Inicio"), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        String profileName = prefs.getString("profile_name", "").trim();
        int hourNow = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greetBase = hourNow < 7 ? "Buenas noches" : hourNow < 13 ? "Buenos días"
                : hourNow < 21 ? "Buenas tardes" : "Buenas noches";
        TextView greetTitle = label(prefs.getBoolean("home_greeting", true)
                        ? (profileName.isEmpty() ? t(greetBase)
                                : t(greetBase) + ",\n" + profileName) : "Prisma Glass",
                42, Color.WHITE, true);
        greetTitle.setGravity(Gravity.START);
        greetTitle.setLineSpacing(0, 1.05f);
        LinearLayout.LayoutParams greetLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        greetLp.topMargin = dp(30);
        content.addView(greetTitle, greetLp);
        String dateLong = new SimpleDateFormat(english() ? "EEEE, MMMM d" : "EEEE, d 'de' MMMM", english() ? Locale.US : new Locale("es", "ES"))
                .format(new Date());
        TextView dateView = label(dateLong.substring(0, 1).toUpperCase(Locale.US) + dateLong.substring(1),
                16, homeInkSub(), false);
        dateView.setGravity(Gravity.START);
        dateView.setPadding(0, dp(8), 0, 0);
        content.addView(dateView);

        // Tarjeta hora / tiempo
        LiquidGlassLayout timeCard = glassCard(34, 0.85f, true);
        timeCard.setGradientColors(blend(tA(), tOrb(0), 0.45f), tB());
        timeCard.setOrientation(LinearLayout.HORIZONTAL);
        timeCard.setGravity(Gravity.CENTER_VERTICAL);
        timeCard.setPadding(dp(20), dp(20), dp(20), dp(20));
        LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        timeLp.topMargin = dp(24);
        content.addView(timeCard, timeLp);
        LinearLayout timeTexts = new LinearLayout(this);
        timeTexts.setOrientation(LinearLayout.VERTICAL);
        TextView clock = label(new SimpleDateFormat("HH:mm", Locale.US).format(new Date()),
                40, Color.WHITE, true);
        clock.setSingleLine(true);
        clock.setGravity(Gravity.START);
        timeTexts.addView(clock);
        String dateShort = new SimpleDateFormat("EEEE, d MMM", english() ? Locale.US : new Locale("es", "ES")).format(new Date());
        TextView clockDate = label(dateShort.substring(0, 1).toUpperCase(Locale.US) + dateShort.substring(1),
                15, homeInkSub(), false);
        clockDate.setGravity(Gravity.START);
        timeTexts.addView(clockDate);
        timeCard.addView(timeTexts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View timeDivider = new View(this);
        timeDivider.setBackgroundColor(Color.argb(110, 255, 255, 255));
        LinearLayout.LayoutParams tdLp = new LinearLayout.LayoutParams(Math.max(1, dp(1)), dp(64));
        tdLp.setMargins(dp(12), 0, dp(14), 0);
        timeCard.addView(timeDivider, tdLp);
        IconView sun = new IconView(this, IconView.Kind.SUN);
        sun.setIconColor(Color.rgb(253, 224, 71));
        sun.setContentDescription(t("Tiempo actual"));
        sun.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(34)));
        timeCard.addView(sun);
        LinearLayout weatherTexts = new LinearLayout(this);
        weatherTexts.setOrientation(LinearLayout.VERTICAL);
        weatherTexts.setPadding(dp(10), 0, 0, 0);
        String cachedTemp = prefs.getString("weather_temp", "");
        TextView temp = label(cachedTemp.isEmpty() ? "--°" : cachedTemp, 34, Color.WHITE, true);
        temp.setSingleLine(true);
        temp.setGravity(Gravity.START);
        weatherTexts.addView(temp);
        String cachedSub = prefs.getString("weather_sub", "");
        TextView weatherSub = label(cachedSub.isEmpty() ? "Cargando…" : cachedSub,
                14, homeInkSub(), false);
        weatherSub.setSingleLine(true);
        loadWeather(temp, weatherSub, sun);
        weatherSub.setGravity(Gravity.START);
        weatherTexts.addView(weatherSub);
        timeCard.addView(weatherTexts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Buscador Google de colores con micro
        LiquidGlassLayout searchCard = glassCard(34, 0.85f, true);
        searchCard.setGradientColors(tC(), tB());
        searchCard.setElevation(dp(14));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.topMargin = dp(18);
        content.addView(searchCard, searchLp);
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(dp(22), dp(6), dp(8), dp(6));
        searchCard.addView(searchRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(66)));
        TextView gLetter = label("G", 24, Color.rgb(125, 211, 252), true);
        searchRow.addView(gLetter);
        EditText homeSearch = new EditText(this);
        homeSearch.setHint(t("Buscar en Google"));
        homeSearch.setHintTextColor(Color.argb(235, 255, 255, 255));
        homeSearch.setTextColor(Color.WHITE);
        homeSearch.setTextSize(18);
        homeSearch.setSingleLine(true);
        homeSearch.setBackgroundColor(Color.TRANSPARENT);
        homeSearch.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        homeSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        homeSearch.setPadding(dp(14), 0, dp(4), 0);
        homeSearch.setContentDescription(t("Buscar en la página de inicio"));
        searchRow.addView(homeSearch, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        IconView mic = new IconView(this, IconView.Kind.MIC);
        mic.setIconColor(Color.WHITE);
        mic.setBackground(vivid(lighten(tOrb(1), 0.18f), tB(), 26, 235));
        mic.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        mic.setClickable(true);
        mic.setContentDescription(t("Buscar por voz"));
        mic.setOnClickListener(v -> startVoiceSearch());
        searchRow.addView(mic);
        LinearLayout homeSuggestions = new LinearLayout(this);
        homeSuggestions.setOrientation(LinearLayout.VERTICAL);
        homeSuggestions.setPadding(dp(10), 0, dp(10), dp(10));
        homeSuggestions.setVisibility(View.GONE);
        searchCard.addView(homeSuggestions);
        homeSearch.setOnEditorActionListener((v, actionId, event) -> {
            navigate(homeSearch.getText().toString());
            hideKeyboard();
            return true;
        });
        homeSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                renderHomeSuggestions(homeSuggestions, s.toString());
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        // Chips de búsqueda
        LinearLayout chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams chipsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipsLp.topMargin = dp(16);
        content.addView(chipsRow, chipsLp);
        String[] homeChips = {"noticias", "tiempo hoy", "recetas"};
        int[] chipColors = {tOrb(2), tOrb(4), tOrb(1)};
        for (int ci = 0; ci < homeChips.length; ci++) {
            final String term = homeChips[ci];
            int cc = deep(chipColors[ci], 0.18f);
            TextView chip = label(term, 15, Color.WHITE, true);
            chip.setSingleLine(true);
            chip.setPadding(dp(20), dp(12), dp(20), dp(12));
            chip.setBackground(ripple(vivid(cc, blend(cc, tB(), 0.35f), 26, 238), 26));
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipLp.rightMargin = dp(10);
            chip.setLayoutParams(chipLp);
            chip.setClickable(true);
            chip.setOnClickListener(v -> navigate(term));
            chipsRow.addView(chip);
        }

        // Secciones en el orden elegido por el usuario
        for (String key : sectionOrder()) {
            if (!sectionVisible(key)) continue;
            switch (key) {
                case "accesos": buildShortcutsSection(content); break;
                case "noticias": buildNewsSection(content); break;
                case "favoritos": buildSavedSection(content, "Favoritos", "bookmarks",
                        "Guarda páginas con la estrella del menú y aparecerán aquí."); break;
                case "lectura": buildSavedSection(content, "Lista de lectura", "reading_list",
                        "Guarda artículos para leer luego desde el menú."); break;
                case "recientes": buildSavedSection(content, "Recientes", "history",
                        "Tus últimas páginas visitadas aparecerán aquí."); break;
            }
        }

        TextView personalizeBtn = label("Personalizar inicio", 15, homeInk(), true);
        personalizeBtn.setPadding(dp(20), dp(13), dp(20), dp(13));
        personalizeBtn.setBackground(ripple(homeCardDrawable(26), 26));
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pbLp.gravity = Gravity.CENTER_HORIZONTAL;
        pbLp.topMargin = dp(28);
        personalizeBtn.setLayoutParams(pbLp);
        personalizeBtn.setClickable(true);
        personalizeBtn.setOnClickListener(v -> showHomePersonalize());
        content.addView(personalizeBtn);
        content.setFocusableInTouchMode(true);
        content.requestFocus();
        if (root != null) root.postDelayed(this::captureBackdrop, 90);
    }

    private LinearLayout homeQuickAction(IconView.Kind kind, String text, Runnable action) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        box.setLayoutParams(lp);
        LiquidGlassLayout circle = glassCard(0, 0.34f, true);
        circle.setGravity(Gravity.CENTER);
        circle.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(56)));
        circle.setClickable(true);
        circle.setContentDescription(text);
        IconView icon = new IconView(this, kind);
        icon.setIconColor(homeInk());
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(27), dp(27)));
        circle.addView(icon);
        circle.setOnClickListener(v -> action.run());
        box.addView(circle);
        TextView t = label(text, 11.5f, homeInk(), true);
        t.setPadding(0, dp(6), 0, 0);
        box.addView(t);
        return box;
    }

    private TextView homeSectionTitle(LinearLayout parent, String title, String actionText, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(32);
        rowLp.bottomMargin = dp(12);
        parent.addView(row, rowLp);
        TextView t = label(title, 24, homeInk(), true);
        t.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (actionText != null) {
            TextView a = label(actionText, 14, Color.argb(235, 255, 255, 255), true);
            a.setPadding(dp(10), dp(6), dp(4), dp(6));
            a.setClickable(true);
            a.setOnClickListener(v -> action.run());
            row.addView(a);
        }
        return t;
    }

    private void buildShortcutsSection(LinearLayout content) {
        homeSectionTitle(content, "Accesos rápidos", "Editar", this::showShortcutsEditor);
        // Un solo panel de cristal con la rejilla dentro, como una
        // pantalla de inicio iOS: iconos grandes, sin tarjetitas.
        JSONArray arr = shortcuts();
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        content.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        int screenDp = (int) (getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density);
        int cellW = dp((screenDp - 36) / 4);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final int index = i;
            final String name = o.optString("name", "Web");
            final String url = o.optString("url");
            int color;
            try { color = Color.parseColor(o.optString("color", "#38BDF8")); }
            catch (Exception e) { color = theme().accent; }
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(dp(2), dp(8), dp(2), dp(8));
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = cellW;
            glp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            cell.setLayoutParams(glp);
            cell.setClickable(true);
            cell.setContentDescription(name);
            View ico = siteIcon(url, name, 68, color, 20);
            ico.setElevation(dp(6));
            cell.addView(ico);
            TextView nameView = label(name, 13, homeInk(), true);
            nameView.setSingleLine(true);
            nameView.setPadding(0, dp(7), 0, 0);
            cell.addView(nameView);
            cell.setOnClickListener(v -> navigate(url));
            cell.setOnLongClickListener(v -> { editShortcut(index); return true; });
            grid.addView(cell);
        }
        LinearLayout add = new LinearLayout(this);
        add.setOrientation(LinearLayout.VERTICAL);
        add.setGravity(Gravity.CENTER_HORIZONTAL);
        add.setPadding(dp(2), dp(8), dp(2), dp(8));
        GridLayout.LayoutParams alp = new GridLayout.LayoutParams();
        alp.width = cellW;
        alp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        add.setLayoutParams(alp);
        add.setClickable(true);
        add.setContentDescription(t("Añadir acceso directo"));
        FrameLayout plusBox = new FrameLayout(this);
        plusBox.setBackground(ripple(vivid(blend(tC(), tA(), 0.3f), deep(tC(), 0.2f), 20, 240), 20));
        plusBox.setLayoutParams(new LinearLayout.LayoutParams(dp(68), dp(68)));
        IconView plus = new IconView(this, IconView.Kind.PLUS);
        plus.setIconColor(homeInk());
        FrameLayout.LayoutParams plusLp = new FrameLayout.LayoutParams(dp(30), dp(30));
        plusLp.gravity = Gravity.CENTER;
        plus.setLayoutParams(plusLp);
        plusBox.addView(plus);
        add.addView(plusBox);
        TextView addText = label("Añadir", 13, homeInk(), true);
        addText.setPadding(0, dp(7), 0, 0);
        add.addView(addText);
        add.setOnClickListener(v -> editShortcut(-1));
        grid.addView(add);
    }

    private void buildSavedSection(LinearLayout content, String title, String key, String emptyHint) {
        homeSectionTitle(content, title, "Ver todo", () -> {
            if ("bookmarks".equals(key)) showList(true);
            else if ("history".equals(key)) showList(false);
            else showReadingList();
        });
        JSONArray arr = readArray(key);
        // Panel único con filas y separadores finos, estilo Settings.
        LiquidGlassLayout panel = glassCard(30, 0.42f, true);
        panel.setPadding(dp(8), dp(6), dp(8), dp(6));
        content.addView(panel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        int shown = 0;
        for (int i = 0; i < arr.length() && shown < 4; i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final String url = o.optString("url");
            if (url.isEmpty() || HOME_URL.equals(url)) continue;
            String itemTitle = o.optString("title", url);
            if (shown > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(darkUi() ? Color.argb(40, 255, 255, 255)
                        : Color.argb(30, 15, 23, 42));
                LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
                dLp.setMargins(dp(62), 0, dp(8), 0);
                panel.addView(divider, dLp);
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(10), dp(8), dp(10));
            row.setClickable(true);
            View siteIco = siteIcon(url, itemTitle, 44, theme().accent, 14);
            LinearLayout.LayoutParams monoLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            monoLp.rightMargin = dp(13);
            siteIco.setLayoutParams(monoLp);
            row.addView(siteIco);
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView t = label(itemTitle, 15.5f, homeInk(), true);
            t.setGravity(Gravity.START);
            t.setSingleLine(true);
            texts.addView(t);
            TextView d = label(prettyDomain(url), 12.5f, homeInkSub(), false);
            d.setGravity(Gravity.START);
            d.setSingleLine(true);
            texts.addView(d);
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            IconView chevron = new IconView(this, IconView.Kind.CHEVRON_R);
            chevron.setIconColor(homeInkSub());
            chevron.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(18)));
            row.addView(chevron);
            row.setOnClickListener(v -> navigate(url));
            panel.addView(row);
            shown++;
        }
        if (shown == 0) {
            TextView empty = label(emptyHint, 13.5f, homeInkSub(), false);
            empty.setGravity(Gravity.START);
            empty.setPadding(dp(12), dp(12), dp(12), dp(12));
            panel.addView(empty);
        }
    }

    // ---------- noticias RSS ----------
    private static final String[][] NEWS_TOPICS = {
            {"general", "General", "https://news.google.com/rss?hl=es&gl=ES&ceid=ES:es"},
            {"tecnologia", "Tecnología", "https://news.google.com/rss/search?q=tecnolog%C3%ADa&hl=es&gl=ES&ceid=ES:es"},
            {"videojuegos", "Videojuegos", "https://news.google.com/rss/search?q=videojuegos&hl=es&gl=ES&ceid=ES:es"},
            {"deportes", "Deportes", "https://news.google.com/rss/search?q=deportes&hl=es&gl=ES&ceid=ES:es"},
            {"ciencia", "Ciencia", "https://news.google.com/rss/search?q=ciencia&hl=es&gl=ES&ceid=ES:es"},
            {"economia", "Economía", "https://news.google.com/rss/search?q=econom%C3%ADa&hl=es&gl=ES&ceid=ES:es"},
            {"cultura", "Cultura", "https://news.google.com/rss/search?q=cultura&hl=es&gl=ES&ceid=ES:es"},
    };

    private String newsTopic() { return prefs.getString("news_topic", "general"); }

    private void buildNewsSection(LinearLayout content) {
        homeSectionTitle(content, "Noticias", "Actualizar", () -> {
            prefs.edit().remove("news_time_" + newsTopic()).apply();
            refreshHome();
        });
        HorizontalScrollView chipsScroll = new HorizontalScrollView(this);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        content.addView(chipsScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chipsScroll.addView(chips);
        for (String[] topic : NEWS_TOPICS) {
            boolean selected = topic[0].equals(newsTopic());
            TextView chip = label(topic[1], 13,
                    selected ? Color.WHITE : homeInk(), true);
            chip.setPadding(dp(15), dp(8), dp(15), dp(8));
            if (selected) {
                GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{blend(theme().accent, Color.BLACK, 0.30f), blend(theme().orbs[1], Color.BLACK, 0.30f)});
                bg.setCornerRadius(dp(20));
                chip.setBackground(ripple(bg, 20));
            } else {
                chip.setBackground(ripple(homeCardDrawable(20), 20));
            }
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipLp.rightMargin = dp(8);
            chipLp.bottomMargin = dp(12);
            chip.setLayoutParams(chipLp);
            chip.setClickable(true);
            chip.setOnClickListener(v -> {
                prefs.edit().putString("news_topic", topic[0]).apply();
                refreshHome();
            });
            chips.addView(chip);
        }
        LinearLayout newsList = new LinearLayout(this);
        newsList.setOrientation(LinearLayout.VERTICAL);
        content.addView(newsList);
        renderNews(newsList, readArray("news_cache_" + newsTopic()));
        long cachedAt = prefs.getLong("news_time_" + newsTopic(), 0);
        if (System.currentTimeMillis() - cachedAt > 30 * 60000L) {
            fetchNews(newsList);
        }
    }

    private void renderNews(LinearLayout list, JSONArray items) {
        list.removeAllViews();
        if (items.length() == 0) {
            TextView loading = label(isOnline()
                            ? "Cargando titulares…"
                            : "Sin conexión: las noticias aparecerán cuando vuelva internet.",
                    13, homeInkSub(), false);
            loading.setGravity(Gravity.START);
            loading.setPadding(dp(4), dp(4), dp(4), dp(8));
            list.addView(loading);
            return;
        }
        // Primer titular como héroe; el resto en un panel con separadores.
        LiquidGlassLayout panel = null;
        for (int i = 0; i < items.length() && i < 6; i++) {
            JSONObject o = items.optJSONObject(i);
            if (o == null) continue;
            final String url = o.optString("url");
            String meta = o.optString("source", "Noticias");
            String when = relativeTime(o.optLong("time", 0));
            if (!when.isEmpty()) meta += " · " + when;
            if (i == 0) {
                LiquidGlassLayout heroCard = glassCard(32, 0.30f, true);
                heroCard.setPadding(dp(20), dp(18), dp(20), dp(18));
                heroCard.setElevation(dp(16));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(10);
                heroCard.setLayoutParams(lp);
                heroCard.setClickable(true);
                TextView metaView = label(meta.toUpperCase(Locale.US), 11, accentInk(), true);
                metaView.setGravity(Gravity.START);
                metaView.setLetterSpacing(0.08f);
                heroCard.addView(metaView);
                TextView titleView = label(o.optString("title"), 21, homeInk(), true);
                titleView.setGravity(Gravity.START);
                titleView.setMaxLines(4);
                titleView.setLineSpacing(0, 1.08f);
                titleView.setPadding(0, dp(7), 0, 0);
                heroCard.addView(titleView);
                heroCard.setOnClickListener(v -> navigate(url));
                list.addView(heroCard);
                panel = glassCard(30, 0.42f, true);
                panel.setPadding(dp(8), dp(6), dp(8), dp(6));
                list.addView(panel, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            } else if (panel != null) {
                if (i > 1) {
                    View divider = new View(this);
                    divider.setBackgroundColor(darkUi() ? Color.argb(40, 255, 255, 255)
                            : Color.argb(30, 15, 23, 42));
                    LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
                    dLp.setMargins(dp(14), 0, dp(8), 0);
                    panel.addView(divider, dLp);
                }
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(dp(12), dp(11), dp(10), dp(11));
                row.setClickable(true);
                TextView metaView = label(meta.toUpperCase(Locale.US), 10.5f, accentInk(), true);
                metaView.setGravity(Gravity.START);
                metaView.setLetterSpacing(0.08f);
                row.addView(metaView);
                TextView titleView = label(o.optString("title"), 15.5f, homeInk(), true);
                titleView.setGravity(Gravity.START);
                titleView.setMaxLines(3);
                titleView.setPadding(0, dp(4), 0, 0);
                row.addView(titleView);
                row.setOnClickListener(v -> navigate(url));
                panel.addView(row);
            }
        }
        if (panel != null) root.postDelayed(this::captureBackdrop, 60);
    }

    private String relativeTime(long time) {
        if (time <= 0) return "";
        long diff = System.currentTimeMillis() - time;
        if (diff < 3600000L) return "hace " + Math.max(1, diff / 60000) + " min";
        if (diff < 86400000L) return "hace " + (diff / 3600000) + " h";
        return "hace " + (diff / 86400000) + " d";
    }

    private void fetchNews(LinearLayout list) {
        final String topic = newsTopic();
        String feed = NEWS_TOPICS[0][2];
        for (String[] t : NEWS_TOPICS) if (t[0].equals(topic)) feed = t[2];
        final String feedUrl = feed;
        final int seq = ++newsSeq;
        new Thread(() -> {
            JSONArray items = new JSONArray();
            try {
                String xml = httpGet(feedUrl);
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("<item>(.*?)</item>", java.util.regex.Pattern.DOTALL)
                        .matcher(xml);
                while (m.find() && items.length() < 10) {
                    String block = m.group(1);
                    String title = xmlTag(block, "title");
                    String link = xmlTag(block, "link");
                    String date = xmlTag(block, "pubDate");
                    if (title.isEmpty() || link.isEmpty()) continue;
                    String source = "Noticias";
                    int dash = title.lastIndexOf(" - ");
                    if (dash > 10) {
                        source = title.substring(dash + 3).trim();
                        title = title.substring(0, dash).trim();
                    }
                    JSONObject o = new JSONObject();
                    o.put("title", title);
                    o.put("url", link);
                    o.put("source", source);
                    o.put("time", parseRssDate(date));
                    items.put(o);
                }
            } catch (Exception ignored) { }
            if (items.length() > 0) {
                prefs.edit().putString("news_cache_" + topic, items.toString())
                        .putLong("news_time_" + topic, System.currentTimeMillis()).apply();
            }
            mainHandler.post(() -> {
                if (seq == newsSeq && topic.equals(newsTopic()) && list.getParent() != null) {
                    renderNews(list, items.length() > 0 ? items : readArray("news_cache_" + topic));
                }
            });
        }).start();
    }

    private String xmlTag(String block, String tag) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("<" + tag + ">(.*?)</" + tag + ">", java.util.regex.Pattern.DOTALL)
                .matcher(block);
        if (!m.find()) return "";
        String v = m.group(1).trim();
        v = v.replace("<![CDATA[", "").replace("]]>", "");
        return unescapeHtml(v).trim();
    }

    private String unescapeHtml(String s) {
        return s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
                .replace("&nbsp;", " ");
    }

    private long parseRssDate(String date) {
        String[] formats = {"EEE, dd MMM yyyy HH:mm:ss zzz", "EEE, dd MMM yyyy HH:mm:ss Z"};
        for (String f : formats) {
            try {
                return new SimpleDateFormat(f, Locale.US).parse(date).getTime();
            } catch (Exception ignored) { }
        }
        return 0;
    }

    private String httpGet(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(8000);
        conn.setRequestProperty("User-Agent", CHROME_UA_FALLBACK);
        conn.setRequestProperty("Accept-Language", "es-ES,es;q=0.9");
        StringBuilder out = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                out.append(line).append('\n');
                if (out.length() > 900000) break;
            }
        } finally {
            conn.disconnect();
        }
        return out.toString();
    }

    // ---------- sugerencias en vivo ----------
    private void fetchWebSuggestions(String query, java.util.function.Consumer<List<String>> done) {
        new Thread(() -> {
            List<String> out = new ArrayList<>();
            try {
                String q = URLEncoder.encode(query, "UTF-8");
                String url;
                if ("duckduckgo".equals(engineKey())) {
                    url = "https://duckduckgo.com/ac/?q=" + q + "&type=list";
                } else if ("bing".equals(engineKey())) {
                    url = "https://api.bing.com/osjson.aspx?query=" + q;
                } else {
                    url = "https://suggestqueries.google.com/complete/search?client=firefox&hl=es&q=" + q;
                }
                JSONArray arr = new JSONArray(httpGet(url));
                JSONArray list = arr.optJSONArray(1);
                if (list != null) {
                    for (int i = 0; i < list.length() && out.size() < 7; i++) {
                        String v = list.optString(i).trim();
                        if (!v.isEmpty()) out.add(v);
                    }
                }
            } catch (Exception ignored) { }
            mainHandler.post(() -> done.accept(out));
        }).start();
    }

    private void renderHomeSuggestions(LinearLayout box, String rawQuery) {
        String q = rawQuery == null ? "" : rawQuery.trim();
        box.removeAllViews();
        if (q.isEmpty()) {
            box.setVisibility(View.GONE);
            return;
        }
        box.setVisibility(View.VISIBLE);
        final int seq = ++suggestionSeq;
        // Primero lo local: historial y favoritos que coinciden
        int shown = 0;
        String lower = q.toLowerCase(Locale.US);
        for (String key : new String[]{"bookmarks", "history"}) {
            JSONArray arr = readArray(key);
            for (int i = 0; i < arr.length() && shown < 3; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String url = o.optString("url");
                String title = o.optString("title", url);
                if (!title.toLowerCase(Locale.US).contains(lower)
                        && !url.toLowerCase(Locale.US).contains(lower)) continue;
                box.addView(homeSuggestionRow(IconView.Kind.HISTORY, title, prettyDomain(url), url));
                shown++;
            }
        }
        final LinearLayout webBox = new LinearLayout(this);
        webBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(webBox);
        mainHandler.postDelayed(() -> {
            if (seq != suggestionSeq) return;
            fetchWebSuggestions(q, suggestions -> {
                if (seq != suggestionSeq || box.getParent() == null) return;
                webBox.removeAllViews();
                for (String suggestion : suggestions) {
                    webBox.addView(homeSuggestionRow(IconView.Kind.SEARCH, suggestion, null, suggestion));
                }
            });
        }, 220);
    }

    private LinearLayout homeSuggestionRow(IconView.Kind kind, String title, String sub, String target) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(10), dp(8), dp(10));
        row.setClickable(true);
        IconView icon = new IconView(this, kind);
        icon.setIconColor(homeInkSub());
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));
        row.addView(icon);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, 0, 0);
        TextView t = label(title, 16, homeInk(), false);
        t.setGravity(Gravity.START);
        t.setSingleLine(true);
        texts.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView d = label(sub, 12, homeInkSub(), false);
            d.setGravity(Gravity.START);
            d.setSingleLine(true);
            texts.addView(d);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.setOnClickListener(v -> {
            hideKeyboard();
            navigate(target);
        });
        return row;
    }

    private void startVoiceSearch() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Di qué quieres buscar");
            startActivityForResult(intent, REQ_VOICE);
        } catch (Exception e) {
            toast("La búsqueda por voz no está disponible en este móvil");
        }
    }


    private void startDownload(String url, String userAgent, String contentDisposition, String mimeType) {
        if (url == null || url.startsWith("blob:") || url.startsWith("data:")) {
            toast("Descargas blob o data no compatibles con el gestor del sistema");
            return;
        }
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            String fileName = URLUtil.guessFileName(url, contentDisposition, mimeType);
            req.setTitle(fileName);
            req.setDescription("Descargando con Prisma Glass");
            req.setMimeType(mimeType);
            String cookie = CookieManager.getInstance().getCookie(url);
            if (cookie != null) req.addRequestHeader("Cookie", cookie);
            if (userAgent != null) req.addRequestHeader("User-Agent", userAgent);
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) {
                long id = dm.enqueue(req);
                recordDownload(id, fileName, url, mimeType);
                toast("Descarga iniciada: " + fileName);
            }
        } catch (Exception e) {
            toast("No se pudo iniciar la descarga");
        }
    }

    private String prettyDomain(String url) {
        if (url == null || HOME_URL.equals(url) || "about:blank".equals(url)) return "";
        try {
            String host = Uri.parse(url).getHost();
            if (host == null) return url;
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception e) {
            return url;
        }
    }

    private void updateChrome() {
        if (addressBar == null) return;
        Tab t = activeTab();
        if (t == null) return;
        if (!addressBar.hasFocus()) {
            addressBar.setText(t.isHome ? "" : prettyDomain(t.url));
        }
        if (t.privateMode) {
            lockIcon.setKind(IconView.Kind.PRIVATE);
            lockIcon.setIconColor(theme().accent);
        } else if (t.isHome) {
            lockIcon.setKind(IconView.Kind.SPARKLE);
            lockIcon.setIconColor(Color.WHITE);
        } else if (t.url != null && t.url.startsWith("https://")) {
            lockIcon.setKind(IconView.Kind.LOCK);
            lockIcon.setIconColor(Color.rgb(74, 222, 128));
        } else {
            lockIcon.setKind(IconView.Kind.WARN);
            lockIcon.setIconColor(Color.rgb(217, 119, 6));
        }
        lockIcon.setVisibility(t.isHome ? View.GONE : View.VISIBLE);
        if (t.favicon != null && !t.isHome) {
            faviconView.setImageBitmap(t.favicon);
            faviconView.setVisibility(View.VISIBLE);
        } else {
            faviconView.setVisibility(View.GONE);
        }
        backBtn.setAlpha(1f);
        if (forwardBtn != null) forwardBtn.setAlpha(t.web.canGoForward() ? 1f : 0.35f);
        if (tabsCount != null) tabsCount.setText(String.valueOf(tabs.size()));
        if (homeLayer != null) homeLayer.setVisibility(t.isHome ? View.VISIBLE : View.GONE);
        // En inicio el WebView (fondo opaco) tapaba la foto del tema:
        // oculto en inicio, visible solo con una web de verdad.
        t.web.setVisibility(t.isHome ? View.GONE : View.VISIBLE);
        if (aurora != null) aurora.setAnimating(t.isHome);
        boolean fav = isBookmarked(t.url);
        starBtn.setKind(fav ? IconView.Kind.STAR_FILL : IconView.Kind.STAR);
        starBtn.setIconColor(fav ? Color.rgb(245, 158, 11) : inkSub());
    }


    // ---------- cristal liquido: fondo real desenfocado ----------
    /** Programa una captura de la franja bajo la barra (con throttle). */
    private void scheduleBackdrop() {
        if (root == null || !glassEnabled()) return;
        long now = System.currentTimeMillis();
        if (now - lastBackdropAt < 600) {
            if (!backdropQueued) {
                backdropQueued = true;
                mainHandler.postDelayed(() -> { backdropQueued = false; captureBackdrop(); }, 620);
            }
            return;
        }
        captureBackdrop();
    }

    /**
     * Capturas reducidas (1/4) refrescadas al hacer scroll/cargar:
     * escena completa (aurora + web + inicio) para barra y hojas, y
     * solo la aurora para las tarjetas de inicio. El shader AGSL de
     * cada pieza refracta y desenfoca esa captura; sin shader, Canvas.
     */
    private boolean capturingBackdrop = false;
    private void captureBackdrop() {
        if (root == null || root.getWidth() <= 0 || root.getHeight() <= 0) return;
        if (!glassEnabled() || capturingBackdrop) return;
        capturingBackdrop = true;
        try { captureBackdropInner(); } catch (Throwable ignored) { }
        capturingBackdrop = false;
    }
    private void captureBackdropInner() {
        lastBackdropAt = System.currentTimeMillis();
        try {
            float scale = 0.08f;
            int bw = Math.max(8, Math.round(root.getWidth() * scale));
            int bh = Math.max(8, Math.round(root.getHeight() * scale));
            int[] rootLoc = new int[2];
            root.getLocationOnScreen(rootLoc);

            Bitmap scene = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas sc = new Canvas(scene);
            sc.drawColor(Color.rgb(124, 44, 214));
            sc.scale(scale, scale);
            // Solo vistas nativas: aurora y, en inicio, la capa de
            // inicio. El WebView JAMAS se dibuja fuera de pantalla:
            // eso causaba pagina -> negro -> pagina en bucle.
            if (aurora != null) aurora.draw(sc);
            Tab act = activeTab();
            if (act != null && act.isHome && homeLayer != null
                    && homeLayer.getVisibility() == View.VISIBLE) {
                homeLayer.draw(sc);
            }
            boxBlurInPlace(scene, 4);
            if (backCircle != null) backCircle.setBackdrop(scene, scale, rootLoc[0], rootLoc[1]);
            if (bottomPanel != null) bottomPanel.setBackdrop(scene, scale, rootLoc[0], rootLoc[1]);
            if (tabsCircle != null) tabsCircle.setBackdrop(scene, scale, rootLoc[0], rootLoc[1]);
            sceneGlassViews.removeIf(v -> !v.isAttachedToWindow());
            for (LiquidGlassLayout v : sceneGlassViews) {
                v.setBackdrop(scene, scale, rootLoc[0], rootLoc[1]);
            }

            if (aurora != null && !homeGlassViews.isEmpty()) {
                Bitmap home = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                Canvas hc = new Canvas(home);
                hc.drawColor(Color.rgb(124, 44, 214));
                hc.scale(scale, scale);
                aurora.draw(hc);
                boxBlurInPlace(home, 3);
                homeGlassViews.removeIf(v -> !v.isAttachedToWindow());
                for (LiquidGlassLayout v : homeGlassViews) {
                    v.setBackdrop(home, scale, rootLoc[0], rootLoc[1]);
                }
            }
        } catch (Throwable ignored) { }
    }

    private Bitmap boxBlur(Bitmap src, int radius) {
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        boxBlurInPlace(out, radius);
        return out;
    }

    /** Desenfoque por cajas separable sobre bitmap pequeno (barato). */
    private void boxBlurInPlace(Bitmap bmp, int radius) {
        int w = bmp.getWidth(), h = bmp.getHeight();
        if (w < 3 || h < 3) return;
        int[] px = new int[w * h];
        bmp.getPixels(px, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        for (int pass = 0; pass < 2; pass++) {
            // horizontal
            for (int y = 0; y < h; y++) {
                int row = y * w;
                long r = 0, g = 0, b = 0;
                for (int x = -radius; x <= radius; x++) {
                    int c = px[row + Math.max(0, Math.min(w - 1, x))];
                    r += Color.red(c); g += Color.green(c); b += Color.blue(c);
                }
                int n = radius * 2 + 1;
                for (int x = 0; x < w; x++) {
                    tmp[row + x] = Color.rgb((int) (r / n), (int) (g / n), (int) (b / n));
                    int outC = px[row + Math.max(0, x - radius)];
                    int inC = px[row + Math.min(w - 1, x + radius + 1)];
                    r += Color.red(inC) - Color.red(outC);
                    g += Color.green(inC) - Color.green(outC);
                    b += Color.blue(inC) - Color.blue(outC);
                }
            }
            // vertical
            for (int x = 0; x < w; x++) {
                long r = 0, g = 0, b = 0;
                for (int y = -radius; y <= radius; y++) {
                    int c = tmp[Math.max(0, Math.min(h - 1, y)) * w + x];
                    r += Color.red(c); g += Color.green(c); b += Color.blue(c);
                }
                int n = radius * 2 + 1;
                for (int y = 0; y < h; y++) {
                    px[y * w + x] = Color.rgb((int) (r / n), (int) (g / n), (int) (b / n));
                    int outC = tmp[Math.max(0, y - radius) * w + x];
                    int inC = tmp[Math.min(h - 1, y + radius + 1) * w + x];
                    r += Color.red(inC) - Color.red(outC);
                    g += Color.green(inC) - Color.green(outC);
                    b += Color.blue(inC) - Color.blue(outC);
                }
            }
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h);
    }

    /** Icono real de un sitio con monograma solo de reserva. */
    private View siteIcon(String url, String name, int sizeDp, int fallbackColor, float radiusDp) {
        FrameLayout box = new FrameLayout(this);
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        TextView mono = label(initialOf(name == null || name.isEmpty() ? prettyDomain(url) : name),
                Math.max(11, sizeDp * 0.4f), Color.WHITE, true);
        GradientDrawable monoBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{fallbackColor, lighten(fallbackColor, 0.3f)});
        monoBg.setCornerRadius(dp(radiusDp));
        mono.setBackground(monoBg);
        box.addView(mono, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable imgBg = new GradientDrawable();
        imgBg.setColor(Color.WHITE);
        imgBg.setCornerRadius(dp(radiusDp));
        img.setBackground(imgBg);
        img.setVisibility(View.GONE);
        box.addView(img, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        roundClip(box, radiusDp);
        FaviconLoader.load(this, img, url);
        return box;
    }

    // ---------- capas (menú, pestañas, ajustes, listas) ----------
    private void hideOverlay() {
        settingsOpen = false;
        if (tts != null) tts.stop();
        Tab t = activeTab();
        if (t != null) t.web.clearMatches();
        overlay.removeAllViews();
        overlay.setVisibility(View.GONE);
    }

    private void animateIn(View v, float fromY) {
        v.setAlpha(0f);
        v.setTranslationY(dp(fromY));
        v.animate().alpha(1f).translationY(0).setDuration(340)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    /** Hoja deslizante: arrastrar el asa/cabecera hacia abajo la cierra. */
    private void attachSheetDrag(View sheet, View handle) {
        final float[] startY = {0f};
        handle.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    startY[0] = e.getRawY();
                    sheet.animate().cancel();
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    float dy = Math.max(0f, e.getRawY() - startY[0]);
                    sheet.setTranslationY(dy);
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    if (sheet.getTranslationY() > dp(110)) {
                        sheet.animate().translationY(sheet.getHeight())
                                .alpha(0f).setDuration(220)
                                .withEndAction(this::hideOverlay).start();
                    } else {
                        sheet.animate().translationY(0).setDuration(240)
                                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                .start();
                    }
                    return true;
                default:
                    return false;
            }
        });
    }

    private LinearLayout overlayShell(String title, String subtitle) {
        return overlayShell(title, subtitle, false);
    }

    /**
     * Cabecera de capa. En modo solido (ajustes, listas, descargas,
     * extensiones) el fondo es opaco y legible: no se ve lo de detras.
     * La pildora inferior no se mueve: la capa va por encima.
     */
    private LinearLayout overlayShell(String title, String subtitle, boolean solid) {
        settingsOpen = false;
        overlay.removeAllViews();
        overlay.setVisibility(View.VISIBLE);
        // Fondo saturado como el HTML, nada de velo gris.
        AuroraBackground bg = new AuroraBackground(this);
        bg.setTheme(theme().base, theme().orbs, theme().wallpaper);
        overlay.addView(bg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LiquidGlassLayout sheet = glassCard(38, 0.88f, false);
        sheet.setGradientColors(tA(), tC());
        sheet.setPadding(dp(18), dp(16), dp(18), dp(18));
        FrameLayout.LayoutParams sheetLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        sheetLp.setMargins(0, dp(34), 0, dp(88));
        overlay.addView(sheet, sheetLp);

        boolean segmented = "Pestañas".equals(title) || "Ajustes".equals(title);
        if (segmented) {
            sheet.addView(topSegmented(title), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams shellLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        shellLp.topMargin = dp(segmented ? 24 : 6);
        sheet.addView(shell, shellLp);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = label(title, 40, Color.WHITE, true);
        titleView.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        titles.addView(titleView);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = label(subtitle, 15.5f, inkSub(), false);
            sub.setGravity(Gravity.START);
            sub.setPadding(0, dp(4), 0, 0);
            titles.addView(sub);
        }
        header.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!"Ajustes".equals(title)) {
            IconView close = new IconView(this, IconView.Kind.CLOSE);
            close.setIconColor(Color.WHITE);
            close.setBackground(ripple(vivid(lighten(tOrb(1), 0.15f), tB(), 27), 27));
            close.setLayoutParams(new LinearLayout.LayoutParams(dp(54), dp(54)));
            close.setClickable(true);
            close.setContentDescription(t("Cerrar"));
            close.setOnClickListener(v -> hideOverlay());
            header.addView(close);
        }
        shell.addView(header);
        attachSheetDrag(sheet, header);
        animateIn(sheet, 40);
        root.postDelayed(this::captureBackdrop, 70);
        return shell;
    }

    private void showTabs() {
        Tab current = activeTab();
        if (current != null) captureThumbnail(current);
        LinearLayout shell = overlayShell("Pestañas", tabs.size() + (tabs.size() == 1 ? " ventana abierta" : " ventanas abiertas"), true);
        LinearLayout tabSearchRow = new LinearLayout(this);
        tabSearchRow.setOrientation(LinearLayout.HORIZONTAL);
        tabSearchRow.setGravity(Gravity.CENTER_VERTICAL);
        tabSearchRow.setPadding(dp(15), 0, dp(10), 0);
        tabSearchRow.setBackground(vivid(lighten(tA(), 0.14f), lighten(tB(), 0.08f), 29));
        LinearLayout.LayoutParams tabSearchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
        tabSearchLp.topMargin = dp(18);
        shell.addView(tabSearchRow, tabSearchLp);
        IconView tabSearchIcon = new IconView(this, IconView.Kind.SEARCH);
        tabSearchIcon.setIconColor(Color.WHITE);
        tabSearchIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));
        tabSearchRow.addView(tabSearchIcon);
        EditText tabFilter = new EditText(this);
        tabFilter.setHint(t("Buscar entre pestañas abiertas"));
        tabFilter.setHintTextColor(Color.argb(240, 255, 255, 255));
        tabFilter.setTextColor(Color.WHITE);
        tabFilter.setTextSize(16);
        tabFilter.setSingleLine(true);
        tabFilter.setBackgroundColor(Color.TRANSPARENT);
        tabFilter.setPadding(dp(10), 0, dp(4), 0);
        tabSearchRow.addView(tabFilter, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(16);
        shell.addView(scroll, scrollLp);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        scroll.addView(grid, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int screenDp = (int) (getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density);
        int cardW = dp((screenDp - 96) / 2);

        Runnable renderTabs = () -> {
            grid.removeAllViews();
        for (int i = 0; i < tabs.size(); i++) {
            final int index = i;
            Tab tab = tabs.get(i);
            String query = tabFilter.getText().toString().trim().toLowerCase(Locale.US);
            if (!query.isEmpty()
                    && !tab.title.toLowerCase(Locale.US).contains(query)
                    && !tab.url.toLowerCase(Locale.US).contains(query)) continue;
            boolean active = i == activeIndex;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(10), dp(10), dp(10), dp(12));
            card.setBackground(ripple(vivid(active ? tA() : deep(tC(), 0.05f),
                    active ? tB() : deep(blend(tC(), tA(), 0.4f), 0.15f), 30, 244), 30));
            card.setElevation(dp(10));
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = cardW;
            glp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            glp.setMargins(dp(6), dp(6), dp(6), dp(6));
            card.setLayoutParams(glp);
            card.setClickable(true);
            card.setOnClickListener(v -> switchTab(index));

            // Miniatura o marcador de cristal con monograma
            FrameLayout thumbBox = new FrameLayout(this);
            thumbBox.setBackground(vivid(tOrb(0), tOrb(3), 22));
            roundClip(thumbBox, 20);
            LinearLayout.LayoutParams thumbLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(132));
            card.addView(thumbBox, thumbLp);
            if (tab.thumbnail != null) {
                ImageView thumb = new ImageView(this);
                thumb.setImageBitmap(tab.thumbnail);
                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                thumbBox.addView(thumb, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            } else if (tab.isHome) {
                IconView spark = new IconView(this, IconView.Kind.SPARKLE);
                spark.setIconColor(Color.WHITE);
                FrameLayout.LayoutParams spLp = new FrameLayout.LayoutParams(dp(52), dp(52));
                spLp.gravity = Gravity.CENTER;
                spark.setLayoutParams(spLp);
                thumbBox.addView(spark);
            } else {
                View bigIcon = siteIcon(tab.url, tab.title, 62, theme().accent, 18);
                FrameLayout.LayoutParams biLp = new FrameLayout.LayoutParams(dp(62), dp(62));
                biLp.gravity = Gravity.CENTER;
                bigIcon.setLayoutParams(biLp);
                thumbBox.addView(bigIcon);
            }
            IconView closeTab = new IconView(this, IconView.Kind.CLOSE);
            closeTab.setIconColor(Color.WHITE);
            closeTab.setBackground(ripple(glassDrawable(Color.argb(120, 15, 23, 42), 17), 17));
            FrameLayout.LayoutParams closeLp = new FrameLayout.LayoutParams(dp(34), dp(34));
            closeLp.gravity = Gravity.TOP | Gravity.END;
            closeLp.setMargins(0, dp(7), dp(7), 0);
            closeTab.setLayoutParams(closeLp);
            closeTab.setClickable(true);
            closeTab.setContentDescription(t("Cerrar pestaña"));
            closeTab.setOnClickListener(v -> { closeTab(index); showTabs(); });
            thumbBox.addView(closeTab);

            LinearLayout meta = new LinearLayout(this);
            meta.setOrientation(LinearLayout.HORIZONTAL);
            meta.setGravity(Gravity.CENTER_VERTICAL);
            meta.setPadding(dp(4), dp(10), dp(2), 0);
            if (tab.isHome) {
                IconView globe = new IconView(this, IconView.Kind.SPARKLE);
                globe.setIconColor(theme().accent);
                LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(dp(20), dp(20));
                gLp.rightMargin = dp(7);
                globe.setLayoutParams(gLp);
                meta.addView(globe);
            } else {
                View fav = siteIcon(tab.url, tab.title, 20, theme().accent, 6);
                LinearLayout.LayoutParams favLp = new LinearLayout.LayoutParams(dp(20), dp(20));
                favLp.rightMargin = dp(7);
                fav.setLayoutParams(favLp);
                meta.addView(fav);
            }
            TextView domain = label(tab.isHome ? "Inicio" : prettyDomain(tab.url), 12.5f, Color.WHITE, true);
            domain.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            domain.setSingleLine(true);
            meta.addView(domain, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (tab.privateMode) {
                TextView priv = label("Privada", 11, Color.WHITE, true);
                priv.setPadding(dp(9), dp(3), dp(9), dp(3));
                priv.setBackground(glassDrawable(argbOf(220, deep(tA(), 0.25f)), 12));
                meta.addView(priv);
            }
            if (active) {
                TextView badge = label("Activa", 11, deep(tA(), 0.35f), true);
                badge.setPadding(dp(7), dp(3), dp(7), dp(3));
                badge.setBackground(glassDrawable(Color.argb(235, 255, 255, 255), 12));
                meta.addView(badge);
            }
            IconView pin = new IconView(this, IconView.Kind.PIN);
            pin.setIconColor(tab.pinned ? Color.rgb(217, 119, 6) : inkSub());
            pin.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
            pin.setClickable(true);
            pin.setContentDescription(tab.pinned ? "Desfijar pestaña" : "Fijar pestaña");
            pin.setOnClickListener(v -> {
                tab.pinned = !tab.pinned;
                toast(tab.pinned ? "Pestaña fijada: no se cerrará con «Cerrar otras»" : "Pestaña desfijada");
                showTabs();
            });
            meta.addView(pin);
            card.addView(meta);

            TextView titleView = label(tab.title, 15, ink(), true);
            titleView.setGravity(Gravity.START);
            titleView.setMaxLines(2);
            titleView.setPadding(dp(4), dp(5), dp(2), 0);
            card.addView(titleView);
            grid.addView(card);
            card.setAlpha(0f);
            card.setScaleX(0.94f);
            card.setScaleY(0.94f);
            card.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setStartDelay(i * 45L).setDuration(300).start();
        }

        };
        renderTabs.run();
        tabFilter.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { renderTabs.run(); }
            @Override public void afterTextChanged(Editable s) { }
        });

        LinearLayout newTab = new LinearLayout(this);
        newTab.setOrientation(LinearLayout.HORIZONTAL);
        newTab.setGravity(Gravity.CENTER);
        newTab.setBackground(ripple(vivid(deep(tOrb(2), 0.15f), deep(tC(), 0.08f), 32), 32));
        newTab.setElevation(dp(12));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
        nlp.topMargin = dp(12);
        newTab.setLayoutParams(nlp);
        newTab.setClickable(true);
        IconView plus = new IconView(this, IconView.Kind.PLUS);
        plus.setIconColor(ink());
        plus.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
        newTab.addView(plus);
        TextView newTabText = label("  Nueva pestaña", 17, ink(), true);
        newTab.addView(newTabText);
        newTab.setOnClickListener(v -> openInNewTab(HOME_URL, true));
        shell.addView(newTab);

        LinearLayout tabActions = new LinearLayout(this);
        tabActions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams taLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        taLp.topMargin = dp(10);
        shell.addView(tabActions, taLp);
        tabActions.addView(tabActionButton(IconView.Kind.PRIVATE, "Privada",
                () -> openInNewTab(HOME_URL, true, true)));
        tabActions.addView(tabActionButton(IconView.Kind.COPY, "Duplicar",
                () -> {
                    Tab t = activeTab();
                    if (t != null) openInNewTab(t.isHome ? HOME_URL : t.url, true, t.privateMode);
                }));
        tabActions.addView(tabActionButton(IconView.Kind.CLOSE, "Cerrar otras",
                () -> { closeOtherTabs(); showTabs(); }));

        JSONArray closed = readArray("closed_tabs");
        if (closed.length() > 0) {
            TextView closedTitle = label("CERRADAS RECIENTEMENTE", 11, inkSub(), true);
            closedTitle.setGravity(Gravity.START);
            closedTitle.setLetterSpacing(0.12f);
            closedTitle.setPadding(dp(6), dp(18), dp(6), dp(8));
            shell.addView(closedTitle);
            for (int i = 0; i < closed.length() && i < 4; i++) {
                JSONObject o = closed.optJSONObject(i);
                if (o == null) continue;
                final String url = o.optString("url");
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14), dp(10), dp(12), dp(10));
                row.setBackground(ripple(solidDrawable(solidRowFill(), 22), 22));
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.bottomMargin = dp(8);
                row.setLayoutParams(rowLp);
                row.setClickable(true);
                IconView icon = new IconView(this, IconView.Kind.RESTORE);
                icon.setIconColor(ink());
                icon.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));
                row.addView(icon);
                LinearLayout texts = new LinearLayout(this);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(dp(12), 0, 0, 0);
                TextView t = label(o.optString("title", url), 15, ink(), true);
                t.setGravity(Gravity.START);
                t.setSingleLine(true);
                texts.addView(t);
                TextView d = label(prettyDomain(url), 12, inkSub(), false);
                d.setGravity(Gravity.START);
                d.setSingleLine(true);
                texts.addView(d);
                row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.setOnClickListener(v -> openInNewTab(url, true));
                shell.addView(row);
            }
        }
    }

    private LinearLayout tabActionButton(IconView.Kind kind, String text, Runnable action) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        b.setBackground(ripple(vivid(blend(tC(), tA(), 0.35f), deep(tC(), 0.18f), 28), 28));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        b.setLayoutParams(lp);
        b.setClickable(true);
        b.setContentDescription(text);
        IconView icon = new IconView(this, kind);
        icon.setIconColor(ink());
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(21), dp(21)));
        b.addView(icon);
        b.addView(label("  " + text, 14, ink(), true));
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void closeOtherTabs() {
        Tab keep = activeTab();
        for (int i = tabs.size() - 1; i >= 0; i--) {
            Tab t = tabs.get(i);
            if (t == keep || t.pinned) continue;
            tabs.remove(i);
            webContainer.removeView(t.web);
            t.web.stopLoading();
            if (t.privateMode) { t.web.clearCache(true); t.web.clearHistory(); }
            t.web.destroy();
        }
        activeIndex = tabs.indexOf(keep);
        switchTab(activeIndex);
    }

    private String initialOf(String domain) {
        if (domain == null || domain.isEmpty()) return "P";
        return domain.substring(0, 1).toUpperCase(Locale.US);
    }

    private void showMenu() {
        overlay.removeAllViews();
        overlay.setVisibility(View.VISIBLE);
        AuroraBackground bg = new AuroraBackground(this);
        bg.setTheme(theme().base, theme().orbs, theme().wallpaper);
        overlay.addView(bg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView sheetScroll = new ScrollView(this);
        sheetScroll.setVerticalScrollBarEnabled(false);
        sheetScroll.setFillViewport(false);
        FrameLayout.LayoutParams scrollLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scrollLp.gravity = Gravity.BOTTOM;
        scrollLp.setMargins(dp(8), dp(56), dp(8), dp(92));
        sheetScroll.setLayoutParams(scrollLp);
        overlay.addView(sheetScroll);

        LiquidGlassLayout sheet = glassCard(38, 0.90f, false);
        sheet.setGradientColors(tA(), tB());
        sheet.setPadding(dp(16), dp(10), dp(16), dp(20));
        sheet.setElevation(dp(26));
        sheet.setClickable(true);
        sheetScroll.addView(sheet, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View handle = new View(this);
        handle.setBackground(new G2.DrawableG2(
                new int[]{Color.argb(150, 255, 255, 255)}, dp(3), 0, 0, false));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(44), dp(5));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handle.setLayoutParams(handleLp);
        sheet.addView(handle);
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        segLp.topMargin = dp(12);
        sheet.addView(topSegmented("Menú"), segLp);
        attachSheetDrag(sheetScroll, handle);

        Tab t = activeTab();
        LinearLayout headRow = new LinearLayout(this);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER_VERTICAL);
        headRow.setPadding(dp(8), dp(14), dp(8), dp(4));
        sheet.addView(headRow);
        if (t != null && !t.isHome) {
            View headIcon = siteIcon(t.url, t.title, 44, theme().accent, 13);
            LinearLayout.LayoutParams hiLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            hiLp.rightMargin = dp(12);
            headIcon.setLayoutParams(hiLp);
            headRow.addView(headIcon);
        }
        LinearLayout headTexts = new LinearLayout(this);
        headTexts.setOrientation(LinearLayout.VERTICAL);
        TextView heading = label(t == null ? "Prisma Glass" : t.title, 17, ink(), true);
        heading.setGravity(Gravity.START);
        heading.setSingleLine(true);
        headTexts.addView(heading);
        TextView sub = label(t == null || t.isHome ? "Página de inicio" : prettyDomain(t.url),
                13, inkSub(), false);
        sub.setGravity(Gravity.START);
        sub.setSingleLine(true);
        headTexts.addView(sub);
        headRow.addView(headTexts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        attachSheetDrag(sheetScroll, headRow);

        boolean fav = t != null && isBookmarked(t.url);
        LinearLayout quick = new LinearLayout(this);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams quickLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(74));
        quickLp.topMargin = dp(6);
        sheet.addView(quick, quickLp);
        quick.addView(menuQuickAction(IconView.Kind.RELOAD, "Recargar", () -> {
            hideOverlay(); Tab a = activeTab(); if (a != null) a.web.reload();
        }));
        quick.addView(menuQuickAction(fav ? IconView.Kind.STAR_FILL : IconView.Kind.STAR,
                fav ? "Guardado" : "Favorito", () -> { toggleBookmark(); hideOverlay(); }));
        quick.addView(menuQuickAction(IconView.Kind.SHARE, "Compartir",
                () -> { shareCurrent(); hideOverlay(); }));
        quick.addView(menuQuickAction(IconView.Kind.HOME, "Inicio",
                () -> { hideOverlay(); Tab a = activeTab(); if (a != null) goHome(a); }));
        addMenuSection(sheet, "Esta página");
        addMenuRow(sheet, IconView.Kind.SPARKLE, "Modo Prisma: tarjeta y QR", null,
                this::showPrismaCard);
        addMenuRow(sheet, IconView.Kind.LIST, "Guardar en lista de lectura", null,
                () -> { saveToReadingList(); hideOverlay(); });
        addMenuRow(sheet, IconView.Kind.READER, "Lista de lectura",
                String.valueOf(readArray("reading_list").length()), this::showReadingList);
        addMenuRow(sheet, IconView.Kind.PRINT, "Imprimir o guardar en PDF", null, this::printPage);
        addMenuRow(sheet, IconView.Kind.IMAGE, "Guardar captura de la página", null, this::saveScreenshot);
        addMenuRow(sheet, IconView.Kind.SETTINGS, "Ajustes de este sitio",
                t == null || t.isHome ? null : prettyDomain(t.url), this::showSiteSettings);
        addMenuSection(sheet, "Navegar");
        addMenuRow(sheet, IconView.Kind.PLUS, "Nueva pestaña", null,
                () -> openInNewTab(HOME_URL, true));
        addMenuRow(sheet, IconView.Kind.PRIVATE, "Nueva pestaña privada", null,
                () -> openInNewTab(HOME_URL, true, true));
        addMenuRow(sheet, IconView.Kind.HOME, "Inicio", null,
                () -> { hideOverlay(); Tab a = activeTab(); if (a != null) goHome(a); });
        addMenuRow(sheet, IconView.Kind.FORWARD, "Adelante", null,
                () -> { hideOverlay(); Tab a = activeTab(); if (a != null && a.web.canGoForward()) a.web.goForward(); });
        addMenuRow(sheet, IconView.Kind.TABS, "Pestañas", String.valueOf(tabs.size()), this::showTabs);
        addMenuRow(sheet, fav ? IconView.Kind.STAR_FILL : IconView.Kind.STAR,
                fav ? "Quitar de favoritos" : "Añadir a favoritos", null,
                () -> { toggleBookmark(); hideOverlay(); });
        addMenuRow(sheet, IconView.Kind.BOOKMARK, "Favoritos", null, () -> showList(true));
        addMenuRow(sheet, IconView.Kind.HISTORY, "Historial", null, () -> showList(false));
        addMenuRow(sheet, IconView.Kind.DOWNLOAD, "Descargas", null, this::showDownloads);
        addMenuRow(sheet, IconView.Kind.SHIELD, "Bloqueador de anuncios",
                adBlockEnabled() ? (t == null ? "Activado" : t.blockedAds + " aquí") : "Desactivado",
                this::showAdBlock);
        addMenuRow(sheet, IconView.Kind.PUZZLE, "Extensiones", null, this::showExtensions);
        addMenuRow(sheet, IconView.Kind.GAME, "Prisma Runner", "Sin conexión", this::showGame);
        addMenuRow(sheet, IconView.Kind.TIMER, "Modo enfoque",
                focusActive() ? focusRemainingText() : "Desactivado", this::showFocus);
        addMenuRow(sheet, IconView.Kind.SEARCH, "Buscar en la página", null, this::showFindBar);
        addMenuRow(sheet, IconView.Kind.READER, "Modo lectura", null, this::showReader);
        addMenuRow(sheet, IconView.Kind.SHARE, "Compartir enlace", null,
                () -> { shareCurrent(); hideOverlay(); });
        addMenuRow(sheet, IconView.Kind.COPY, "Copiar enlace", null,
                () -> { copyCurrent(); hideOverlay(); });
        addMenuRow(sheet, IconView.Kind.DESKTOP, "Modo escritorio", desktopMode() ? "Activado" : "Desactivado",
                () -> { setDesktopMode(!desktopMode()); hideOverlay(); });
        addMenuSection(sheet, "Tu Prisma");
        addMenuRow(sheet, IconView.Kind.SHIELD, "Informe de privacidad",
                prefs.getInt("ads_blocked_total", 0) + " bloqueados", this::showPrivacyReport);
        addMenuRow(sheet, IconView.Kind.USER, "Tu cuenta y copia de seguridad", null, this::showAccount);
        addMenuRow(sheet, IconView.Kind.EDIT, "Personalizar inicio", null, this::showHomePersonalize);
        addMenuRow(sheet, IconView.Kind.MIC, "Buscar por voz", null,
                () -> { hideOverlay(); startVoiceSearch(); });
        addMenuRow(sheet, IconView.Kind.SETTINGS, "Ajustes", null, this::showSettings);
        addMenuRow(sheet, IconView.Kind.CLOSE, "Cerrar esta pestaña", null,
                () -> { hideOverlay(); closeTab(activeIndex); });
        animateIn(sheetScroll, 70);
        root.postDelayed(this::captureBackdrop, 70);
        menuCard = null;
    }

    private void addMenuSection(LinearLayout parent, String title) {
        TextView t = label(t(title).toUpperCase(Locale.US), 12, inkSub(), true);
        t.setGravity(Gravity.START);
        t.setLetterSpacing(0.10f);
        t.setPadding(dp(16), dp(20), dp(10), dp(8));
        parent.addView(t);
        menuCard = new LinearLayout(this);
        menuCard.setOrientation(LinearLayout.VERTICAL);
        menuCard.setBackground(vivid(deep(tA(), 0.22f), deep(tB(), 0.22f), 30, 242));
        menuCard.setPadding(dp(8), dp(5), dp(8), dp(5));
        parent.addView(menuCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private LinearLayout menuQuickAction(IconView.Kind kind, String text, Runnable action) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        b.setBackground(ripple(vivid(deep(tA(), 0.10f), deep(tB(), 0.10f), 22, 235), 22));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        b.setLayoutParams(lp);
        b.setClickable(true);
        b.setContentDescription(text);
        IconView icon = new IconView(this, kind);
        icon.setIconColor(kind == IconView.Kind.STAR_FILL
                ? Color.rgb(245, 158, 11) : ink());
        icon.setFilled(true, deep(tA(), 0.10f));
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
        b.addView(icon);
        TextView labelView = label(text, 12, ink(), true);
        labelView.setPadding(0, dp(5), 0, 0);
        b.addView(labelView);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void addMenuRow(LinearLayout parent, IconView.Kind kind, String text, String value, Runnable action) {
        LinearLayout host = menuCard != null ? menuCard : parent;
        if (host.getChildCount() > 0) {
            View divider = new View(this);
            divider.setBackgroundColor(darkUi() ? Color.argb(36, 255, 255, 255)
                    : Color.argb(26, 15, 23, 42));
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
            dLp.setMargins(dp(50), 0, dp(8), 0);
            divider.setLayoutParams(dLp);
            host.addView(divider);
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(4), dp(6), dp(4));
        GradientDrawable rowBg = new GradientDrawable();
        rowBg.setColor(Color.TRANSPARENT);
        rowBg.setCornerRadius(dp(18));
        row.setBackground(ripple(rowBg, 18));
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));
        row.setClickable(true);
        row.setContentDescription(text);
        row.setOnClickListener(v -> action.run());
        FrameLayout iconBox = iconTile(kind, 36);
        LinearLayout.LayoutParams ibLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        ibLp.rightMargin = dp(12);
        iconBox.setLayoutParams(ibLp);
        row.addView(iconBox);
        TextView textView = label(text, 16.5f, kind == IconView.Kind.CLOSE ? Color.rgb(255, 105, 97) : ink(), false);
        textView.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        textView.setSingleLine(true);
        row.addView(textView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        if (value != null) {
            TextView valueView = label(value, 13, inkSub(), false);
            valueView.setPadding(0, 0, dp(4), 0);
            row.addView(valueView);
        }
        IconView chevron = new IconView(this, IconView.Kind.CHEVRON_R);
        chevron.setIconColor(inkSub());
        chevron.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(18)));
        row.addView(chevron);
        host.addView(row);
    }

    // ---------- favoritos e historial ----------
    private JSONArray readArray(String key) {
        try { return new JSONArray(prefs.getString(key, "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    private boolean isBookmarked(String url) {
        if (url == null || HOME_URL.equals(url)) return false;
        JSONArray arr = readArray("bookmarks");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && url.equals(o.optString("url"))) return true;
        }
        return false;
    }

    private void toggleBookmark() {
        Tab t = activeTab();
        if (t == null || t.isHome) { toast("Abre una página para guardarla en favoritos"); return; }
        JSONArray arr = readArray("bookmarks");
        JSONArray out = new JSONArray();
        boolean removed = false;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && t.url.equals(o.optString("url"))) { removed = true; continue; }
            if (o != null) out.put(o);
        }
        if (!removed) {
            JSONObject o = new JSONObject();
            try { o.put("title", t.title); o.put("url", t.url); } catch (Exception ignored) { }
            JSONArray withNew = new JSONArray();
            withNew.put(o);
            for (int i = 0; i < out.length(); i++) withNew.put(out.opt(i));
            out = withNew;
        }
        prefs.edit().putString("bookmarks", out.toString()).apply();
        toast(removed ? "Eliminado de favoritos" : "Guardado en favoritos");
        updateChrome();
    }

    private void addHistory(String title, String url) {
        JSONArray arr = readArray("history");
        if (arr.length() > 0) {
            JSONObject first = arr.optJSONObject(0);
            if (first != null && url.equals(first.optString("url"))) return;
        }
        JSONArray out = new JSONArray();
        JSONObject o = new JSONObject();
        try { o.put("title", title); o.put("url", url); o.put("time", System.currentTimeMillis()); }
        catch (Exception ignored) { }
        out.put(o);
        for (int i = 0; i < arr.length() && out.length() < 100; i++) out.put(arr.opt(i));
        prefs.edit().putString("history", out.toString()).apply();
    }

    private void showList(boolean bookmarks) {
        LinearLayout shell = overlayShell(bookmarks ? "Favoritos" : "Historial",
                bookmarks ? "Tus páginas guardadas" : "Páginas visitadas en este dispositivo", true);
        String key = bookmarks ? "bookmarks" : "history";

        // Buscador de cristal para filtrar la lista
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(dp(15), 0, dp(10), 0);
        searchRow.setBackground(glassDrawable(darkUi() ? Color.argb(70, 255, 255, 255) : Color.argb(215, 255, 255, 255), 27));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        searchLp.topMargin = dp(16);
        shell.addView(searchRow, searchLp);
        IconView searchIcon = new IconView(this, IconView.Kind.SEARCH);
        searchIcon.setIconColor(inkSub());
        searchIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));
        searchRow.addView(searchIcon);
        EditText filter = new EditText(this);
        filter.setHint(bookmarks ? "Buscar en favoritos" : "Buscar en el historial");
        filter.setHintTextColor(inkSub());
        filter.setTextColor(ink());
        filter.setTextSize(16);
        filter.setSingleLine(true);
        filter.setBackgroundColor(Color.TRANSPARENT);
        filter.setPadding(dp(10), 0, dp(4), 0);
        searchRow.addView(filter, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);

        Runnable render = () -> renderList(list, bookmarks, key, filter.getText().toString().trim().toLowerCase(Locale.US));
        filter.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { render.run(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        render.run();
    }

    private void renderList(LinearLayout list, boolean bookmarks, String key, String query) {
        list.removeAllViews();
        JSONArray arr = readArray(key);
        int shown = 0;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final int index = i;
            final String url = o.optString("url");
            String title = o.optString("title", url);
            if (!query.isEmpty()
                    && !title.toLowerCase(Locale.US).contains(query)
                    && !url.toLowerCase(Locale.US).contains(query)) continue;
            shown++;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(13), dp(12), dp(10), dp(12));
            row.setBackground(ripple(solidDrawable(solidRowFill(), 26), 26));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(10);
            row.setLayoutParams(lp);
            row.setClickable(true);
            row.setOnClickListener(v -> openInNewTab(url, true));

            View siteIco = siteIcon(url, title, 44, theme().accent, 14);
            LinearLayout.LayoutParams monoLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            monoLp.rightMargin = dp(12);
            siteIco.setLayoutParams(monoLp);
            row.addView(siteIco);

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView titleView = label(title, 16, ink(), true);
            titleView.setGravity(Gravity.START);
            titleView.setMaxLines(2);
            texts.addView(titleView);
            TextView urlView = label(prettyDomain(url), 13, inkSub(), false);
            urlView.setGravity(Gravity.START);
            urlView.setSingleLine(true);
            texts.addView(urlView);
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            IconView delete = new IconView(this, IconView.Kind.CLOSE);
            delete.setIconColor(ink());
            delete.setBackground(ripple(solidDrawable(solidFill(), 19), 19));
            delete.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
            delete.setClickable(true);
            delete.setContentDescription(t("Eliminar"));
            delete.setOnClickListener(v -> {
                JSONArray current = readArray(key);
                JSONArray out = new JSONArray();
                for (int j = 0; j < current.length(); j++) if (j != index) out.put(current.opt(j));
                prefs.edit().putString(key, out.toString()).apply();
                renderList(list, bookmarks, key, query);
                updateChrome();
            });
            row.addView(delete);
            list.addView(row);
        }
        if (shown == 0) {
            TextView empty = label(arr.length() == 0
                    ? (bookmarks
                        ? "Todavía no tienes favoritos.\nToca la estrella en la barra de dirección para guardar una página."
                        : "Todavía no hay historial.\nLas páginas que visites aparecerán aquí.")
                    : "Sin resultados para tu búsqueda.",
                    16, inkSub(), false);
            empty.setPadding(dp(10), dp(42), dp(10), 0);
            list.addView(empty);
            return;
        }
        LinearLayout clear = new LinearLayout(this);
        clear.setOrientation(LinearLayout.HORIZONTAL);
        clear.setGravity(Gravity.CENTER);
        clear.setPadding(0, dp(14), 0, dp(22));
        clear.setClickable(true);
        IconView trash = new IconView(this, IconView.Kind.TRASH);
        trash.setIconColor(Color.rgb(220, 38, 38));
        trash.setLayoutParams(new LinearLayout.LayoutParams(dp(21), dp(21)));
        clear.addView(trash);
        TextView clearText = label(bookmarks ? "  Borrar todos los favoritos" : "  Borrar historial",
                15, Color.rgb(220, 38, 38), true);
        clear.addView(clearText);
        clear.setOnClickListener(v -> confirm(
                bookmarks ? "Borrar favoritos" : "Borrar historial",
                "Esta acción no se puede deshacer.", "Borrar", () -> {
                    prefs.edit().remove(key).apply();
                    renderList(list, bookmarks, key, query);
                    updateChrome();
                }));
        list.addView(clear);
    }

    private AlertDialog.Builder glassDialog() {
        return new AlertDialog.Builder(this,
                darkUi() ? android.R.style.Theme_Material_Dialog_Alert
                        : android.R.style.Theme_Material_Light_Dialog_Alert);
    }

    private void styleDialog(AlertDialog dialog) {
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new G2.DrawableG2(darkUi()
                            ? new int[]{Color.argb(242, 44, 44, 52), Color.argb(238, 30, 30, 38)}
                            : new int[]{Color.argb(246, 255, 255, 255), Color.argb(240, 244, 248, 255)},
                    dp(28), Color.argb(110, 255, 255, 255), Math.max(1, dp(1)), true));
        }
    }

    private void confirm(String title, String message, String positive, Runnable action) {
        AlertDialog dialog = glassDialog()
                .setTitle(t(title))
                .setMessage(t(message))
                .setPositiveButton(t(positive), (d, w) -> action.run())
                .setNegativeButton(t("Cancelar"), null)
                .create();
        dialog.show();
        styleDialog(dialog);
    }

    // ---------- buscar en la página ----------
    private void showFindBar() {
        Tab t = activeTab();
        if (t == null || t.isHome) { toast("Abre una página para buscar en ella"); hideOverlay(); return; }
        overlay.removeAllViews();
        overlay.setVisibility(View.VISIBLE);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(15), dp(5), dp(7), dp(5));
        bar.setBackground(solidDrawable(solidFill(), 30));
        bar.setElevation(dp(24));
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(60));
        barLp.gravity = Gravity.TOP;
        barLp.setMargins(dp(12), dp(16), dp(12), 0);
        bar.setLayoutParams(barLp);
        overlay.addView(bar);

        IconView searchIcon = new IconView(this, IconView.Kind.SEARCH);
        searchIcon.setIconColor(inkSub());
        searchIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));
        bar.addView(searchIcon);
        EditText input = new EditText(this);
        input.setHint(t("Buscar en la página"));
        input.setHintTextColor(inkSub());
        input.setTextColor(ink());
        input.setTextSize(16);
        input.setSingleLine(true);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setPadding(dp(10), 0, dp(4), 0);
        bar.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (s.length() == 0) t.web.clearMatches();
                else t.web.findAllAsync(s.toString());
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        IconView prev = findButton(IconView.Kind.CHEVRON_U, "Anterior");
        prev.setOnClickListener(v -> t.web.findNext(false));
        bar.addView(prev);
        IconView next = findButton(IconView.Kind.CHEVRON_D, "Siguiente");
        next.setOnClickListener(v -> t.web.findNext(true));
        bar.addView(next);
        IconView close = findButton(IconView.Kind.CLOSE, "Cerrar búsqueda");
        close.setOnClickListener(v -> hideOverlay());
        bar.addView(close);
        animateIn(bar, -30);
        input.requestFocus();
        input.post(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
        });
    }

    private IconView findButton(IconView.Kind kind, String description) {
        IconView b = new IconView(this, kind);
        b.setIconColor(ink());
        b.setBackground(ripple(solidDrawable(solidRowFill(), 21), 21));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(42), dp(42));
        lp.leftMargin = dp(5);
        b.setLayoutParams(lp);
        b.setClickable(true);
        b.setContentDescription(description);
        return b;
    }

    // ---------- modo lectura ----------
    private void showReader() {
        Tab t = activeTab();
        if (t == null || t.isHome) { toast("Abre una página para usar el modo lectura"); hideOverlay(); return; }
        String js = "(function(){var el=document.querySelector('article')||document.body;"
                + "var txt=el?el.innerText:'';"
                + "txt=txt.replace(/\\n{3,}/g,'\\n\\n').trim();"
                + "return txt.substring(0,24000);})()";
        t.web.evaluateJavascript(js, value -> {
            String text = "";
            try {
                JSONArray wrap = new JSONArray("[" + value + "]");
                text = wrap.optString(0, "");
            } catch (Exception ignored) { }
            if (text.trim().isEmpty()) {
                toast("No se encontró texto legible en esta página");
                hideOverlay();
                return;
            }
            LinearLayout shell = overlayShell("Modo lectura", prettyDomain(t.url), true);
            readerText = text;
            ScrollView scroll = new ScrollView(this);
            LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            scrollLp.topMargin = dp(16);
            shell.addView(scroll, scrollLp);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(22), dp(22), dp(22), dp(26));
            card.setBackground(glassDrawable(Color.argb(Math.max(205, panelAlpha()), 252, 252, 250), 30));
            card.setElevation(dp(16));
            scroll.addView(card, new ScrollView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView titleView = label(t.title, 24, Color.rgb(17, 24, 39), true);
            titleView.setGravity(Gravity.START);
            card.addView(titleView);
            LinearLayout readerActions = new LinearLayout(this);
            readerActions.setOrientation(LinearLayout.HORIZONTAL);
            readerActions.setPadding(0, dp(14), 0, 0);
            card.addView(readerActions);
            TextView listen = label("Escuchar", 14, Color.WHITE, true);
            listen.setPadding(dp(18), dp(10), dp(18), dp(10));
            GradientDrawable listenBg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{blend(theme().accent, Color.BLACK, 0.30f), blend(theme().orbs[1], Color.BLACK, 0.30f)});
            listenBg.setCornerRadius(dp(22));
            listen.setBackground(ripple(listenBg, 22));
            listen.setClickable(true);
            listen.setOnClickListener(v -> speakReader());
            readerActions.addView(listen);
            TextView stop = label("Detener", 14, Color.rgb(31, 41, 55), true);
            stop.setPadding(dp(18), dp(10), dp(18), dp(10));
            stop.setBackground(ripple(solidDrawable(Color.rgb(238, 242, 247), 22), 22));
            LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            stopLp.leftMargin = dp(10);
            stop.setLayoutParams(stopLp);
            stop.setClickable(true);
            stop.setOnClickListener(v -> { if (tts != null) tts.stop(); });
            readerActions.addView(stop);
            TextView save = label("Guardar", 14, Color.rgb(31, 41, 55), true);
            save.setPadding(dp(18), dp(10), dp(18), dp(10));
            save.setBackground(ripple(solidDrawable(Color.rgb(238, 242, 247), 22), 22));
            LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            saveLp.leftMargin = dp(10);
            save.setLayoutParams(saveLp);
            save.setClickable(true);
            save.setOnClickListener(v -> saveToReadingList());
            readerActions.addView(save);
            TextView body = label(text, 17, Color.rgb(31, 41, 55), false);
            body.setGravity(Gravity.START);
            body.setLineSpacing(dp(5), 1.15f);
            body.setPadding(0, dp(16), 0, 0);
            body.setTextIsSelectable(true);
            card.addView(body);
        });
    }

    private void speakReader() {
        if (readerText == null || readerText.trim().isEmpty()) return;
        if (tts == null) {
            tts = new TextToSpeech(this, status -> {
                if (status == TextToSpeech.SUCCESS) {
                    tts.setLanguage(english() ? Locale.US : new Locale("es", "ES"));
                    speakReaderNow();
                } else {
                    toast("La lectura en voz alta no está disponible en este móvil");
                }
            });
        } else {
            speakReaderNow();
        }
    }

    private void speakReaderNow() {
        if (tts == null) return;
        tts.stop();
        String text = readerText.length() > 3500 ? readerText.substring(0, 3500) : readerText;
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "prisma-reader");
        toast("Leyendo en voz alta. Toca Detener para parar.");
    }

    // ---------- ajustes ----------
    private LinearLayout settingsCard(LinearLayout parent, String section) {
        TextView title = label(t(section).toUpperCase(Locale.US), 12, inkSub(), true);
        title.setLetterSpacing(0.10f);
        title.setGravity(Gravity.START);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = dp(22);
        titleLp.bottomMargin = dp(7);
        title.setPadding(dp(16), 0, 0, 0);
        parent.addView(title, titleLp);
        // Grupo ligero de cristal, como Ajustes de iOS: nada de tarjeta
        // sólida oscura grande.
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8), dp(5), dp(8), dp(5));
        card.setBackground(vivid(deep(tC(), 0.08f), deep(tB(), 0.12f), 30, 242));
        parent.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private LinearLayout settingRow(LinearLayout card, IconView.Kind kind, String title, String subtitle) {
        if (card.getChildCount() > 0) {
            View divider = new View(this);
            divider.setBackgroundColor(darkUi() ? Color.argb(42, 255, 255, 255)
                    : Color.argb(34, 15, 23, 42));
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
            dLp.setMargins(dp(52), 0, dp(8), 0);
            card.addView(divider, dLp);
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(9), dp(8), dp(9));
        row.setMinimumHeight(dp(62));
        card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout tile = iconTile(kind, 34);
        LinearLayout.LayoutParams tileLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        tileLp.rightMargin = dp(12);
        tile.setLayoutParams(tileLp);
        row.addView(tile);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = label(title, 17, ink(), false);
        titleView.setGravity(Gravity.START);
        texts.addView(titleView);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = label(subtitle, 13, inkSub(), false);
            sub.setGravity(Gravity.START);
            texts.addView(sub);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private void addChoiceRow(LinearLayout card, IconView.Kind kind, String title,
                              String value, Runnable action) {
        LinearLayout row = settingRow(card, kind, title, value);
        IconView chevron = new IconView(this, IconView.Kind.CHEVRON_R);
        chevron.setIconColor(inkSub());
        chevron.setLayoutParams(new LinearLayout.LayoutParams(dp(21), dp(21)));
        row.addView(chevron);
        row.setBackground(ripple(null, 22));
        row.setClickable(true);
        row.setOnClickListener(v -> action.run());
    }

    private void addSwitchRow(LinearLayout card, IconView.Kind kind, String title,
                              String subtitle, boolean checked, java.util.function.Consumer<Boolean> onChange) {
        LinearLayout row = settingRow(card, kind, title, subtitle);
        Switch sw = new Switch(this);
        sw.setChecked(checked);
        styleSwitch(sw);
        row.addView(sw);
        row.setBackground(ripple(null, 22));
        row.setClickable(true);
        sw.setOnCheckedChangeListener((button, isChecked) -> onChange.accept(isChecked));
        row.setOnClickListener(v -> sw.setChecked(!sw.isChecked()));
    }

    /** Interruptor grande con degradado morado-azul, como la referencia. */
    private void styleSwitch(Switch sw) {
        sw.setShowText(false);
        sw.setSwitchMinWidth(dp(64));
        sw.setSwitchPadding(dp(2));
        // Pista: degradado violeta -> azul al estar activo, cristal al no.
        GradientDrawable onTrack = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{tOrb(0), theme().accent, tOrb(2)});
        onTrack.setCornerRadius(dp(20));
        onTrack.setStroke(Math.max(1, dp(1)), Color.argb(150, 255, 255, 255));
        GradientDrawable offTrack = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                darkUi() ? new int[]{Color.argb(96, 255, 255, 255),
                                Color.argb(64, 255, 255, 255)}
                        : new int[]{Color.argb(120, 148, 163, 184),
                                Color.argb(96, 148, 163, 184)});
        offTrack.setCornerRadius(dp(20));
        offTrack.setStroke(Math.max(1, dp(1)),
                darkUi() ? Color.argb(110, 255, 255, 255) : Color.argb(70, 15, 40, 70));
        StateListDrawable track = new StateListDrawable();
        track.addState(new int[]{android.R.attr.state_checked}, onTrack);
        track.addState(new int[]{}, offTrack);
        sw.setTrackDrawable(track);
        // Pulgar blanco grande con filo y sombra suave.
        GradientDrawable thumbOn = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.WHITE, Color.rgb(238, 242, 255)});
        thumbOn.setShape(GradientDrawable.OVAL);
        thumbOn.setSize(dp(32), dp(32));
        thumbOn.setStroke(Math.max(1, dp(1)), Color.argb(70, 30, 27, 75));
        GradientDrawable thumbOff = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.WHITE, Color.rgb(226, 232, 240)});
        thumbOff.setShape(GradientDrawable.OVAL);
        thumbOff.setSize(dp(32), dp(32));
        thumbOff.setStroke(Math.max(1, dp(1)), Color.argb(60, 15, 23, 42));
        StateListDrawable thumb = new StateListDrawable();
        thumb.addState(new int[]{android.R.attr.state_checked}, thumbOn);
        thumb.addState(new int[]{}, thumbOff);
        sw.setThumbDrawable(thumb);
        sw.setElevation(dp(3));
    }

    private void addSliderRow(LinearLayout card, IconView.Kind kind, String title,
                              int value, int max, String valueText,
                              java.util.function.IntFunction<String> format,
                              java.util.function.IntConsumer onChange, Runnable onDone) {
        LinearLayout row = settingRow(card, kind, title, null);
        TextView valueView = label(valueText, 14, inkSub(), true);
        valueView.setPadding(dp(6), 0, dp(4), 0);
        row.addView(valueView);
        SeekBar slider = new SeekBar(this);
        slider.setMax(max);
        slider.setProgress(value);
        int accent = accentInk();
        slider.setProgressTintList(ColorStateList.valueOf(accent));
        slider.setThumbTintList(ColorStateList.valueOf(accent));
        slider.setProgressBackgroundTintList(ColorStateList.valueOf(Color.argb(90, 148, 163, 184)));
        LinearLayout.LayoutParams sliderLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(38));
        sliderLp.setMargins(dp(56), 0, dp(14), dp(6));
        card.addView(slider, sliderLp);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser) {
                    onChange.accept(progress);
                    valueView.setText(format.apply(progress));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { if (onDone != null) onDone.run(); }
        });
    }

    private void chooseDialog(String title, String[] names, int selected,
                              java.util.function.IntConsumer onPick) {
        String[] shown = new String[names.length];
        for (int i = 0; i < names.length; i++) shown[i] = t(names[i]);
        AlertDialog dialog = glassDialog()
                .setTitle(t(title))
                .setSingleChoiceItems(shown, selected, (dlg, which) -> {
                    dlg.dismiss();
                    onPick.accept(which);
                })
                .setNegativeButton(t("Cancelar"), null)
                .create();
        dialog.show();
        styleDialog(dialog);
    }

    private void showSettings() {
        LinearLayout shell = overlayShell("Ajustes", "Prisma Glass, a tu manera", true);
        settingsOpen = true;
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        settingsScroll = scroll;
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(6);
        shell.addView(scroll, scrollLp);
        if (pendingSettingsScroll > 0) {
            final int y = pendingSettingsScroll;
            pendingSettingsScroll = 0;
            scroll.post(() -> scroll.scrollTo(0, y));
        }
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(26));
        scroll.addView(content);

        LinearLayout settingsSearch = new LinearLayout(this);
        settingsSearch.setOrientation(LinearLayout.HORIZONTAL);
        settingsSearch.setGravity(Gravity.CENTER_VERTICAL);
        settingsSearch.setPadding(dp(15), 0, dp(10), 0);
        settingsSearch.setBackground(glassDrawable(darkUi() ? Color.argb(96, 12, 14, 24) : Color.argb(215, 255, 255, 255), 27));
        LinearLayout.LayoutParams ssLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        ssLp.topMargin = dp(10);
        // Sin buscador arriba: como la captura HTML.
        IconView ssIcon = new IconView(this, IconView.Kind.SEARCH);
        ssIcon.setIconColor(inkSub());
        ssIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));
        settingsSearch.addView(ssIcon);
        EditText settingsFilter = new EditText(this);
        settingsFilter.setHint(t("Buscar en ajustes"));
        settingsFilter.setHintTextColor(inkSub());
        settingsFilter.setTextColor(ink());
        settingsFilter.setTextSize(16);
        settingsFilter.setSingleLine(true);
        settingsFilter.setBackgroundColor(Color.TRANSPARENT);
        settingsFilter.setPadding(dp(10), 0, dp(4), 0);
        settingsFilter.setContentDescription(t("Buscar en ajustes"));
        settingsSearch.addView(settingsFilter,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        settingsFilter.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence q, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence q, int a, int b, int c) {
                filterSettings(content, q.toString().trim().toLowerCase(Locale.US));
            }
            @Override public void afterTextChanged(Editable q) { }
        });

        // Perfil rosa como el HTML
        LinearLayout profileCard = new LinearLayout(this);
        profileCard.setOrientation(LinearLayout.HORIZONTAL);
        profileCard.setGravity(Gravity.CENTER_VERTICAL);
        profileCard.setPadding(dp(20), dp(18), dp(16), dp(18));
        profileCard.setBackground(ripple(vivid(tA(), tB(), 34), 34));
        profileCard.setElevation(dp(14));
        LinearLayout.LayoutParams profLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        profLp.topMargin = dp(18);
        content.addView(profileCard, profLp);
        String profName = prefs.getString("profile_name", "").trim();
        if (profName.isEmpty()) profName = t("Invitado");
        TextView profAvatar = label(profName.substring(0, 1).toUpperCase(Locale.US), 28, Color.WHITE, true);
        GradientDrawable profBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{tOrb(4), tOrb(2)});
        profBg.setShape(GradientDrawable.OVAL);
        profBg.setStroke(Math.max(1, dp(1)), Color.argb(170, 255, 255, 255));
        profAvatar.setBackground(profBg);
        profAvatar.setLayoutParams(new LinearLayout.LayoutParams(dp(66), dp(66)));
        profileCard.addView(profAvatar);
        LinearLayout profTexts = new LinearLayout(this);
        profTexts.setOrientation(LinearLayout.VERTICAL);
        profTexts.setPadding(dp(18), 0, 0, 0);
        TextView profNameView = label(profName, 26, Color.WHITE, true);
        profNameView.setGravity(Gravity.START);
        profTexts.addView(profNameView);
        TextView profSub = label("Perfil local · sin cuenta", 16, inkSub(), false);
        profSub.setGravity(Gravity.START);
        profTexts.addView(profSub);
        profileCard.addView(profTexts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        IconView profChevron = new IconView(this, IconView.Kind.CHEVRON_R);
        profChevron.setIconColor(Color.WHITE);
        profChevron.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
        profileCard.addView(profChevron);
        profileCard.setClickable(true);
        profileCard.setOnClickListener(v -> showAccount());

        // FONDO Y CRISTAL: temas en círculos, interruptor y slider Menos/Más
        LinearLayout fondoCard = settingsCard(content, "Fondo y cristal");
        LinearLayout temaRow = settingRow(fondoCard, IconView.Kind.SPARKLE, "Tema del fondo", null);
        TextView temaValue = label(theme().name, 16, inkSub(), false);
        temaRow.addView(temaValue);
        LinearLayout circles = new LinearLayout(this);
        circles.setOrientation(LinearLayout.HORIZONTAL);
        circles.setGravity(Gravity.CENTER_VERTICAL);
        circles.setPadding(dp(8), dp(10), dp(8), dp(14));
        fondoCard.addView(circles);
        String[] circleKeys = {"aurora", "rosa", "oceano", "bosque", "plata", "grafito"};
        for (String key : circleKeys) {
            Theme th = THEMES[0];
            for (Theme t : THEMES) if (t.key.equals(key)) th = t;
            final Theme fth = th;
            View circle = new View(this);
            GradientDrawable cg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{th.orbs[0], th.orbs[1], th.orbs[2]});
            cg.setShape(GradientDrawable.OVAL);
            boolean selTheme = th.key.equals(theme().key);
            cg.setStroke(dp(selTheme ? 3 : 1), Color.argb(selTheme ? 255 : 150, 255, 255, 255));
            circle.setBackground(cg);
            circle.setElevation(dp(8));
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(dp(42), dp(42));
            cLp.setMargins(dp(2), 0, dp(2), 0);
            circle.setLayoutParams(cLp);
            circle.setClickable(true);
            circle.setContentDescription("Tema " + th.name);
            circle.setOnClickListener(v -> {
                prefs.edit().putString("theme", fth.key).apply();
                applyChromeStyle();
                refreshHome();
                reopenSettings();
            });
            circles.addView(circle);
        }
        addSwitchRow(fondoCard, IconView.Kind.SPARKLE, "Cristal líquido", null,
                glassEnabled(), checked -> {
                    prefs.edit().putBoolean("glass_enabled", checked).apply();
                    applyChromeStyle();
                });
        LinearLayout sliderRow = new LinearLayout(this);
        sliderRow.setOrientation(LinearLayout.HORIZONTAL);
        sliderRow.setGravity(Gravity.CENTER_VERTICAL);
        sliderRow.setPadding(dp(16), dp(4), dp(16), dp(14));
        fondoCard.addView(sliderRow);
        sliderRow.addView(label("Menos", 15, inkSub(), true));
        SeekBar blurSlider = new SeekBar(this);
        blurSlider.setMax(100);
        blurSlider.setProgress(glassBlur());
        blurSlider.setProgressTintList(ColorStateList.valueOf(lighten(tOrb(0), 0.15f)));
        blurSlider.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        blurSlider.setProgressBackgroundTintList(ColorStateList.valueOf(Color.argb(120, 255, 255, 255)));
        LinearLayout.LayoutParams bsLp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        bsLp.setMargins(dp(14), 0, dp(14), 0);
        sliderRow.addView(blurSlider, bsLp);
        sliderRow.addView(label("Más", 15, inkSub(), true));
        blurSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                prefs.edit().putInt("glass_blur", progress).apply();
                applyChromeStyle();
                for (LiquidGlassLayout v : sceneGlassViews) v.setBlur(progress);
                for (LiquidGlassLayout v : homeGlassViews) v.setBlur(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });

        // Idioma de la interfaz
        LinearLayout langCard = settingsCard(content, "Idioma");
        addChoiceRow(langCard, IconView.Kind.TRANSLATE, "Idioma de la app",
                english() ? "English" : "Español", () -> {
                    String[] names = {"Español", "English"};
                    chooseDialog("Idioma de la app", names, english() ? 1 : 0, which -> {
                        prefs.edit().putString("lang", which == 1 ? "en" : "es").apply();
                        applyChromeStyle();
                        refreshHome();
                        reopenSettings();
                    });
                });

        // Navegador predeterminado (rol oficial de Android)
        LinearLayout defaultCard = settingsCard(content, "Navegador predeterminado");
        boolean isDefault = isDefaultBrowser();
        addChoiceRow(defaultCard, IconView.Kind.GLOBE,
                isDefault ? "Ya es tu navegador predeterminado" : "Poner Prisma Glass como predeterminado",
                isDefault ? "Los enlaces de otras apps se abren aquí"
                        : "Android te pedirá confirmarlo en su diálogo",
                this::requestDefaultBrowser);

        // Cuenta
        LinearLayout accountCard = settingsCard(content, "Tu cuenta");
        addChoiceRow(accountCard, IconView.Kind.USER, "Perfil y copia de seguridad",
                prefs.getString("profile_name", "").trim().isEmpty()
                        ? "Nombre, avatar, exportar e importar tus datos"
                        : prefs.getString("profile_name", "") + " · exportar e importar",
                this::showAccount);

        // Busqueda e inicio
        LinearLayout searchCard = settingsCard(content, "Búsqueda e inicio");
        addChoiceRow(searchCard, IconView.Kind.ENGINE, "Buscador predeterminado", engine()[1], () -> {
            String[] names = new String[ENGINES.length];
            int selected = 0;
            for (int i = 0; i < ENGINES.length; i++) {
                names[i] = ENGINES[i][1];
                if (ENGINES[i][0].equals(engineKey())) selected = i;
            }
            chooseDialog("Buscador predeterminado", names, selected, which -> {
                prefs.edit().putString("search_engine", ENGINES[which][0]).apply();
                applyChromeStyle();
                Tab t = activeTab();
                if (t != null && t.isHome) loadPrismaHome(t);
                reopenSettings();
            });
        });
        String homeLabel = "engine".equals(homeChoice()) ? engine()[1]
                : "custom".equals(homeChoice()) ? "URL personalizada" : "Prisma Glass";
        addChoiceRow(searchCard, IconView.Kind.HOME, "Página de inicio", homeLabel, () -> {
            String[] names = {"Prisma Glass", engine()[1], "URL personalizada"};
            int selected = "engine".equals(homeChoice()) ? 1 : "custom".equals(homeChoice()) ? 2 : 0;
            chooseDialog("Página de inicio", names, selected, which -> {
                if (which == 2) {
                    askCustomHomeUrl();
                } else {
                    prefs.edit().putString("home_choice", which == 1 ? "engine" : "prisma").apply();
                    reopenSettings();
                }
            });
        });
        addChoiceRow(searchCard, IconView.Kind.EDIT, "Personalizar inicio",
                "Secciones, orden, noticias y saludo", this::showHomePersonalize);
        addChoiceRow(searchCard, IconView.Kind.HOME_GRID, "Accesos directos",
                shortcuts().length() + " accesos editables", this::showShortcutsEditor);
        addSwitchRow(searchCard, IconView.Kind.NEWS, "Noticias en el inicio",
                "Titulares reales según el tema que elijas",
                sectionVisible("noticias"), checked -> {
                    prefs.edit().putBoolean("home_sec_noticias", checked).apply();
                    refreshHome();
                });

        // Apariencia
        LinearLayout lookCard = settingsCard(content, "Apariencia y cristal");
        String modeLabel = "dark".equals(appearanceMode()) ? "Oscuro"
                : "light".equals(appearanceMode()) ? "Claro" : "Automático";
        addChoiceRow(lookCard, IconView.Kind.MOON, "Modo de apariencia", modeLabel, () -> {
            String[] names = {"Automático", "Claro", "Oscuro"};
            int selected = "light".equals(appearanceMode()) ? 1
                    : "dark".equals(appearanceMode()) ? 2 : 0;
            chooseDialog("Modo de apariencia", names, selected, which -> {
                prefs.edit().putString("appearance_mode",
                        which == 1 ? "light" : which == 2 ? "dark" : "auto").apply();
                applyChromeStyle();
                for (Tab t : tabs) { applyWebSettings(t.web, t.privateMode); applyExtensions(t); }
                refreshHome();
                reopenSettings();
            });
        });
        addSwitchRow(lookCard, IconView.Kind.MOON, "Modo oscuro en webs",
                "Las páginas claras se oscurecen solas, sin tocar las fotos",
                prefs.getBoolean("dark_webs", true), checked -> {
                    prefs.edit().putBoolean("dark_webs", checked).apply();
                    for (Tab t : tabs) {
                        applyWebSettings(t.web, t.privateMode);
                        applyExtensions(t);
                    }
                });
        addChoiceRow(lookCard, IconView.Kind.PALETTE, "Degradado y colores",
                theme().name + " · presets o crea el tuyo", this::showGradientEditor);
        addSwitchRow(lookCard, IconView.Kind.SPARKLE, "Cristal líquido",
                "Desactívalo para una barra sólida sin transparencias",
                glassEnabled(), checked -> {
                    prefs.edit().putBoolean("glass_enabled", checked).apply();
                    applyChromeStyle();
                });
        addSliderRow(lookCard, IconView.Kind.EYE, "Opacidad del cristal",
                glassOpacity() - 30, 70, glassOpacity() + " %",
                value -> (value + 30) + " %", value -> {
                    prefs.edit().putInt("glass_opacity", value + 30).apply();
                    applyChromeStyle();
                }, this::reopenSettings);
        addSliderRow(lookCard, IconView.Kind.EYE, "Desenfoque del cristal",
                glassBlur(), 100, glassBlur() + " %",
                value -> value + " %", value -> {
                    prefs.edit().putInt("glass_blur", value).apply();
                    applyChromeStyle();
                    for (LiquidGlassLayout v : sceneGlassViews) v.setBlur(value);
                    for (LiquidGlassLayout v : homeGlassViews) v.setBlur(value);
                }, this::reopenSettings);
        String behaviorLabel = "nunca".equals(prefs.getString("bar_behavior", "minimizar"))
                ? "Siempre visible"
                : "compactar".equals(prefs.getString("bar_behavior", "minimizar"))
                ? "Compactarse" : "Minimizarse";
        addChoiceRow(lookCard, IconView.Kind.WINDOW, "Barra al hacer scroll", behaviorLabel, () -> {
            String[] names = {"Minimizarse (recomendado)", "Compactarse", "Siempre visible"};
            String current = prefs.getString("bar_behavior", "minimizar");
            int selected = "compactar".equals(current) ? 1 : "nunca".equals(current) ? 2 : 0;
            chooseDialog("Barra al hacer scroll", names, selected, which -> {
                prefs.edit().putString("bar_behavior",
                        which == 1 ? "compactar" : which == 2 ? "nunca" : "minimizar")
                        .putBoolean("dock_always_expanded", which == 2).apply();
                setBarMinimized(false);
                reopenSettings();
            });
        });
        addSwitchRow(lookCard, IconView.Kind.LIST, "Espacio al final de las páginas",
                "Añade hueco abajo para que la barra no tape botones",
                prefs.getBoolean("bottom_space", true), checked -> {
                    prefs.edit().putBoolean("bottom_space", checked).apply();
                    Tab t = activeTab();
                    if (t != null) applyExtensions(t);
                });
        addSliderRow(lookCard, IconView.Kind.TEXT, "Tamaño de texto web",
                textZoom() - 70, 90, textZoom() + " %",
                value -> (value + 70) + " %", value -> {
                    int zoom = value + 70;
                    prefs.edit().putInt("text_zoom", zoom).apply();
                    for (Tab t : tabs) t.web.getSettings().setTextZoom(zoom);
                }, this::reopenSettings);

        // Navegacion
        LinearLayout navCard = settingsCard(content, "Navegación");
        addSwitchRow(navCard, IconView.Kind.RESTORE, "Restaurar pestañas al abrir",
                "Recupera tus ventanas al volver a la app", restoreTabsSetting(), checked -> {
                    prefs.edit().putBoolean("restore_tabs", checked).apply();
                    saveTabs();
                });
        addSwitchRow(navCard, IconView.Kind.DESKTOP, "Modo escritorio por defecto",
                "Pide la versión de ordenador de las webs", desktopMode(),
                checked -> setDesktopMode(checked));
        addSwitchRow(navCard, IconView.Kind.WINDOW, "Bloquear ventanas emergentes",
                "Impide que las webs abran pestañas solas", blockPopups(), checked -> {
                    prefs.edit().putBoolean("block_popups", checked).apply();
                    for (Tab t : tabs) applyWebSettings(t.web);
                });

        // Privacidad y datos
        LinearLayout privacyCard = settingsCard(content, "Privacidad y datos");
        addSwitchRow(privacyCard, IconView.Kind.HISTORY, "Guardar historial",
                "Solo en este dispositivo, nunca se envía fuera", saveHistorySetting(),
                checked -> prefs.edit().putBoolean("save_history", checked).apply());
        addChoiceRow(privacyCard, IconView.Kind.TRASH, "Borrar historial", "Elimina las páginas visitadas",
                () -> confirm("Borrar historial", "Esta acción no se puede deshacer.", "Borrar",
                        () -> { prefs.edit().remove("history").apply(); toast("Historial borrado"); }));
        addChoiceRow(privacyCard, IconView.Kind.BOOKMARK, "Borrar favoritos", "Elimina tus páginas guardadas",
                () -> confirm("Borrar favoritos", "Esta acción no se puede deshacer.", "Borrar",
                        () -> { prefs.edit().remove("bookmarks").apply(); updateChrome(); toast("Favoritos borrados"); }));
        addChoiceRow(privacyCard, IconView.Kind.SHIELD, "Borrar datos de navegación",
                "Cookies, caché y almacenamiento web",
                () -> confirm("Borrar datos de navegación",
                        "Se cerrarán sesiones web y se limpiará la caché. El historial y los favoritos se conservan.",
                        "Borrar", this::clearBrowsingData));

        // Anuncios, descargas y extensiones
        LinearLayout toolsCard = settingsCard(content, "Anuncios, descargas y extensiones");
        addSwitchRow(toolsCard, IconView.Kind.SHIELD, "Bloqueador de anuncios",
                prefs.getInt("ads_blocked_total", 0) + " anuncios bloqueados en total",
                adBlockEnabled(), checked -> {
                    prefs.edit().putBoolean("adblock", checked).apply();
                    Tab t = activeTab();
                    if (t != null && !t.isHome) t.web.reload();
                });
        addSwitchRow(toolsCard, IconView.Kind.EYE, "Bloqueo estricto",
                "Bloquea también rastreadores y redes sociales incrustadas",
                adBlockStrict(), checked -> {
                    prefs.edit().putBoolean("adblock_strict", checked).apply();
                    Tab t = activeTab();
                    if (t != null && !t.isHome) t.web.reload();
                });
        addChoiceRow(toolsCard, IconView.Kind.DOWNLOAD, "Descargas",
                "Archivos guardados en la carpeta Descargas", this::showDownloads);
        addChoiceRow(toolsCard, IconView.Kind.PUZZLE, "Extensiones de Prisma",
                "Catálogo con categorías: aspecto, privacidad y herramientas", this::showExtensions);
        addChoiceRow(toolsCard, IconView.Kind.LIST, "Lista de lectura",
                readArray("reading_list").length() + " guardadas", this::showReadingList);
        addChoiceRow(toolsCard, IconView.Kind.SHIELD, "Informe de privacidad",
                prefs.getInt("ads_blocked_total", 0) + " bloqueados en total",
                this::showPrivacyReport);
        addChoiceRow(toolsCard, IconView.Kind.GAME, "Prisma Runner",
                "Minijuego original sin conexión", this::showGame);
        addChoiceRow(toolsCard, IconView.Kind.TIMER, "Modo enfoque",
                focusActive() ? focusRemainingText() : "Pausa sitios que distraen",
                this::showFocus);
        addChoiceRow(toolsCard, IconView.Kind.PRIVATE, "Nueva pestaña privada",
                "Sin historial ni restauración al cerrarla",
                () -> openInNewTab(HOME_URL, true, true));

        // Accesibilidad
        LinearLayout accessCard = settingsCard(content, "Accesibilidad");
        addSwitchRow(accessCard, IconView.Kind.EYE, "Píldora siempre expandida",
                "No compactar la barra al hacer scroll",
                "nunca".equals(prefs.getString("bar_behavior", "minimizar")), checked -> {
                    prefs.edit().putString("bar_behavior", checked ? "nunca" : "minimizar")
                            .putBoolean("dock_always_expanded", checked).apply();
                    if (checked) setBarMinimized(false);
                });
        addChoiceRow(accessCard, IconView.Kind.TEXT, "Texto web grande",
                "Pone el texto de las páginas al 130 %", () -> {
                    prefs.edit().putInt("text_zoom", 130).apply();
                    for (Tab t : tabs) t.web.getSettings().setTextZoom(130);
                    reopenSettings();
                });

        // Acerca de
        LinearLayout aboutCard = settingsCard(content, "Acerca de");
        settingRow(aboutCard, IconView.Kind.INFO, "Prisma Glass " + VERSION,
                "Navegador de cristal original, sin rastreadores propios");
        addChoiceRow(aboutCard, IconView.Kind.SHIELD, "Privacidad y permisos",
                "Qué guarda Prisma y qué no", this::showPrivacy);
        addChoiceRow(aboutCard, IconView.Kind.WARN, "¿Por qué Android avisa al instalar?",
                "El aviso de app desconocida, explicado claro", this::showInstallWarningInfo);
        addChoiceRow(aboutCard, IconView.Kind.SPARKLE, "Ver la bienvenida otra vez",
                "Cristal, bloqueador, descargas y Modo Prisma",
                () -> showOnboarding(0));

        TextView footer = label("Prisma Glass " + VERSION + " · Tus datos viven en tu móvil", 12,
                inkSub(), false);
        footer.setPadding(0, dp(22), 0, 0);
        content.addView(footer);
    }

    // ---------- navegador predeterminado (rol oficial) ----------
    /** Estado real: ¿tiene Prisma Glass el rol de navegador de Android? */
    private boolean isDefaultBrowser() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
                return rm != null && rm.isRoleAvailable(RoleManager.ROLE_BROWSER)
                        && rm.isRoleHeld(RoleManager.ROLE_BROWSER);
            }
            Intent probe = new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"));
            android.content.pm.ResolveInfo info = getPackageManager()
                    .resolveActivity(probe, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
            return info != null && info.activityInfo != null
                    && getPackageName().equals(info.activityInfo.packageName);
        } catch (Exception e) {
            return false;
        }
    }

    /** Lanza el diálogo oficial del sistema para pedir el rol de navegador. */
    private void requestDefaultBrowser() {
        if (isDefaultBrowser()) {
            toast("Prisma Glass ya es tu navegador predeterminado");
            openDefaultAppsSettings();
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
                    startActivityForResult(
                            rm.createRequestRoleIntent(RoleManager.ROLE_BROWSER), REQ_ROLE);
                    return;
                }
            }
        } catch (Exception ignored) { }
        openDefaultAppsSettings();
    }

    private void openDefaultAppsSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
                toast("Abre Ajustes de Android → Apps → Apps predeterminadas");
            }
        }
    }

    /** Explicación honesta del aviso de instalación fuera de Google Play. */
    private void showInstallWarningInfo() {
        glassDialog()
                .setTitle(t("¿Por qué Android avisa al instalar Prisma Glass?"))
                .setMessage(t("Prisma Glass se instala con un archivo APK, fuera de Google Play. ")
                        + "Android avisa de cualquier app que no viene de Play y cuyo creador "
                        + "Google no ha verificado: es un aviso de origen desconocido, no una "
                        + "detección de virus.\n\n"
                        + "Prisma solo pide permiso de internet y estado de red, no tiene "
                        + "rastreadores y tus datos viven en tu móvil.\n\n"
                        + "Ese aviso solo desaparecería publicando la app en Google Play con "
                        + "cuenta de desarrollador y revisión de Google. Mientras tanto, al "
                        + "instalar toca «Más detalles» → «Instalar de todas formas».")
                .setPositiveButton(t("Entendido"), null)
                .show();
    }

    /** Reconstruye Ajustes conservando la posicion de desplazamiento. */
    private void reopenSettings() {
        if (settingsScroll != null) pendingSettingsScroll = settingsScroll.getScrollY();
        showSettings();
    }

    private void askCustomHomeUrl() {
        EditText input = new EditText(this);
        input.setHint(t("ejemplo.com"));
        input.setText(prefs.getString("home_custom_url", ""));
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        int pad = dp(22);
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(pad, dp(8), pad, 0);
        wrap.addView(input);
        glassDialog()
                .setTitle(t("URL de inicio personalizada"))
                .setView(wrap)
                .setPositiveButton(t("Guardar"), (d, w) -> {
                    prefs.edit().putString("home_custom_url", input.getText().toString().trim())
                            .putString("home_choice", "custom").apply();
                    reopenSettings();
                })
                .setNegativeButton(t("Cancelar"), (d, w) -> reopenSettings())
                .show();
    }

    private void clearBrowsingData() {
        CookieManager.getInstance().removeAllCookies(null);
        CookieManager.getInstance().flush();
        WebStorage.getInstance().deleteAllData();
        for (Tab t : tabs) {
            t.web.clearCache(true);
            t.web.clearHistory();
            t.web.clearFormData();
        }
        toast("Datos de navegación borrados");
    }

    // ---------- acciones ----------
    private void shareCurrent() {
        Tab t = activeTab();
        if (t == null || t.isHome) { toast("Abre una página para compartirla"); return; }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, t.title);
        intent.putExtra(Intent.EXTRA_TEXT, t.title + "\n" + t.url);
        startActivity(Intent.createChooser(intent, "Compartir enlace"));
    }

    private void copyCurrent() {
        Tab t = activeTab();
        if (t == null || t.isHome) { toast("Abre una página para copiar su enlace"); return; }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("URL", t.url));
        toast("Enlace copiado");
    }

    private void setDesktopMode(boolean enabled) {
        prefs.edit().putBoolean("desktop", enabled).apply();
        for (Tab t : tabs) applyWebSettings(t.web);
        Tab t = activeTab();
        if (t != null && !t.isHome) t.web.reload();
        toast(enabled ? "Modo escritorio activado" : "Modo móvil activado");
    }

    // ---------- enlaces internos prisma:// ----------
    private boolean handlePrismaLink(String url) {
        if ("prisma://card".equals(url)) showPrismaCard();
        else if ("prisma://game".equals(url)) showGame();
        else if ("prisma://downloads".equals(url)) showDownloads();
        else if ("prisma://extensions".equals(url)) showExtensions();
        else if ("prisma://settings".equals(url)) showSettings();
        else if ("prisma://focus".equals(url)) showFocus();
        else goHome(activeTab());
        return true;
    }

    private boolean isOnline() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo info = cm == null ? null : cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    // ---------- sugerencias de la barra ----------
    private void hideSuggestions() {
        if (suggestionsBox != null) suggestionsBox.setVisibility(View.GONE);
    }

    private void showSuggestions(String query) {
        if (suggestionsBox == null) return;
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        Tab t = activeTab();
        if (t != null && q.equals(t.url.toLowerCase(Locale.US))) q = "";
        suggestionsBox.removeAllViews();
        int shown = 0;
        String[][] sources = {{"bookmarks", "Favorito"}, {"history", "Historial"}};
        for (String[] src : sources) {
            JSONArray arr = readArray(src[0]);
            for (int i = 0; i < arr.length() && shown < 6; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String url = o.optString("url");
                String title = o.optString("title", url);
                if (url.isEmpty() || HOME_URL.equals(url)) continue;
                if (!q.isEmpty() && !title.toLowerCase(Locale.US).contains(q)
                        && !url.toLowerCase(Locale.US).contains(q)) continue;
                suggestionsBox.addView(suggestionRow(
                        "bookmarks".equals(src[0]) ? IconView.Kind.STAR_FILL : IconView.Kind.HISTORY,
                        title, prettyDomain(url) + " · " + src[1], url));
                shown++;
            }
        }
        JSONArray searches = readArray("recent_searches");
        for (int i = 0; i < searches.length() && shown < 6; i++) {
            String term = searches.optString(i);
            if (term.isEmpty()) continue;
            if (!q.isEmpty() && !term.toLowerCase(Locale.US).contains(q)) continue;
            suggestionsBox.addView(suggestionRow(IconView.Kind.SEARCH, term,
                    "Buscar en " + engine()[1], term));
            shown++;
        }
        if (!q.isEmpty() && shown < 6) {
            suggestionsBox.addView(suggestionRow(IconView.Kind.SEARCH,
                    "Buscar «" + query.trim() + "»", "En " + engine()[1], query.trim()));
            shown++;
        }
        suggestionsBox.setVisibility(shown == 0 ? View.GONE : View.VISIBLE);
        // Sugerencias en vivo del buscador, como al buscar «agua» en Google
        if (q.length() >= 2 && !q.contains(".")) {
            final int seq = ++suggestionSeq;
            final String asked = query.trim();
            mainHandler.postDelayed(() -> {
                if (seq != suggestionSeq) return;
                fetchWebSuggestions(asked, suggestions -> {
                    if (seq != suggestionSeq || !addressBar.hasFocus()) return;
                    if (!asked.equals(addressBar.getText().toString().trim())) return;
                    int added = 0;
                    for (String suggestion : suggestions) {
                        if (added >= 5) break;
                        if (suggestion.equalsIgnoreCase(asked)) continue;
                        suggestionsBox.addView(suggestionRow(IconView.Kind.SEARCH,
                                suggestion, "Sugerencia de búsqueda", suggestion), added);
                        added++;
                    }
                    if (added > 0) suggestionsBox.setVisibility(View.VISIBLE);
                });
            }, 220);
        }
    }

    private LinearLayout suggestionRow(IconView.Kind kind, String title, String sub, String target) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(9), dp(10), dp(9));
        row.setBackground(ripple(solidDrawable(solidRowFill(), 20), 20));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        row.setLayoutParams(lp);
        row.setClickable(true);
        IconView icon = new IconView(this, kind);
        icon.setIconColor(accentInk());
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
        row.addView(icon);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(11), 0, 0, 0);
        TextView titleView = label(title, 15, ink(), true);
        titleView.setGravity(Gravity.START);
        titleView.setSingleLine(true);
        texts.addView(titleView);
        TextView subView = label(sub, 12, inkSub(), false);
        subView.setGravity(Gravity.START);
        subView.setSingleLine(true);
        texts.addView(subView);
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.setOnClickListener(v -> {
            hideSuggestions();
            navigate(target);
            addressBar.clearFocus();
            hideKeyboard();
        });
        return row;
    }

    private void recordRecentSearch(String term) {
        if (term == null || term.trim().isEmpty()) return;
        JSONArray arr = readArray("recent_searches");
        JSONArray out = new JSONArray();
        out.put(term.trim());
        for (int i = 0; i < arr.length() && out.length() < 12; i++) {
            String v = arr.optString(i);
            if (!v.equalsIgnoreCase(term.trim())) out.put(v);
        }
        prefs.edit().putString("recent_searches", out.toString()).apply();
    }

    // ---------- buscador de ajustes ----------
    private void filterSettings(View view, String query) {
        if (!(view instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof LinearLayout && child.getParent() == group
                    && group.getId() == View.NO_ID) {
                // filas y tarjetas: se filtran por el texto que contienen
            }
            filterSettings(child, query);
        }
        // Solo se ocultan filas de ajuste (tienen icono + textos + control)
        if (view instanceof LinearLayout && ((LinearLayout) view).getOrientation() == LinearLayout.HORIZONTAL
                && group.getChildCount() >= 2 && group.getChildAt(0) instanceof IconView) {
            StringBuilder text = new StringBuilder();
            collectText(view, text);
            boolean match = query.isEmpty()
                    || text.toString().toLowerCase(Locale.US).contains(query);
            view.setVisibility(match ? View.VISIBLE : View.GONE);
        }
    }

    private void collectText(View view, StringBuilder out) {
        if (view instanceof TextView) out.append(((TextView) view).getText()).append(' ');
        if (view instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) view;
            for (int i = 0; i < g.getChildCount(); i++) collectText(g.getChildAt(i), out);
        }
    }

    // ---------- bloqueador de anuncios ----------
    private static final String[] AD_DOMAINS = {
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google.", "amazon-adsystem.com", "taboola.com", "outbrain.com",
            "criteo.com", "criteo.net", "pubmatic.com", "rubiconproject.com",
            "openx.net", "smartadserver.com", "adnxs.com", "adsrvr.org",
            "moatads.com", "yieldmo.com", "teads.tv", "revcontent.com", "mgid.com",
            "popads.net", "propellerads.com", "adsterra.com", "exoclick.com",
            "juicyads.com", "trafficjunky.net", "adroll.com", "casalemedia.com",
            "contextweb.com", "sharethrough.com", "triplelift.com", "33across.com",
            "sovrn.com", "indexww.com", "lijit.com", "bidswitch.net", "appnexus.com",
            "advertising.com", "zedo.com", "undertone.com", "gumgum.com"
    };
    private static final String[] TRACKER_DOMAINS = {
            "google-analytics.com", "googletagmanager.com", "connect.facebook.net",
            "platform.twitter.com", "hotjar.com", "segment.com", "segment.io",
            "mixpanel.com", "amplitude.com", "clarity.ms", "bat.bing.com",
            "snap.licdn.com", "scorecardresearch.com", "quantserve.com",
            "fullstory.com", "mouseflow.com", "crazyegg.com", "newrelic.com"
    };

    private Set<String> adAllowlist() {
        return new HashSet<>(prefs.getStringSet("ad_allowlist", new HashSet<>()));
    }

    private boolean shouldBlockAd(String url, Tab tab) {
        if (!adBlockEnabled() || url == null) return false;
        String pageDomain = prettyDomain(tab == null ? "" : tab.url);
        if (adAllowlist().contains(pageDomain)) return false;
        String host;
        try {
            host = Uri.parse(url).getHost();
        } catch (Exception e) {
            return false;
        }
        if (host == null) return false;
        host = host.toLowerCase(Locale.US);
        for (String d : AD_DOMAINS) if (host.contains(d)) return true;
        if (adBlockStrict()) {
            for (String d : TRACKER_DOMAINS) if (host.contains(d)) return true;
            String lower = url.toLowerCase(Locale.US);
            if (lower.contains("/ads/") || lower.contains("/adserver")
                    || lower.contains("banner_ads") || lower.contains("/popunder")) return true;
        }
        return false;
    }

    private void showAdBlock() {
        Tab t = activeTab();
        String domain = t == null || t.isHome ? "" : prettyDomain(t.url);
        LinearLayout shell = overlayShell("Bloqueador de anuncios",
                "Menos ruido, páginas más rápidas. Tú mandas en cada sitio.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);

        LinearLayout stats = settingsCard(content, "Resumen");
        settingRow(stats, IconView.Kind.SHIELD, "Bloqueados en total",
                String.valueOf(prefs.getInt("ads_blocked_total", 0)));
        settingRow(stats, IconView.Kind.GLOBE,
                domain.isEmpty() ? "Sin sitio abierto" : "En " + domain,
                t == null ? "0 bloqueados" : t.blockedAds + " bloqueados en esta pestaña");

        LinearLayout control = settingsCard(content, "Control");
        addSwitchRow(control, IconView.Kind.SHIELD, "Bloqueador activado",
                "Bloquea redes publicitarias conocidas", adBlockEnabled(), checked -> {
                    prefs.edit().putBoolean("adblock", checked).apply();
                    if (t != null && !t.isHome) t.web.reload();
                });
        addSwitchRow(control, IconView.Kind.EYE, "Modo estricto",
                "También rastreadores y widgets sociales", adBlockStrict(), checked -> {
                    prefs.edit().putBoolean("adblock_strict", checked).apply();
                    if (t != null && !t.isHome) t.web.reload();
                });
        if (!domain.isEmpty()) {
            boolean allowed = adAllowlist().contains(domain);
            addSwitchRow(control, IconView.Kind.CHECK, "Permitir anuncios en " + domain,
                    "Útil si un sitio te lo pide para funcionar", allowed, checked -> {
                        Set<String> set = adAllowlist();
                        if (checked) set.add(domain); else set.remove(domain);
                        prefs.edit().putStringSet("ad_allowlist", set).apply();
                        if (t != null && !t.isHome) t.web.reload();
                    });
        }
        addChoiceRow(control, IconView.Kind.TRASH, "Restablecer contador y permisos",
                "Borra el total y la lista de sitios permitidos",
                () -> confirm("Restablecer bloqueador",
                        "Se borrarán el contador y los sitios permitidos.", "Restablecer", () -> {
                            prefs.edit().remove("ads_blocked_total").remove("ad_allowlist").apply();
                            showAdBlock();
                        }));

        TextView note = label("El bloqueador usa una lista interna de dominios publicitarios. "
                        + "No envía tu navegación a ningún servidor y puede desactivarse por sitio "
                        + "si una página deja de funcionar.",
                13, inkSub(), false);
        note.setGravity(Gravity.START);
        note.setPadding(dp(6), dp(18), dp(6), dp(24));
        content.addView(note);
    }

    // ---------- descargas ----------
    private void recordDownload(long id, String name, String url, String mime) {
        JSONArray arr = readArray("downloads");
        JSONArray out = new JSONArray();
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("url", url);
            o.put("mime", mime == null ? "" : mime);
            o.put("time", System.currentTimeMillis());
        } catch (Exception ignored) { }
        out.put(o);
        for (int i = 0; i < arr.length() && out.length() < 100; i++) out.put(arr.opt(i));
        prefs.edit().putString("downloads", out.toString()).apply();
    }

    private String formatBytes(long bytes) {
        if (bytes < 0) return "Tamaño desconocido";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024f);
        if (bytes < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB", bytes / 1048576f);
        return String.format(Locale.US, "%.2f GB", bytes / 1073741824f);
    }

    private void showDownloads() {
        LinearLayout shell = overlayShell("Descargas",
                "Guardadas en la carpeta Descargas del móvil", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, dp(24));
        scroll.addView(list);
        renderDownloads(list);
    }

    private void renderDownloads(LinearLayout list) {
        list.removeAllViews();
        JSONArray arr = readArray("downloads");
        if (arr.length() == 0) {
            TextView empty = label("Todavía no hay descargas.\n"
                            + "Cuando descargues un archivo aparecerá aquí con su estado.",
                    16, inkSub(), false);
            empty.setPadding(dp(8), dp(42), dp(8), 0);
            list.addView(empty);
            return;
        }
        DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        SimpleDateFormat fmt = new SimpleDateFormat("d MMM yyyy · HH:mm", new Locale("es", "ES"));
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final long id = o.optLong("id", -1);
            final String name = o.optString("name", "Archivo");
            final String url = o.optString("url");
            final String mime = o.optString("mime");
            long time = o.optLong("time", 0);

            String status = "Registrada";
            long total = -1, done = 0;
            String localUri = null;
            int statusCode = -1;
            if (dm != null && id >= 0) {
                Cursor c = null;
                try {
                    c = dm.query(new DownloadManager.Query().setFilterById(id));
                    if (c != null && c.moveToFirst()) {
                        statusCode = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                        total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                        done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                        localUri = c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI));
                        switch (statusCode) {
                            case DownloadManager.STATUS_SUCCESSFUL: status = "Completada"; break;
                            case DownloadManager.STATUS_RUNNING: status = "Descargando"; break;
                            case DownloadManager.STATUS_PENDING: status = "En espera"; break;
                            case DownloadManager.STATUS_PAUSED: status = "En pausa"; break;
                            case DownloadManager.STATUS_FAILED: status = "Falló"; break;
                            default: status = "Registrada"; break;
                        }
                    } else {
                        status = "No encontrada en el sistema";
                    }
                } catch (Exception ignored) {
                } finally {
                    if (c != null) c.close();
                }
            }
            final String finalLocalUri = localUri;
            final int finalStatus = statusCode;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(15), dp(13), dp(15), dp(11));
            card.setBackground(solidDrawable(solidRowFill(), 24));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = dp(10);
            card.setLayoutParams(cardLp);

            TextView nameView = label(name, 16, ink(), true);
            nameView.setGravity(Gravity.START);
            nameView.setMaxLines(2);
            card.addView(nameView);
            String detail = status + " · " + formatBytes(total);
            if (statusCode == DownloadManager.STATUS_RUNNING && total > 0) {
                detail += " · " + Math.round(done * 100f / total) + " %";
            }
            if (time > 0) detail += "\n" + fmt.format(new Date(time));
            TextView detailView = label(detail, 13, inkSub(), false);
            detailView.setGravity(Gravity.START);
            detailView.setPadding(0, dp(4), 0, dp(8));
            card.addView(detailView);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            card.addView(actions);
            if (finalLocalUri != null && finalStatus == DownloadManager.STATUS_SUCCESSFUL) {
                actions.addView(downloadAction("Abrir", () -> openDownloaded(id, mime, false)));
                actions.addView(downloadAction("Compartir", () -> openDownloaded(id, mime, true)));
            }
            if (finalStatus == DownloadManager.STATUS_FAILED
                    || finalStatus == DownloadManager.STATUS_PAUSED) {
                actions.addView(downloadAction("Reintentar", () -> {
                    startDownload(url, null, null, mime.isEmpty() ? null : mime);
                    list.postDelayed(() -> renderDownloads(list), 600);
                }));
            }
            if (finalStatus == DownloadManager.STATUS_RUNNING
                    || finalStatus == DownloadManager.STATUS_PENDING) {
                actions.addView(downloadAction("Cancelar", () -> {
                    if (dm != null) dm.remove(id);
                    renderDownloads(list);
                }));
            }
            actions.addView(downloadAction("Eliminar", () ->
                    confirm("Eliminar descarga",
                            "Se quitará del registro y el gestor del sistema borrará el archivo si sigue ahí.",
                            "Eliminar", () -> {
                                if (dm != null && id >= 0) dm.remove(id);
                                JSONArray current = readArray("downloads");
                                JSONArray out = new JSONArray();
                                for (int j = 0; j < current.length(); j++) {
                                    JSONObject item = current.optJSONObject(j);
                                    if (item != null && item.optLong("id", -2) != id) out.put(item);
                                }
                                prefs.edit().putString("downloads", out.toString()).apply();
                                renderDownloads(list);
                            })));
            list.addView(card);
        }
        LinearLayout refresh = new LinearLayout(this);
        refresh.setOrientation(LinearLayout.HORIZONTAL);
        refresh.setGravity(Gravity.CENTER);
        refresh.setPadding(0, dp(12), 0, dp(8));
        refresh.setClickable(true);
        IconView icon = new IconView(this, IconView.Kind.RELOAD);
        icon.setIconColor(theme().accent);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(21), dp(21)));
        refresh.addView(icon);
        refresh.addView(label("  Actualizar estados", 15, accentInk(), true));
        refresh.setOnClickListener(v -> renderDownloads(list));
        list.addView(refresh);
    }

    private TextView downloadAction(String text, Runnable action) {
        TextView b = label(text, 14, accentInk(), true);
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        b.setBackground(ripple(solidDrawable(solidFill(), 18), 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        b.setLayoutParams(lp);
        b.setClickable(true);
        b.setContentDescription(text);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void openDownloaded(long downloadId, String mime, boolean share) {
        try {
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            Uri uri = dm == null ? null : dm.getUriForDownloadedFile(downloadId);
            if (uri == null) throw new IllegalStateException("sin uri");
            Intent intent = new Intent(share ? Intent.ACTION_SEND : Intent.ACTION_VIEW);
            String type = mime == null || mime.isEmpty() ? "*/*" : mime;
            if (share) {
                intent.setType(type);
                intent.putExtra(Intent.EXTRA_STREAM, uri);
            } else {
                intent.setDataAndType(uri, type);
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, share ? "Compartir archivo" : "Abrir archivo"));
        } catch (Exception e) {
            toast("No se pudo abrir el archivo. Búscalo en la carpeta Descargas.");
        }
    }

    // ---------- extensiones de Prisma ----------
    // clave, categoría, nombre, descripción, icono
    private static final Object[][] EXT_CATALOG = {
            {"dark_web", "Aspecto y lectura", "Modo oscuro web",
                    "Oscurece las páginas claras para leer de noche sin deslumbrarte.", IconView.Kind.MOON},
            {"warm_night", "Aspecto y lectura", "Filtro cálido nocturno",
                    "Tono sepia suave que descansa la vista por la noche.", IconView.Kind.SUN},
            {"grayscale", "Aspecto y lectura", "Blanco y negro",
                    "Quita el color de las webs para concentrarte en el texto.", IconView.Kind.EYE},
            {"clean_reader", "Aspecto y lectura", "Lector limpio",
                    "Oculta cabeceras, pies y barras laterales y centra el artículo.", IconView.Kind.READER},
            {"big_text", "Aspecto y lectura", "Texto más grande",
                    "Aumenta la letra y el interlineado de las páginas.", IconView.Kind.TEXT},
            {"link_highlight", "Aspecto y lectura", "Resaltar enlaces",
                    "Marca todos los enlaces para verlos de un vistazo.", IconView.Kind.LINK},
            {"hide_images", "Aspecto y lectura", "Ocultar imágenes",
                    "Lee sin fotos ni vídeos: más rápido y con menos datos.", IconView.Kind.IMAGE},
            {"remove_sticky", "Aspecto y lectura", "Quitar barras pegajosas",
                    "Esconde las barras fijas de abajo que tapan el contenido.", IconView.Kind.WINDOW},
            {"popup_block", "Privacidad", "Bloquear popups",
                    "Impide que las webs abran ventanas y pestañas solas.", IconView.Kind.WINDOW},
            {"cookie_reject", "Privacidad", "Rechazar cookies automáticamente",
                    "Pulsa «rechazar» en los avisos de cookies cuando aparecen.", IconView.Kind.SHIELD},
            {"hide_cookie_banners", "Privacidad", "Ocultar avisos de cookies",
                    "Esconde los carteles de cookies que ocupan media pantalla.", IconView.Kind.EYE},
            {"links_new_tab", "Herramientas", "Enlaces en pestaña nueva",
                    "Cada enlace se abre en otra pestaña y no pierdes la actual.", IconView.Kind.TABS},
            {"video_fast", "Herramientas", "Vídeos a 1,5×",
                    "Acelera los vídeos de las páginas a velocidad y media.", IconView.Kind.PLAY},
            {"auto_scroll", "Herramientas", "Desplazamiento automático",
                    "La página baja sola, despacio, para leer sin tocar.", IconView.Kind.ARROW_DOWN},
    };

    private void showExtensions() {
        LinearLayout shell = overlayShell("Extensiones",
                "Propias de Prisma y de Chrome importadas (parcial).", true);
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(dp(15), 0, dp(10), 0);
        searchRow.setBackground(glassDrawable(darkUi() ? Color.argb(70, 255, 255, 255) : Color.argb(215, 255, 255, 255), 27));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        searchLp.topMargin = dp(14);
        shell.addView(searchRow, searchLp);
        IconView searchIcon = new IconView(this, IconView.Kind.SEARCH);
        searchIcon.setIconColor(inkSub());
        searchIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));
        searchRow.addView(searchIcon);
        EditText filter = new EditText(this);
        filter.setHint(t("Buscar extensiones"));
        filter.setHintTextColor(inkSub());
        filter.setTextColor(ink());
        filter.setTextSize(16);
        filter.setSingleLine(true);
        filter.setBackgroundColor(Color.TRANSPARENT);
        filter.setPadding(dp(10), 0, dp(4), 0);
        searchRow.addView(filter, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        final String[] category = {"Todas"};
        HorizontalScrollView chipsScroll = new HorizontalScrollView(this);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams chipsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipsLp.topMargin = dp(12);
        shell.addView(chipsScroll, chipsLp);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chipsScroll.addView(chips);

        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(6);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);

        Runnable[] renderRef = new Runnable[1];
        Runnable render = () -> {
            // chips de categoría
            chips.removeAllViews();
            String[] cats = {"Todas", "Aspecto y lectura", "Privacidad", "Herramientas", "Acciones"};
            for (String cat : cats) {
                boolean selected = cat.equals(category[0]);
                TextView chip = label(cat, 13, selected ? Color.WHITE : ink(), true);
                chip.setPadding(dp(15), dp(8), dp(15), dp(8));
                if (selected) {
                    GradientDrawable bg = new GradientDrawable(
                            GradientDrawable.Orientation.LEFT_RIGHT,
                            new int[]{blend(theme().accent, Color.BLACK, 0.30f), blend(theme().orbs[1], Color.BLACK, 0.30f)});
                    bg.setCornerRadius(dp(20));
                    chip.setBackground(ripple(bg, 20));
                } else {
                    chip.setBackground(ripple(solidDrawable(solidRowFill(), 20), 20));
                }
                LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                chipLp.rightMargin = dp(8);
                chip.setLayoutParams(chipLp);
                chip.setClickable(true);
                chip.setOnClickListener(v -> {
                    category[0] = cat;
                    renderRef[0].run();
                });
                chips.addView(chip);
            }
            content.removeAllViews();
            buildChromeExtensionsSection(content);
            String query = filter.getText().toString().trim().toLowerCase(Locale.US);
            int active = 0;
            for (Object[] ext : EXT_CATALOG) {
                if (extEnabled((String) ext[0], false)) active++;
            }
            TextView summary = label(active == 0
                            ? "Ninguna extensión activada todavía. Prueba el modo oscuro web."
                            : active + (active == 1 ? " extensión activada" : " extensiones activadas")
                            + " · se aplican al instante en tus pestañas",
                    13, inkSub(), false);
            summary.setGravity(Gravity.START);
            summary.setPadding(dp(6), dp(10), dp(6), dp(2));
            content.addView(summary);

            String lastCategory = "";
            LinearLayout card = null;
            int shown = 0;
            for (Object[] ext : EXT_CATALOG) {
                String key = (String) ext[0];
                String cat = (String) ext[1];
                String name = (String) ext[2];
                String desc = (String) ext[3];
                if (!"Todas".equals(category[0]) && !cat.equals(category[0])) continue;
                if (!query.isEmpty() && !name.toLowerCase(Locale.US).contains(query)
                        && !desc.toLowerCase(Locale.US).contains(query)
                        && !cat.toLowerCase(Locale.US).contains(query)) continue;
                if (!cat.equals(lastCategory)) {
                    card = settingsCard(content, cat);
                    lastCategory = cat;
                }
                shown++;
                addSwitchRow(card, (IconView.Kind) ext[4], name, desc,
                        extEnabled(key, false), checked -> {
                            prefs.edit().putBoolean("ext_" + key, checked).apply();
                            if ("popup_block".equals(key)) {
                                for (Tab t : tabs) applyWebSettings(t.web, t.privateMode);
                            }
                            Tab t = activeTab();
                            if (t != null) applyExtensions(t);
                            toast(name + (checked ? " activada" : " desactivada"));
                        });
            }
            if (("Todas".equals(category[0]) || "Acciones".equals(category[0]))
                    && (query.isEmpty() || "traducir qr prisma enfoque juego contraseña captura imprimir lectura"
                    .contains(query))) {
                LinearLayout actions = settingsCard(content, "Acciones rápidas");
                addChoiceRow(actions, IconView.Kind.TRANSLATE, "Traducir esta página",
                        "Abre el traductor web en español", this::translateCurrent);
                addChoiceRow(actions, IconView.Kind.QR, "Código QR de esta página",
                        "Para abrirla en otro dispositivo", this::showPrismaCard);
                addChoiceRow(actions, IconView.Kind.SPARKLE, "Modo Prisma",
                        "Tarjeta compartible con QR y acciones rápidas", this::showPrismaCard);
                addChoiceRow(actions, IconView.Kind.LIST, "Guardar en lista de lectura",
                        "Para leer esta página con calma", () -> {
                            saveToReadingList();
                            hideOverlay();
                        });
                addChoiceRow(actions, IconView.Kind.IMAGE, "Guardar captura de la página",
                        "En tu galería, carpeta Prisma Glass", this::saveScreenshot);
                addChoiceRow(actions, IconView.Kind.PRINT, "Imprimir o guardar en PDF",
                        "Con el sistema de impresión de Android", this::printPage);
                addChoiceRow(actions, IconView.Kind.KEY, "Generador de contraseñas",
                        "Contraseñas seguras creadas en tu móvil", this::showPasswordGenerator);
                addChoiceRow(actions, IconView.Kind.TIMER, "Temporizador de enfoque",
                        focusActive() ? focusRemainingText() : "Pausa sitios que distraen", this::showFocus);
                addChoiceRow(actions, IconView.Kind.GAME, "Prisma Runner",
                        "Minijuego para cuando no haya conexión", this::showGame);
                shown++;
            }
            if (shown == 0) {
                TextView empty = label("Sin extensiones para tu búsqueda.", 15, inkSub(), false);
                empty.setPadding(dp(8), dp(36), dp(8), 0);
                content.addView(empty);
            }
        };
        renderRef[0] = render;
        filter.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { render.run(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        render.run();
    }

    private void importChromeExtension(Uri uri) {
        toast("Importando extensión…");
        new Thread(() -> {
            String message;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) throw new Exception("No se pudo leer el archivo");
                String name = ChromeExtensions.importFrom(this, prefs, in);
                message = "Extensión importada: " + name;
            } catch (Exception e) {
                message = "No se pudo importar: " + e.getMessage();
            }
            String finalMessage = message;
            runOnUiThread(() -> {
                toast(finalMessage);
                Tab t = activeTab();
                if (t != null) applyExtensions(t);
                showExtensions();
            });
        }).start();
    }

    /** Sección honesta de extensiones de Chrome importadas (parcial). */
    private void buildChromeExtensionsSection(LinearLayout shell) {
        LinearLayout card = settingsCard(shell, "Extensiones de Chrome (parcial)");
        TextView note = label("Importa un .zip o .crx: se ejecutan sus content scripts "
                        + "(js/css) con chrome.storage básico. No hay background ni popup, "
                        + "así que no todas funcionarán.",
                13, inkSub(), false);
        note.setGravity(Gravity.START);
        note.setPadding(dp(10), dp(8), dp(10), dp(4));
        card.addView(note);
        addChoiceRow(card, IconView.Kind.PUZZLE, "Importar extensión de Chrome",
                "Archivo .zip o .crx con manifest.json", () -> {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                            "application/zip", "application/x-chrome-extension",
                            "application/octet-stream"});
                    try {
                        startActivityForResult(intent, REQ_EXT_IMPORT);
                    } catch (Exception e) {
                        toast("No hay app para elegir el archivo");
                    }
                });
        JSONArray imported = ChromeExtensions.list(prefs);
        for (int i = 0; i < imported.length(); i++) {
            JSONObject meta = imported.optJSONObject(i);
            if (meta == null) continue;
            final String extId = meta.optString("id");
            String perms = String.join(", ", ChromeExtensions.permissionsOf(meta));
            String sub = (meta.optString("version").isEmpty() ? "" : "v" + meta.optString("version") + " · ")
                    + (perms.isEmpty() ? "Sin permisos declarados" : "Permisos: " + perms);
            addSwitchRow(card, IconView.Kind.PUZZLE, meta.optString("name", "Extensión"), sub,
                    meta.optBoolean("enabled", true), checked -> {
                        ChromeExtensions.setEnabled(prefs, extId, checked);
                        Tab t = activeTab();
                        if (t != null) applyExtensions(t);
                    });
            addChoiceRow(card, IconView.Kind.TRASH, "Borrar " + meta.optString("name", "extensión"),
                    "Quita sus archivos y datos guardados", () ->
                            confirm("Borrar extensión", "Se eliminará de Prisma Glass.", "Borrar", () -> {
                                ChromeExtensions.remove(this, prefs, extId);
                                showExtensions();
                            }));
        }
    }

    private void applyExtensions(Tab tab) {
        if (tab == null || tab.isHome) return;
        StringBuilder css = new StringBuilder();
        List<String> filters = new ArrayList<>();
        boolean cssDarkFallback = webDarkEnabled() && Build.VERSION.SDK_INT < 29;
        if (cssDarkFallback) filters.add("invert(1) hue-rotate(180deg)");
        if (extEnabled("warm_night", false)) filters.add("sepia(0.38) saturate(0.92) brightness(0.97)");
        if (extEnabled("grayscale", false)) filters.add("grayscale(1)");
        if (!filters.isEmpty()) {
            css.append("html{filter:").append(String.join(" ", filters)).append("!important;background:#111}");
            if (cssDarkFallback) {
                css.append("img,video,canvas,picture{filter:invert(1) hue-rotate(180deg)!important}");
            }
        }
        if (extEnabled("clean_reader", false)) {
            css.append("header,footer,nav,aside{display:none!important}")
                    .append("body{max-width:760px!important;margin:0 auto!important;line-height:1.65!important}");
        }
        if (extEnabled("big_text", false)) {
            css.append("body{font-size:114%!important;line-height:1.7!important}");
        }
        if (extEnabled("link_highlight", false)) {
            css.append("a{outline:2px solid rgba(56,189,248,.8)!important;outline-offset:2px;border-radius:4px}");
        }
        if (extEnabled("hide_images", false)) {
            css.append("img,video,picture,canvas{visibility:hidden!important}");
        }
        if (extEnabled("hide_cookie_banners", false)) {
            css.append("[class*='cookie' i],[id*='cookie' i],[class*='consent' i],[id*='consent' i],"
                    + "[class*='gdpr' i]{display:none!important}");
        }
        if (webDarkEnabled()) {
            css.append(":root{color-scheme:dark!important}");
        }
        if (prefs.getBoolean("bottom_space", true)) {
            css.append("body{padding-bottom:118px!important}");
        }
        String cssText = css.toString().replace("'", "\\'");
        StringBuilder js = new StringBuilder("(function(){try{");
        js.append("var s=document.getElementById('prisma-ext');")
                .append("if(!s){s=document.createElement('style');s.id='prisma-ext';")
                .append("document.documentElement.appendChild(s);}")
                .append("s.textContent='").append(cssText).append("';");
        if (extEnabled("cookie_reject", false)) {
            js.append("var words=['rechazar','reject','solo esenciales','only essential','decline','no aceptar'];")
                    .append("document.querySelectorAll('button,a').forEach(function(b){")
                    .append("var t=(b.innerText||'').toLowerCase().trim();")
                    .append("if(t.length<40&&words.some(function(w){return t.indexOf(w)>=0}))b.click();});");
        }
        if (extEnabled("remove_sticky", false)) {
            js.append("document.querySelectorAll('div,section,aside,footer').forEach(function(e){")
                    .append("var st=getComputedStyle(e);var r=e.getBoundingClientRect();")
                    .append("if(st.position==='fixed'&&r.height>0&&r.height<190&&r.bottom>innerHeight-8)")
                    .append("e.style.display='none';});");
        }
        if (extEnabled("links_new_tab", false)) {
            js.append("document.querySelectorAll('a[href]').forEach(function(a){a.target='_blank';});");
        }
        if (extEnabled("video_fast", false)) {
            js.append("document.querySelectorAll('video').forEach(function(v){v.playbackRate=1.5;});");
        }
        js.append("if(window.__prismaScroll){clearInterval(window.__prismaScroll);window.__prismaScroll=null;}");
        if (extEnabled("auto_scroll", false)) {
            js.append("window.__prismaScroll=setInterval(function(){window.scrollBy(0,1);},28);");
        }
        js.append("}catch(e){}})()");
        tab.web.evaluateJavascript(js.toString(), null);
        String chromeJs = ChromeExtensions.injectionJs(this, prefs, tab.url);
        if (!chromeJs.isEmpty()) tab.web.evaluateJavascript(chromeJs, null);
    }


    private void applySiteSettings(Tab tab) {
        if (tab == null || tab.isHome || tab.url == null) return;
        String host = prettyDomain(tab.url);
        if (host.isEmpty()) return;
        tab.web.getSettings().setTextZoom(prefs.getInt(siteKey(host, "zoom"), textZoom()));
        tab.web.getSettings().setJavaScriptEnabled(prefs.getBoolean(siteKey(host, "js"), true));
    }

    private void applyDesktopForUrl(Tab tab, String url) {
        if (tab == null || url == null) return;
        String host = prettyDomain(url);
        boolean desktop = host.isEmpty() ? desktopMode()
                : prefs.getBoolean(siteKey(host, "desktop"), desktopMode());
        if (defaultUa.isEmpty()) defaultUa = tab.web.getSettings().getUserAgentString();
        tab.web.getSettings().setUserAgentString(desktop ? DESKTOP_UA : chromeUa(defaultUa));
    }

    private void translateCurrent() {
        Tab t = activeTab();
        if (t == null || t.isHome) {
            toast("Abre una página para traducirla");
            return;
        }
        try {
            String url = "https://translate.google.com/translate?sl=auto&tl=es&u="
                    + URLEncoder.encode(t.url, "UTF-8");
            openInNewTab(url, true);
        } catch (Exception e) {
            toast("No se pudo abrir el traductor");
        }
    }

    // ---------- Modo Prisma: tarjeta compartible con QR ----------
    private void showPrismaCard() {
        Tab t = activeTab();
        if (t != null) captureThumbnail(t);
        LinearLayout shell = overlayShell("Modo Prisma",
                "Tu página como tarjeta: comparte, escanea y sigue donde quieras.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(18));
        card.setBackground(solidDrawable(solidRowFill(), 30));
        card.setElevation(dp(14));
        content.addView(card);

        if (t != null && t.thumbnail != null && !t.isHome) {
            ImageView thumb = new ImageView(this);
            thumb.setImageBitmap(t.thumbnail);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            roundClip(thumb, 22);
            card.addView(thumb, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(170)));
        }
        LinearLayout meta = new LinearLayout(this);
        meta.setOrientation(LinearLayout.HORIZONTAL);
        meta.setGravity(Gravity.CENTER_VERTICAL);
        meta.setPadding(0, dp(14), 0, 0);
        if (t != null && t.favicon != null) {
            ImageView fav = new ImageView(this);
            fav.setImageBitmap(t.favicon);
            LinearLayout.LayoutParams favLp = new LinearLayout.LayoutParams(dp(26), dp(26));
            favLp.rightMargin = dp(10);
            fav.setLayoutParams(favLp);
            meta.addView(fav);
        } else {
            IconView globe = new IconView(this, IconView.Kind.SPARKLE);
            globe.setIconColor(theme().accent);
            LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(dp(26), dp(26));
            gLp.rightMargin = dp(10);
            globe.setLayoutParams(gLp);
            meta.addView(globe);
        }
        TextView domain = label(t == null || t.isHome ? "Prisma Glass" : prettyDomain(t.url),
                14, inkSub(), true);
        domain.setGravity(Gravity.START);
        meta.addView(domain);
        card.addView(meta);

        TextView titleView = label(t == null ? "Prisma Glass" : t.title, 21, ink(), true);
        titleView.setGravity(Gravity.START);
        titleView.setPadding(0, dp(8), 0, 0);
        titleView.setMaxLines(3);
        card.addView(titleView);
        TextView urlView = label(t == null || t.isHome ? "Página de inicio" : t.url, 13, inkSub(), false);
        urlView.setGravity(Gravity.START);
        urlView.setSingleLine(true);
        urlView.setPadding(0, dp(5), 0, 0);
        card.addView(urlView);

        if (t != null && !t.isHome) {
            WebView qr = new WebView(this);
            qr.setBackgroundColor(Color.TRANSPARENT);
            qr.getSettings().setJavaScriptEnabled(false);
            String qrUrl = "";
            try {
                qrUrl = "https://api.qrserver.com/v1/create-qr-code/?size=420x420&margin=12&data="
                        + URLEncoder.encode(t.url, "UTF-8");
            } catch (Exception ignored) { }
            String html = "<html><body style='margin:0;display:flex;justify-content:center;"
                    + "background:transparent'><img style='width:190px;height:190px;border-radius:18px' src='"
                    + qrUrl + "'></body></html>";
            qr.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
            LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(205));
            qrLp.topMargin = dp(14);
            card.addView(qr, qrLp);
            TextView qrNote = label("El QR se genera con un servicio web: solo se envía la dirección de esta página.",
                    11, inkSub(), false);
            qrNote.setPadding(dp(8), dp(4), dp(8), 0);
            card.addView(qrNote);
        }

        LinearLayout actions = settingsCard(content, "Acciones rápidas");
        addChoiceRow(actions, IconView.Kind.SHARE, "Compartir tarjeta",
                "Título y enlace en cualquier app", () -> { shareCurrent(); });
        addChoiceRow(actions, IconView.Kind.COPY, "Copiar enlace", null, this::copyCurrent);
        addChoiceRow(actions, IconView.Kind.STAR, "Guardar en favoritos", null,
                () -> { toggleBookmark(); });
        addChoiceRow(actions, IconView.Kind.TIMER, "Enfocarme en esta página",
                focusActive() ? focusRemainingText() : "Pausa distracciones un rato", this::showFocus);
        addChoiceRow(actions, IconView.Kind.TRANSLATE, "Traducir página", null, this::translateCurrent);
    }

    // ---------- modo enfoque ----------
    private String focusRemainingText() {
        long left = Math.max(0, focusUntil - System.currentTimeMillis());
        long min = left / 60000;
        long sec = (left % 60000) / 1000;
        return "Activo · quedan " + min + ":" + String.format(Locale.US, "%02d", sec);
    }

    private boolean isDistraction(String url) {
        String host = prettyDomain(url).toLowerCase(Locale.US);
        String[] sites = {"youtube.com", "tiktok.com", "instagram.com", "facebook.com",
                "x.com", "twitter.com", "reddit.com", "twitch.tv"};
        for (String site : sites) if (host.endsWith(site)) return true;
        return false;
    }

    private void showFocus() {
        if (focusActive()) {
            confirm("Modo enfoque", focusRemainingText()
                            + "\n\nSesiones completadas o iniciadas: "
                            + prefs.getInt("focus_sessions", 0)
                            + " · Minutos de enfoque: " + prefs.getInt("focus_minutes", 0),
                    "Terminar enfoque", this::stopFocus);
            return;
        }
        String[] names = {"15 minutos", "25 minutos", "45 minutos", "60 minutos"};
        int[] minutes = {15, 25, 45, 60};
        chooseDialog("Modo enfoque: pausa distracciones", names, 1,
                which -> startFocus(minutes[which]));
    }

    private void startFocus(int minutes) {
        focusUntil = System.currentTimeMillis() + minutes * 60000L;
        prefs.edit()
                .putInt("focus_sessions", prefs.getInt("focus_sessions", 0) + 1)
                .putInt("focus_minutes", prefs.getInt("focus_minutes", 0) + minutes)
                .apply();
        hideOverlay();
        toast("Enfoque activado durante " + minutes + " minutos");
        if (focusTicker != null) mainHandler.removeCallbacks(focusTicker);
        focusTicker = new Runnable() {
            @Override public void run() {
                if (focusActive()) {
                    focusBadge.setText(t("Enfoque · ") + t(focusRemainingText().replace("Activo · quedan ", "")));
                    focusBadge.setVisibility(View.VISIBLE);
                    mainHandler.postDelayed(this, 1000);
                } else {
                    focusBadge.setVisibility(View.GONE);
                    toast("Enfoque terminado. Buen trabajo.");
                }
            }
        };
        focusBadge.setOnClickListener(v -> showFocus());
        mainHandler.post(focusTicker);
    }

    private void stopFocus() {
        focusUntil = 0L;
        if (focusTicker != null) mainHandler.removeCallbacks(focusTicker);
        focusBadge.setVisibility(View.GONE);
        toast("Modo enfoque desactivado");
    }

    // ---------- offline y minijuego ----------
    private void showOffline(String failedUrl) {
        LinearLayout shell = overlayShell("Sin conexión",
                isOnline() ? "La página no respondió. Puede ser el sitio o tu red."
                        : "Parece que no tienes internet ahora mismo.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);

        LinearLayout card = settingsCard(content, "Qué puedes hacer");
        addChoiceRow(card, IconView.Kind.RELOAD, "Reintentar cargar",
                failedUrl == null ? "" : prettyDomain(failedUrl), () -> {
                    hideOverlay();
                    Tab t = activeTab();
                    if (t != null) t.web.reload();
                });
        addChoiceRow(card, IconView.Kind.HOME, "Ir al inicio de Prisma",
                "Accesos rápidos y buscador", () -> {
                    hideOverlay();
                    Tab t = activeTab();
                    if (t != null) goHome(t);
                });

        TextView gameTitle = label("Mientras vuelve la conexión, juega a Prisma Runner",
                16, ink(), true);
        gameTitle.setGravity(Gravity.START);
        gameTitle.setPadding(dp(4), dp(20), dp(4), dp(10));
        content.addView(gameTitle);
        PrismaRunnerView game = new PrismaRunnerView(this);
        game.setAccent(theme().accent);
        roundClip(game, 26);
        content.addView(game, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(330)));
    }

    private void showGame() {
        LinearLayout shell = overlayShell("Prisma Runner",
                "Minijuego original sin conexión. Toca para saltar.", true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams contentLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        contentLp.topMargin = dp(14);
        shell.addView(content, contentLp);
        PrismaRunnerView game = new PrismaRunnerView(this);
        game.setAccent(theme().accent);
        roundClip(game, 26);
        content.addView(game, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        TextView hint = label("Esquiva los bloques y recoge los orbes dorados. Tu récord se guarda en el móvil.",
                13, inkSub(), false);
        hint.setPadding(dp(6), dp(14), dp(6), dp(8));
        content.addView(hint);
    }

    // ---------- cuenta, perfil y copia de seguridad ----------
    private String profileInitial() {
        String name = prefs.getString("profile_name", "").trim();
        return name.isEmpty() ? "P" : name.substring(0, 1).toUpperCase(Locale.US);
    }

    private void showAccount() {
        LinearLayout shell = overlayShell("Tu cuenta",
                "Perfil local y copia de seguridad de tus datos.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);

        LinearLayout profile = settingsCard(content, "Perfil en este móvil");
        String name = prefs.getString("profile_name", "").trim();
        addChoiceRow(profile, IconView.Kind.USER, "Tu nombre",
                name.isEmpty() ? "Sin nombre: toca para ponerlo" : name,
                this::editProfileName);
        addChoiceRow(profile, IconView.Kind.PALETTE, "Color de tu avatar",
                "El círculo con tu inicial en el inicio", () ->
                        pickColor("Color de tu avatar",
                                prefs.getInt("profile_color", theme().accent), color -> {
                                    prefs.edit().putInt("profile_color", color).apply();
                                    refreshHome();
                                    showAccount();
                                }));

        LinearLayout backup = settingsCard(content, "Copia de seguridad");
        addChoiceRow(backup, IconView.Kind.DOWNLOAD, "Exportar copia",
                "Favoritos, historial, accesos, lectura y ajustes en un archivo",
                this::exportBackup);
        addChoiceRow(backup, IconView.Kind.FOLDER, "Importar copia",
                "Recupera tus datos desde un archivo de Prisma Glass",
                this::importBackup);

        LinearLayout google = settingsCard(content, "¿Y mi cuenta de Google?");
        TextView note = label("Prisma Glass no puede iniciar sesión con tu cuenta de Google "
                        + "ni traer tu historial de otros navegadores: eso necesita una configuración "
                        + "de desarrollador verificada y no existe una vía pública para leer el historial "
                        + "de Chrome desde otra app. No te vamos a fingir un botón de Google que no sincroniza nada.\n\n"
                        + "Lo que sí funciona hoy: tu perfil local y la copia de seguridad de arriba. "
                        + "Guarda el archivo donde quieras y podrás importarlo en otro móvil con Prisma Glass.",
                14, inkSub(), false);
        note.setGravity(Gravity.START);
        note.setLineSpacing(dp(3), 1.15f);
        note.setPadding(dp(12), dp(8), dp(12), dp(12));
        google.addView(note);
    }

    private void editProfileName() {
        EditText input = new EditText(this);
        input.setHint(t("Tu nombre"));
        input.setText(prefs.getString("profile_name", ""));
        input.setSingleLine(true);
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(22), dp(8), dp(22), 0);
        wrap.addView(input);
        glassDialog()
                .setTitle(t("Tu nombre"))
                .setMessage(t("Se usa en el saludo de la página de inicio. Solo se guarda en tu móvil."))
                .setView(wrap)
                .setPositiveButton(t("Guardar"), (d, w) -> {
                    prefs.edit().putString("profile_name", input.getText().toString().trim()).apply();
                    refreshHome();
                    showAccount();
                })
                .setNegativeButton(t("Cancelar"), null)
                .show();
    }

    private void exportBackup() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "prisma-glass-copia.json");
            startActivityForResult(intent, REQ_EXPORT);
        } catch (Exception e) {
            toast("No se pudo abrir el selector de archivos");
        }
    }

    private void importBackup() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT);
        } catch (Exception e) {
            toast("No se pudo abrir el selector de archivos");
        }
    }

    private JSONObject backupJson() throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "Prisma Glass");
        root.put("version", VERSION);
        root.put("exportedAt", System.currentTimeMillis());
        String[] arrays = {"bookmarks", "history", "shortcuts", "reading_list",
                "recent_searches", "closed_tabs"};
        for (String key : arrays) root.put(key, readArray(key));
        JSONObject settings = new JSONObject();
        Map<String, ?> all = prefs.getAll();
        for (Map.Entry<String, ?> e : all.entrySet()) {
            String k = e.getKey();
            if (k.startsWith("news_cache") || k.startsWith("news_time")
                    || k.equals("tabs") || k.equals("downloads")) continue;
            Object v = e.getValue();
            if (v instanceof String || v instanceof Boolean || v instanceof Integer
                    || v instanceof Long || v instanceof Float) {
                settings.put(k, v);
            }
        }
        root.put("settings", settings);
        return root;
    }

    private void writeBackup(Uri uri) {
        new Thread(() -> {
            boolean ok = false;
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out != null) {
                    out.write(backupJson().toString(2).getBytes("UTF-8"));
                    ok = true;
                }
            } catch (Exception ignored) { }
            final boolean done = ok;
            mainHandler.post(() -> toast(done
                    ? "Copia exportada. Guárdala donde quieras."
                    : "No se pudo exportar la copia"));
        }).start();
    }

    private void readBackup(Uri uri) {
        new Thread(() -> {
            String text = null;
            try (InputStream in = getContentResolver().openInputStream(uri);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                text = sb.toString();
            } catch (Exception ignored) { }
            final String json = text;
            mainHandler.post(() -> {
                if (json == null) {
                    toast("No se pudo leer el archivo");
                    return;
                }
                try {
                    JSONObject root = new JSONObject(json);
                    if (!"Prisma Glass".equals(root.optString("app"))) {
                        toast("Ese archivo no es una copia de Prisma Glass");
                        return;
                    }
                    confirm("Importar copia",
                            "Se sustituirán tus favoritos, historial, accesos, lista de lectura y ajustes por los de la copia.",
                            "Importar", () -> applyBackup(root));
                } catch (Exception e) {
                    toast("El archivo no es una copia válida");
                }
            });
        }).start();
    }

    private void applyBackup(JSONObject root) {
        SharedPreferences.Editor editor = prefs.edit();
        String[] arrays = {"bookmarks", "history", "shortcuts", "reading_list",
                "recent_searches", "closed_tabs"};
        for (String key : arrays) {
            JSONArray arr = root.optJSONArray(key);
            if (arr != null) editor.putString(key, arr.toString());
        }
        editor.putBoolean("shortcuts_init", true);
        JSONObject settings = root.optJSONObject("settings");
        if (settings != null) {
            java.util.Iterator<String> keys = settings.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                Object v = settings.opt(k);
                if (v instanceof Boolean) editor.putBoolean(k, (Boolean) v);
                else if (v instanceof Integer) editor.putInt(k, (Integer) v);
                else if (v instanceof Long) editor.putLong(k, (Long) v);
                else if (v instanceof Double) editor.putFloat(k, ((Double) v).floatValue());
                else if (v instanceof String) editor.putString(k, (String) v);
            }
        }
        editor.apply();
        applyChromeStyle();
        refreshHome();
        toast("Copia importada. Bienvenido de nuevo.");
        showAccount();
    }

    // ---------- personalizar inicio y degradados ----------
    private void showHomePersonalize() {
        LinearLayout shell = overlayShell("Personalizar inicio",
                "Elige qué se ve, en qué orden y con qué colores.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);

        LinearLayout look = settingsCard(content, "Aspecto");
        addChoiceRow(look, IconView.Kind.PALETTE, "Degradado y colores",
                theme().name + " · toca para crear el tuyo", this::showGradientEditor);
        addSwitchRow(look, IconView.Kind.SUN, "Saludo con tu nombre",
                greeting(), prefs.getBoolean("home_greeting", true), checked -> {
                    prefs.edit().putBoolean("home_greeting", checked).apply();
                    refreshHome();
                });
        addChoiceRow(look, IconView.Kind.USER, "Tu nombre y avatar",
                prefs.getString("profile_name", "").trim().isEmpty()
                        ? "Sin nombre" : prefs.getString("profile_name", ""),
                this::showAccount);

        LinearLayout sections = settingsCard(content, "Secciones del inicio");
        List<String> order = sectionOrder();
        for (int i = 0; i < order.size(); i++) {
            final int index = i;
            final String key = order.get(i);
            String title = key;
            for (String[] sec : HOME_SECTIONS) if (sec[0].equals(key)) title = sec[1];
            LinearLayout row = settingRow(sections, IconView.Kind.LIST, title,
                    sectionVisible(key) ? "Visible" : "Oculta");
            IconView up = new IconView(this, IconView.Kind.ARROW_UP);
            up.setIconColor(ink());
            up.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
            up.setClickable(true);
            up.setContentDescription(t("Subir sección"));
            up.setAlpha(index == 0 ? 0.3f : 1f);
            up.setOnClickListener(v -> moveSection(index, -1));
            row.addView(up);
            IconView down = new IconView(this, IconView.Kind.ARROW_DOWN);
            down.setIconColor(ink());
            down.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
            down.setClickable(true);
            down.setContentDescription(t("Bajar sección"));
            down.setAlpha(index == order.size() - 1 ? 0.3f : 1f);
            down.setOnClickListener(v -> moveSection(index, 1));
            row.addView(down);
            Switch sw = new Switch(this);
            sw.setChecked(sectionVisible(key));
            styleSwitch(sw);
            sw.setOnCheckedChangeListener((b, checked) -> {
                prefs.edit().putBoolean("home_sec_" + key, checked).apply();
                refreshHome();
                showHomePersonalize();
            });
            row.addView(sw);
        }

        LinearLayout news = settingsCard(content, "Noticias");
        String topicName = "General";
        for (String[] t : NEWS_TOPICS) if (t[0].equals(newsTopic())) topicName = t[1];
        addChoiceRow(news, IconView.Kind.NEWS, "Tema de noticias", topicName, () -> {
            String[] names = new String[NEWS_TOPICS.length];
            int selected = 0;
            for (int i = 0; i < NEWS_TOPICS.length; i++) {
                names[i] = NEWS_TOPICS[i][1];
                if (NEWS_TOPICS[i][0].equals(newsTopic())) selected = i;
            }
            chooseDialog("Tema de noticias", names, selected, which -> {
                prefs.edit().putString("news_topic", NEWS_TOPICS[which][0]).apply();
                refreshHome();
                showHomePersonalize();
            });
        });
        addChoiceRow(news, IconView.Kind.HOME_GRID, "Editar accesos directos",
                shortcuts().length() + " accesos", this::showShortcutsEditor);
    }

    private void moveSection(int index, int delta) {
        List<String> order = sectionOrder();
        int target = index + delta;
        if (target < 0 || target >= order.size()) return;
        String tmp = order.get(index);
        order.set(index, order.get(target));
        order.set(target, tmp);
        StringBuilder sb = new StringBuilder();
        for (String k : order) {
            if (sb.length() > 0) sb.append(',');
            sb.append(k);
        }
        prefs.edit().putString("home_sections_order", sb.toString()).apply();
        refreshHome();
        showHomePersonalize();
    }

    private void showGradientEditor() {
        LinearLayout shell = overlayShell("Degradado y colores",
                "El fondo del inicio y el tinte del cristal, a tu gusto.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);

        Theme th = theme();
        View preview = new View(this);
        GradientDrawable previewBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, th.base);
        previewBg.setCornerRadius(dp(26));
        preview.setBackground(previewBg);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(110));
        previewLp.topMargin = dp(8);
        content.addView(preview, previewLp);
        TextView previewText = label("Así se ve tu fondo ahora: " + th.name, 13, inkSub(), false);
        previewText.setPadding(dp(4), dp(10), dp(4), 0);
        content.addView(previewText);

        LinearLayout presets = settingsCard(content, "Degradados listos");
        for (Theme preset : THEMES) {
            LinearLayout row = settingRow(presets, IconView.Kind.PALETTE, preset.name,
                    preset.key.equals(prefs.getString("theme", "aurora")) ? "En uso" : null);
            View swatch = new View(this);
            GradientDrawable sw = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT, preset.base);
            sw.setCornerRadius(dp(12));
            swatch.setBackground(sw);
            swatch.setLayoutParams(new LinearLayout.LayoutParams(dp(64), dp(34)));
            row.addView(swatch);
            row.setClickable(true);
            row.setOnClickListener(v -> {
                prefs.edit().putString("theme", preset.key).apply();
                applyChromeStyle();
                refreshHome();
                showGradientEditor();
            });
        }

        LinearLayout custom = settingsCard(content, "Crea el tuyo");
        addChoiceRow(custom, IconView.Kind.PALETTE, "Color inicial",
                hex(prefs.getInt("grad_c1", th.base[0])), () ->
                        pickColor("Color inicial", prefs.getInt("grad_c1", th.base[0]), color -> {
                            prefs.edit().putInt("grad_c1", color)
                                    .putString("theme", "custom").apply();
                            applyChromeStyle();
                            refreshHome();
                            showGradientEditor();
                        }));
        addChoiceRow(custom, IconView.Kind.PALETTE, "Color final",
                hex(prefs.getInt("grad_c2", th.base[2])), () ->
                        pickColor("Color final", prefs.getInt("grad_c2", th.base[2]), color -> {
                            prefs.edit().putInt("grad_c2", color)
                                    .putString("theme", "custom").apply();
                            applyChromeStyle();
                            refreshHome();
                            showGradientEditor();
                        }));
        addChoiceRow(custom, IconView.Kind.SPARKLE, "Color de acento",
                hex(prefs.getInt("grad_accent", th.accent)), () ->
                        pickColor("Color de acento", prefs.getInt("grad_accent", th.accent), color -> {
                            prefs.edit().putInt("grad_accent", color)
                                    .putString("theme", "custom").apply();
                            applyChromeStyle();
                            refreshHome();
                            showGradientEditor();
                        }));
    }

    private void pickColor(String title, int current,
                           java.util.function.IntConsumer onPick) {
        int[] palette = {
                Color.rgb(11, 16, 38), Color.rgb(23, 58, 94), Color.rgb(14, 116, 144),
                Color.rgb(15, 118, 110), Color.rgb(22, 163, 74), Color.rgb(101, 163, 13),
                Color.rgb(202, 138, 4), Color.rgb(234, 88, 12), Color.rgb(220, 38, 38),
                Color.rgb(190, 24, 93), Color.rgb(147, 51, 234), Color.rgb(91, 42, 134),
                Color.rgb(37, 99, 235), Color.rgb(56, 189, 248), Color.rgb(45, 212, 191),
                Color.rgb(244, 114, 182), Color.rgb(251, 146, 60), Color.rgb(250, 204, 21),
                Color.rgb(24, 24, 27), Color.rgb(63, 63, 70), Color.rgb(113, 113, 122),
                Color.rgb(120, 53, 15), Color.rgb(134, 239, 172), Color.rgb(147, 197, 253),
        };
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(6);
        grid.setPadding(dp(18), dp(14), dp(18), dp(6));
        AlertDialog dialog = glassDialog()
                .setTitle(title)
                .setView(grid)
                .setNegativeButton(t("Cancelar"), null)
                .create();
        for (int color : palette) {
            View swatch = new View(this);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(color);
            bg.setShape(GradientDrawable.OVAL);
            if (color == current) bg.setStroke(dp(3), ink());
            swatch.setBackground(bg);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = dp(46);
            lp.height = dp(46);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            swatch.setLayoutParams(lp);
            swatch.setClickable(true);
            swatch.setContentDescription(hex(color));
            swatch.setOnClickListener(v -> {
                dialog.dismiss();
                onPick.accept(color);
            });
            grid.addView(swatch);
        }
        dialog.show();
    }

    // ---------- accesos directos ----------
    private void showShortcutsEditor() {
        LinearLayout shell = overlayShell("Accesos directos",
                "Toca uno para editarlo. También puedes mantenerlo pulsado en el inicio.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);
        LinearLayout card = settingsCard(content, "Tus accesos");
        JSONArray arr = shortcuts();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final int index = i;
            addChoiceRow(card, IconView.Kind.LINK, o.optString("name", "Web"),
                    prettyDomain(o.optString("url")), () -> editShortcut(index));
        }
        addChoiceRow(card, IconView.Kind.PLUS, "Añadir acceso directo", null,
                () -> editShortcut(-1));
    }

    private void editShortcut(int index) {
        JSONArray arr = shortcuts();
        JSONObject existing = index >= 0 ? arr.optJSONObject(index) : null;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(22), dp(10), dp(22), 0);
        EditText nameInput = new EditText(this);
        nameInput.setHint(t("Nombre, por ejemplo: YouTube"));
        nameInput.setSingleLine(true);
        if (existing != null) nameInput.setText(existing.optString("name"));
        form.addView(nameInput);
        EditText urlInput = new EditText(this);
        urlInput.setHint(t("Dirección, por ejemplo: youtube.com"));
        urlInput.setSingleLine(true);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        if (existing != null) urlInput.setText(existing.optString("url"));
        form.addView(urlInput);
        AlertDialog.Builder builder = glassDialog()
                .setTitle(index >= 0 ? "Editar acceso" : "Nuevo acceso directo")
                .setView(form)
                .setPositiveButton(t("Guardar"), (d, w) -> {
                    String name = nameInput.getText().toString().trim();
                    String url = urlInput.getText().toString().trim();
                    if (name.isEmpty() || url.isEmpty()) {
                        toast("Pon un nombre y una dirección");
                        return;
                    }
                    if (!url.toLowerCase(Locale.US).startsWith("http")) url = "https://" + url;
                    String[] colors = {"#38BDF8", "#E62117", "#2E9E6B", "#F59E0B",
                            "#9333EA", "#EC4899", "#0F9D8F", "#2563EB"};
                    JSONObject o = new JSONObject();
                    try {
                        o.put("name", name);
                        o.put("url", url);
                        o.put("color", existing != null
                                ? existing.optString("color", colors[0])
                                : colors[arr.length() % colors.length]);
                    } catch (Exception ignored) { }
                    if (index >= 0) {
                        try { arr.put(index, o); } catch (Exception ignored) { }
                    } else {
                        arr.put(o);
                    }
                    saveShortcuts(arr);
                    refreshHome();
                    toast("Acceso guardado");
                })
                .setNegativeButton(t("Cancelar"), null);
        if (index >= 0) {
            builder.setNeutralButton(t("Eliminar"), (d, w) -> {
                JSONArray out = new JSONArray();
                for (int i = 0; i < arr.length(); i++) if (i != index) out.put(arr.opt(i));
                saveShortcuts(out);
                refreshHome();
                toast("Acceso eliminado");
            });
        }
        builder.show();
    }

    // ---------- lista de lectura ----------
    private void saveToReadingList() {
        Tab t = activeTab();
        if (t == null || t.isHome) {
            toast("Abre una página para guardarla en la lista de lectura");
            return;
        }
        JSONArray arr = readArray("reading_list");
        JSONArray out = new JSONArray();
        JSONObject o = new JSONObject();
        try {
            o.put("title", t.title);
            o.put("url", t.url);
            o.put("time", System.currentTimeMillis());
        } catch (Exception ignored) { }
        out.put(o);
        for (int i = 0; i < arr.length() && out.length() < 100; i++) {
            JSONObject item = arr.optJSONObject(i);
            if (item != null && !t.url.equals(item.optString("url"))) out.put(item);
        }
        prefs.edit().putString("reading_list", out.toString()).apply();
        toast("Guardado en tu lista de lectura");
    }

    private void showReadingList() {
        LinearLayout shell = overlayShell("Lista de lectura",
                "Artículos y páginas para leer con calma.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, dp(24));
        scroll.addView(list);
        JSONArray arr = readArray("reading_list");
        if (arr.length() == 0) {
            TextView empty = label("Todavía no has guardado nada.\n"
                    + "En el menú de cualquier página, toca «Guardar en lista de lectura».",
                    16, inkSub(), false);
            empty.setPadding(dp(8), dp(42), dp(8), 0);
            list.addView(empty);
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final int index = i;
            final String url = o.optString("url");
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(10), dp(12));
            row.setBackground(ripple(solidDrawable(solidRowFill(), 24), 24));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(9);
            row.setLayoutParams(lp);
            row.setClickable(true);
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView t = label(o.optString("title", url), 16, ink(), true);
            t.setGravity(Gravity.START);
            t.setMaxLines(2);
            texts.addView(t);
            TextView d = label(prettyDomain(url), 12, inkSub(), false);
            d.setGravity(Gravity.START);
            texts.addView(d);
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            IconView delete = new IconView(this, IconView.Kind.CLOSE);
            delete.setIconColor(ink());
            delete.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
            delete.setClickable(true);
            delete.setContentDescription(t("Quitar de la lista"));
            delete.setOnClickListener(v -> {
                JSONArray current = readArray("reading_list");
                JSONArray out = new JSONArray();
                for (int j = 0; j < current.length(); j++) if (j != index) out.put(current.opt(j));
                prefs.edit().putString("reading_list", out.toString()).apply();
                refreshHome();
                showReadingList();
            });
            row.addView(delete);
            row.setOnClickListener(v -> openInNewTab(url, true));
            list.addView(row);
        }
    }

    // ---------- ajustes por sitio e información ----------
    private String siteKey(String host, String what) { return "site_" + what + "_" + host; }

    private void showSiteInfo() {
        Tab t = activeTab();
        if (t == null || t.isHome) {
            toast("Estás en la página de inicio de Prisma Glass");
            return;
        }
        boolean secure = t.url.startsWith("https://");
        glassDialog()
                .setTitle(prettyDomain(t.url))
                .setMessage((secure
                        ? "Conexión cifrada (HTTPS). Lo que envías a este sitio viaja protegido."
                        : "Conexión no cifrada (HTTP). No introduzcas contraseñas ni datos sensibles aquí.")
                        + "\n\nAnuncios bloqueados en esta pestaña: " + t.blockedAds
                        + "\nDirección completa:\n" + t.url)
                .setPositiveButton(t("Ajustes de este sitio"), (d, w) -> showSiteSettings())
                .setNegativeButton(t("Cerrar"), null)
                .show();
    }

    private void showSiteSettings() {
        Tab t = activeTab();
        if (t == null || t.isHome) {
            toast("Abre una web para ver sus ajustes");
            hideOverlay();
            return;
        }
        final String host = prettyDomain(t.url);
        LinearLayout shell = overlayShell("Ajustes de este sitio", host, true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);

        LinearLayout card = settingsCard(content, "Solo para " + host);
        addSwitchRow(card, IconView.Kind.DESKTOP, "Versión de escritorio",
                "Pide la web como en un ordenador",
                prefs.getBoolean(siteKey(host, "desktop"), desktopMode()), checked -> {
                    prefs.edit().putBoolean(siteKey(host, "desktop"), checked).apply();
                    applyWebSettings(t.web, t.privateMode);
                    t.web.reload();
                });
        addSwitchRow(card, IconView.Kind.SHIELD, "Permitir anuncios aquí",
                "Si el sitio deja de funcionar con el bloqueador",
                adAllowlist().contains(host), checked -> {
                    Set<String> set = adAllowlist();
                    if (checked) set.add(host); else set.remove(host);
                    prefs.edit().putStringSet("ad_allowlist", set).apply();
                    t.web.reload();
                });
        addSwitchRow(card, IconView.Kind.WINDOW, "JavaScript activado",
                "Desactívalo solo si el sitio se porta mal; algunas webs lo necesitan",
                prefs.getBoolean(siteKey(host, "js"), true), checked -> {
                    prefs.edit().putBoolean(siteKey(host, "js"), checked).apply();
                    applyWebSettings(t.web, t.privateMode);
                    t.web.reload();
                });
        int siteZoom = prefs.getInt(siteKey(host, "zoom"), textZoom());
        addSliderRow(card, IconView.Kind.TEXT, "Tamaño de texto aquí",
                siteZoom - 70, 90, siteZoom + " %",
                value -> (value + 70) + " %", value -> {
                    prefs.edit().putInt(siteKey(host, "zoom"), value + 70).apply();
                    t.web.getSettings().setTextZoom(value + 70);
                }, null);
        addChoiceRow(card, IconView.Kind.TRASH, "Borrar cookies de este sitio",
                "Cierra tu sesión solo aquí", () -> {
                    CookieManager cm = CookieManager.getInstance();
                    String cookie = cm.getCookie(t.url);
                    if (cookie != null) {
                        for (String part : cookie.split(";")) {
                            String name = part.trim().split("=")[0];
                            cm.setCookie(t.url, name + "=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/");
                            cm.setCookie("https://" + host, name + "=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/");
                        }
                        cm.flush();
                    }
                    toast("Cookies de " + host + " borradas");
                    t.web.reload();
                });
        addChoiceRow(card, IconView.Kind.INFO, "Información de conexión",
                t.url.startsWith("https://") ? "HTTPS cifrado" : "HTTP sin cifrar",
                this::showSiteInfo);
    }

    private void showPrivacyReport() {
        LinearLayout shell = overlayShell("Informe de privacidad",
                "Lo que Prisma ha bloqueado por ti, sin enviar nada fuera.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);
        Tab t = activeTab();
        LinearLayout stats = settingsCard(content, "Bloqueos");
        settingRow(stats, IconView.Kind.SHIELD, "Anuncios y rastreadores bloqueados",
                prefs.getInt("ads_blocked_total", 0) + " en total");
        settingRow(stats, IconView.Kind.GLOBE, "En la pestaña actual",
                (t == null ? 0 : t.blockedAds) + " bloqueados");
        settingRow(stats, IconView.Kind.EYE, "Modo estricto",
                adBlockStrict() ? "Activado: también rastreadores" : "Desactivado");
        LinearLayout control = settingsCard(content, "Control rápido");
        addChoiceRow(control, IconView.Kind.SHIELD, "Bloqueador de anuncios",
                adBlockEnabled() ? "Activado" : "Desactivado", this::showAdBlock);
        addChoiceRow(control, IconView.Kind.PRIVATE, "Nueva pestaña privada",
                "Sin historial ni restauración", () -> openInNewTab(HOME_URL, true, true));
        addChoiceRow(control, IconView.Kind.TRASH, "Borrar todo ahora",
                "Historial, cookies y caché de una vez",
                () -> confirm("Borrar todo ahora",
                        "Se borrarán el historial, las cookies y la caché. Los favoritos y la lista de lectura se conservan.",
                        "Borrar todo", () -> {
                            prefs.edit().remove("history").remove("recent_searches").apply();
                            clearBrowsingData();
                            refreshHome();
                        }));
        addChoiceRow(control, IconView.Kind.INFO, "Privacidad y permisos",
                "Qué guarda Prisma y qué no", this::showPrivacy);
    }

    private void printPage() {
        Tab t = activeTab();
        if (t == null || t.isHome) {
            toast("Abre una página para imprimirla o guardarla en PDF");
            return;
        }
        try {
            PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
            PrintDocumentAdapter adapter = t.web.createPrintDocumentAdapter(t.title);
            pm.print(t.title, adapter, new PrintAttributes.Builder().build());
            hideOverlay();
        } catch (Exception e) {
            toast("No se pudo abrir la impresión en este móvil");
        }
    }

    private void saveScreenshot() {
        Tab t = activeTab();
        if (t == null || t.isHome) {
            toast("Abre una página para capturar su pantalla");
            return;
        }
        try {
            WebView web = t.web;
            if (web.getWidth() <= 0 || web.getHeight() <= 0) return;
            int[] loc = new int[2];
            web.getLocationInWindow(loc);
            Rect src = new Rect(loc[0], loc[1], loc[0] + web.getWidth(),
                    loc[1] + web.getHeight());
            Bitmap bmp = Bitmap.createBitmap(src.width(), src.height(),
                    Bitmap.Config.ARGB_8888);
            PixelCopy.request(getWindow(), src, bmp, result -> {
                if (result != PixelCopy.SUCCESS) {
                    toast("No se pudo guardar la captura");
                    bmp.recycle();
                    return;
                }
                saveScreenshotBitmap(bmp);
            }, mainHandler);
            return;
        } catch (Throwable e) {
            toast("No se pudo guardar la captura");
        }
    }

    private void saveScreenshotBitmap(Bitmap bmp) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME,
                        "prisma-" + System.currentTimeMillis() + ".png");
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Prisma Glass");
                Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                    }
                    toast("Captura guardada en tu galería");
                    hideOverlay();
                    return;
                }
            }
            toast("Guardar capturas necesita Android 10 o superior");
        } catch (Exception e) {
            toast("No se pudo guardar la captura");
        }
    }

    private void showPasswordGenerator() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%&*?";
        java.security.SecureRandom random = new java.security.SecureRandom();
        StringBuilder pwd = new StringBuilder();
        for (int i = 0; i < 18; i++) pwd.append(chars.charAt(random.nextInt(chars.length())));
        glassDialog()
                .setTitle(t("Contraseña segura"))
                .setMessage(pwd.toString() + "\n\nGenerada en tu móvil, no se guarda en ningún sitio. "
                        + "Cópiala y guárdala en tu gestor de contraseñas.")
                .setPositiveButton(t("Copiar"), (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Contraseña", pwd.toString()));
                    toast("Contraseña copiada");
                })
                .setNeutralButton(t("Otra"), (d, w) -> showPasswordGenerator())
                .setNegativeButton(t("Cerrar"), null)
                .show();
    }

    private void showHistoryQuick() {
        showList(false);
    }


    // ---------- bienvenida y privacidad ----------
    private void showOnboarding(int page) {
        String[][] pages = {
                {"Bienvenido a Prisma Glass",
                        "Tu navegador de cristal líquido. Elige idioma y tema para empezar; puedes cambiarlos cuando quieras en Ajustes."},
                {"Cristal líquido de verdad",
                        "Botón de atrás, píldora con el dominio y contador de pestañas, en cristal oscuro con brillo de agua. Al bajar por una página la barra se minimiza para no tapar nada, y puedes desactivar el cristal en Ajustes."},
                {"Inicio tuyo, noticias y extensiones",
                        "Buscador con sugerencias en vivo, accesos editables, noticias por temas y secciones que ordenas tú. Y un catálogo de extensiones propias: modo oscuro, lector, enfoque, contraseñas y más."},
                {"Modo Prisma",
                        "Convierte cualquier página en una tarjeta compartible con miniatura, QR y acciones rápidas. Y si te quedas sin conexión, Prisma Runner te espera."}
        };
        if (page >= pages.length) {
            prefs.edit().putBoolean("onboarded_v3", true).putBoolean("onboarded_v4", true).apply();
            hideOverlay();
            return;
        }
        overlay.removeAllViews();
        overlay.setVisibility(View.VISIBLE);
        FrameLayout dim = new FrameLayout(this);
        dim.setBackgroundColor(Color.argb(150, 2, 6, 23));
        overlay.addView(dim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(24), dp(26), dp(24), dp(20));
        card.setBackground(solidDrawable(solidFill(), 34));
        card.setElevation(dp(28));
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.gravity = Gravity.BOTTOM;
        cardLp.setMargins(dp(16), 0, dp(16), dp(96));
        overlay.addView(card, cardLp);

        IconView icon = new IconView(this,
                page == 0 ? IconView.Kind.SPARKLE
                        : page == 1 ? IconView.Kind.SPARKLE
                        : page == 2 ? IconView.Kind.SHIELD : IconView.Kind.QR);
        icon.setFilled(true, solidRowFill());
        icon.setIconColor(Color.WHITE);
        icon.setBackground(solidDrawable(solidRowFill(), 20));
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(60), dp(60)));
        card.addView(icon);
        TextView titleView = label(pages[page][0], 24, ink(), true);
        titleView.setGravity(Gravity.START);
        titleView.setPadding(0, dp(16), 0, 0);
        card.addView(titleView);
        TextView body = label(pages[page][1], 15, inkSub(), false);
        body.setGravity(Gravity.START);
        body.setLineSpacing(dp(4), 1.15f);
        body.setPadding(0, dp(10), 0, dp(18));
        card.addView(body);
        if (page == 0) {
            LinearLayout langRow = new LinearLayout(this);
            langRow.setOrientation(LinearLayout.HORIZONTAL);
            langRow.setGravity(Gravity.CENTER);
            String[][] langs = {{"es", "Español"}, {"en", "English"}};
            for (String[] lg : langs) {
                boolean sel = lg[0].equals(lang());
                TextView chip = label(lg[1], 16, Color.WHITE, true);
                chip.setPadding(dp(22), dp(11), dp(22), dp(11));
                chip.setBackground(ripple(vivid(sel ? tA() : deep(tC(), 0.35f),
                        sel ? tB() : deep(tC(), 0.45f), 22, sel ? 255 : 210), 22));
                LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                chipLp.setMargins(dp(5), 0, dp(5), dp(14));
                chip.setLayoutParams(chipLp);
                chip.setClickable(true);
                final String code = lg[0];
                chip.setOnClickListener(v -> {
                    prefs.edit().putString("lang", code).apply();
                    applyChromeStyle();
                    showOnboarding(0);
                });
                langRow.addView(chip);
            }
            card.addView(langRow);
            LinearLayout themeRow = new LinearLayout(this);
            themeRow.setOrientation(LinearLayout.HORIZONTAL);
            themeRow.setGravity(Gravity.CENTER);
            for (Theme th : THEMES) {
                View circle = new View(this);
                GradientDrawable cg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{th.orbs[0], th.orbs[1], th.orbs[2]});
                cg.setShape(GradientDrawable.OVAL);
                boolean sel = th.key.equals(theme().key);
                cg.setStroke(dp(sel ? 3 : 1), Color.argb(sel ? 255 : 150, 255, 255, 255));
                circle.setBackground(cg);
                LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(dp(42), dp(42));
                cLp.setMargins(dp(4), dp(6), dp(4), dp(16));
                circle.setLayoutParams(cLp);
                circle.setClickable(true);
                circle.setContentDescription(t("Tema") + " " + t(th.name));
                final Theme fth = th;
                circle.setOnClickListener(v -> {
                    prefs.edit().putString("theme", fth.key).apply();
                    applyChromeStyle();
                    refreshHome();
                    showOnboarding(0);
                });
                themeRow.addView(circle);
            }
            card.addView(themeRow);
        }

        LinearLayout dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < pages.length; i++) {
            View dot = new View(this);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(i == page ? theme().accent : Color.argb(70, 100, 116, 139));
            bg.setCornerRadius(dp(4));
            dot.setBackground(bg);
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(
                    dp(i == page ? 22 : 8), dp(8));
            dotLp.setMargins(dp(3), 0, dp(3), 0);
            dots.addView(dot, dotLp);
        }
        card.addView(dots);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams buttonsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsLp.topMargin = dp(18);
        card.addView(buttons, buttonsLp);
        TextView skip = label("Saltar", 15, inkSub(), true);
        skip.setPadding(dp(16), dp(12), dp(16), dp(12));
        skip.setClickable(true);
        skip.setOnClickListener(v -> {
            prefs.edit().putBoolean("onboarded_v3", true).putBoolean("onboarded_v4", true).apply();
            hideOverlay();
        });
        buttons.addView(skip);
        View spacer = new View(this);
        buttons.addView(spacer, new LinearLayout.LayoutParams(0, dp(1), 1f));
        TextView next = label(page == pages.length - 1 ? "Empezar" : "Siguiente",
                16, Color.WHITE, true);
        next.setPadding(dp(24), dp(13), dp(24), dp(13));
        GradientDrawable nextBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{blend(theme().accent, Color.BLACK, 0.30f), blend(theme().orbs[1], Color.BLACK, 0.30f)});
        nextBg.setCornerRadius(dp(24));
        next.setBackground(ripple(nextBg, 24));
        next.setClickable(true);
        next.setOnClickListener(v -> showOnboarding(page + 1));
        buttons.addView(next);
        animateIn(card, 50);
    }

    private void showPrivacy() {
        LinearLayout shell = overlayShell("Privacidad",
                "En lenguaje claro, sin letra pequeña escondida.", true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(14);
        shell.addView(scroll, scrollLp);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);
        String[][] rows = {
                {"Tus datos viven en tu móvil",
                        "Favoritos, historial, pestañas, ajustes, descargas registradas y récord del juego se guardan solo en este dispositivo. Prisma no tiene servidores propios ni rastreadores."},
                {"Permisos mínimos",
                        "Solo internet y estado de red, para cargar páginas y saber si hay conexión. La cámara, el micrófono y la ubicación web se deniegan por diseño."},
                {"Pestañas privadas",
                        "No guardan historial, no se restauran al reabrir y limpian su caché al cerrarse. WebView comparte parte del almacenamiento de cookies del sistema, así que no es un anonimato total."},
                {"Bloqueador de anuncios",
                        "Funciona con una lista interna de dominios. Tu navegación no se envía a ningún servicio para decidir qué bloquear."},
                {"Servicios que tú eliges",
                        "El buscador, el traductor y el generador QR son servicios web de terceros: reciben solo lo necesario para esa acción, como tu búsqueda o la dirección de la página del QR."},
                {"Sugerencias y noticias",
                        "Al escribir en el buscador, lo que tecleas se envía al servicio de sugerencias para mostrarte ideas en vivo, igual que en otros navegadores. Las noticias se descargan de fuentes RSS públicas; nadie recibe tu historial."},
                {"Tu cuenta y tu copia",
                        "Tu perfil es local. La copia de seguridad es un archivo tuyo: Prisma no lo sube a ningún servidor."},
                {"Borrarlo todo",
                        "En Ajustes puedes borrar historial, favoritos y datos de navegación cuando quieras."}
        };
        for (String[] row : rows) {
            LinearLayout card = settingsCard(content, row[0]);
            TextView body = label(row[1], 14, inkSub(), false);
            body.setGravity(Gravity.START);
            body.setLineSpacing(dp(3), 1.15f);
            body.setPadding(dp(12), dp(8), dp(12), dp(12));
            card.addView(body);
        }
    }

}
