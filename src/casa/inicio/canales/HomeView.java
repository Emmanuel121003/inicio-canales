package casa.inicio.canales;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.provider.Settings;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Todo el inicio en una vista: páginas de 4x3 canales que se deslizan a los lados y una barra curva con Play Store,
 * cuenta, reloj y ajustes. Primero van las páginas del inicio y después las del resto de apps instaladas.
 * Medidas sobre 1920x1080.
 */
final class HomeView extends View {
    static final int TILE_W = 326, TILE_H = 180;
    private static final int COLS = 4, ROWS = 3, PER_PAGE = COLS * ROWS, BLUE = 0xFF35AEE2;
    private static final int B_STORE = 0, B_ACCOUNT = 1, B_SETTINGS = 2;
    private static final float[][] BUTTONS = {{163, 968, 84}, {334, 980, 50}, {1757, 968, 84}};

    private final HomeActivity home;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stripes = new Paint();
    private final Path panel = new Path(), edge = new Path();
    private final Matrix m = new Matrix();
    private final RectF r = new RectF();
    private final Shader panelShade = new LinearGradient(0, 858, 0, 1080, 0xFFE2E5E8, 0xFFC6CACF, Shader.TileMode.CLAMP);
    private final Shader discShade = new LinearGradient(0, 880, 0, 1060, 0xFFFFFFFF, 0xFFE4E7EA, Shader.TileMode.CLAMP);

    private List<App> all = new ArrayList<>(), chosen = new ArrayList<>();   // Instaladas y puestas en el inicio.
    private final List<App> slots = new ArrayList<>();   // Un hueco por casilla; null si está vacía.
    private int homePages = 1;
    private Bitmap store, photo;
    private boolean loaded, onBar;
    private int sel, prevSel = -1, bar = B_STORE, page;
    private float focusT = 1, scroll;   // scroll: página que se ve, con decimales mientras se desliza.
    private ValueAnimator slide;
    private App moving;
    private int[] menu;   // Textos de las opciones, que también dicen cuál es cada una.
    private int menuSel;
    private App menuApp;

    private boolean okDown, longDone;
    private final Runnable longPress = () -> { longDone = true; openMenu(); };

    HomeView(HomeActivity a) {
        super(a);
        home = a;
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDefaultFocusHighlightEnabled(false);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        Bitmap b = Bitmap.createBitmap(1, 4, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < 4; y++) b.setPixel(0, y, y < 2 ? 0xFFF3F5F7 : 0xFFE9ECEF);
        stripes.setShader(new BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        curve(edge);
        curve(panel);
        panel.lineTo(1920, 1080);
        panel.lineTo(0, 1080);
        panel.close();
    }

    private static void curve(Path q) {
        q.moveTo(-10, 858);
        q.lineTo(400, 858);
        q.cubicTo(520, 858, 490, 984, 625, 984);
        q.lineTo(1295, 984);
        q.cubicTo(1430, 984, 1400, 858, 1520, 858);
        q.lineTo(1930, 858);
    }

    float scale() { return getResources().getDisplayMetrics().widthPixels / 1920f; }

    // ---- Estado -------------------------------------------------------------------------------------------

    void setApps(List<App> list, Bitmap storeIcon) {
        all = list;
        store = storeIcon;
        loaded = true;
        moving = null;
        menu = null;
        refresh();
    }

    void setPhoto(Bitmap b) { photo = b; invalidate(); }

    /** Botón Inicio: cierra lo que haya y vuelve al primer canal. */
    void goHome() {
        cancelPress();
        moving = null;
        menu = null;
        onBar = false;
        sel = 0;
        refresh();
    }

    private void refresh() {
        chosen = App.home(home, all);
        fill();
        sel = Math.max(0, Math.min(sel, slots.size() - 1));
        if (app(sel) == null) {
            int near = nearest(sel / PER_PAGE, sel);
            if (near >= 0) sel = near; else onBar = true;
        }
        stopSlide();
        page = sel / PER_PAGE;
        scroll = page;
        focusT = 1;
        invalidate();
    }

    /** Reparte las apps: las del inicio y, en página aparte, las demás instaladas. */
    private void fill() {
        slots.clear();
        slots.addAll(chosen);
        pad();
        homePages = slots.size() / PER_PAGE;
        for (App a : all) if (!chosen.contains(a)) slots.add(a);
        pad();
    }

    private void pad() { while (slots.isEmpty() || slots.size() % PER_PAGE != 0) slots.add(null); }

    private App app(int i) { return i < 0 || i >= slots.size() ? null : slots.get(i); }

    private int pages() { return Math.max(1, slots.size() / PER_PAGE); }

    /** El canal ocupado de esa página más cercano a la casilla, o -1. */
    private int nearest(int pg, int slot) {
        int best = -1, dist = 99, col = slot % PER_PAGE % COLS, row = slot % PER_PAGE / COLS;
        for (int i = 0; i < PER_PAGE; i++) {
            int d = Math.abs(i % COLS - col) + 5 * Math.abs(i / COLS - row);
            if (app(pg * PER_PAGE + i) != null && d < dist) { dist = d; best = pg * PER_PAGE + i; }
        }
        return best;
    }

    private void focus(int i) {
        if (app(i) == null || (i == sel && !onBar)) return;
        prevSel = onBar ? -1 : sel;
        onBar = false;
        sel = i;
        if (sel / PER_PAGE != page) slideTo(sel / PER_PAGE);
        animateFocus();
        announceForAccessibility(slots.get(sel).label);
    }

    private void focusBar(int b) {
        prevSel = -1;
        onBar = true;
        bar = b;
        announceForAccessibility(barName(b));
        animateFocus();
    }

    /** Cambia de página y deja marcado el canal que toque; col es la columna por la que se entra. */
    private void turn(int pg, int row, int col) {
        if (pg < 0 || pg >= pages()) return;
        int to = nearest(pg, row * COLS + col);
        if (to >= 0) { focus(to); return; }
        sel = pg * PER_PAGE;   // Página sin canales: el foco baja a la barra.
        slideTo(pg);
        focusBar(bar);
    }

    private String barName(int b) {
        return home.getString(b == B_STORE ? R.string.store : b == B_ACCOUNT ? R.string.account : R.string.settings);
    }

    private void animateFocus() {
        ValueAnimator v = ValueAnimator.ofFloat(0, 1).setDuration(130);
        v.setInterpolator(new DecelerateInterpolator());
        final int key = sel;
        focusT = 0;
        v.addUpdateListener(a -> {
            if (key == sel) focusT = (float) a.getAnimatedValue();
            invalidate();
        });
        v.start();
        invalidate();
    }

    private void stopSlide() { if (slide != null) slide.cancel(); slide = null; }

    /** Desliza desde donde esté la pantalla, también a medio arrastre. */
    private void slideTo(int pg) {
        stopSlide();
        page = pg;
        slide = ValueAnimator.ofFloat(scroll, pg).setDuration(280);
        slide.setInterpolator(new DecelerateInterpolator());
        slide.addUpdateListener(a -> { scroll = (float) a.getAnimatedValue(); invalidate(); });
        slide.start();
    }

    // ---- Mando, ratón y táctil ----------------------------------------------------------------------------

    private static boolean isOk(int k) {
        return k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER
                || k == KeyEvent.KEYCODE_BUTTON_A;
    }

    private void cancelPress() { okDown = false; removeCallbacks(longPress); }

    @Override public boolean onKeyDown(int k, KeyEvent e) {
        if (isOk(k)) {
            if (e.getRepeatCount() == 0) {
                okDown = true;
                longDone = false;
                if (menu == null && moving == null) postDelayed(longPress, 600);
            }
            else if (e.isLongPress() && okDown && !longDone && menu == null && moving == null) {
                removeCallbacks(longPress);
                longPress.run();
            }
            return true;
        }
        if (k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_ESCAPE) {
            if (e.getRepeatCount() == 0) back();
            return true;
        }
        if (k == KeyEvent.KEYCODE_MENU) {
            if (menu != null) menu = null; else if (moving == null) openMenu();
            invalidate();
            return true;
        }
        int dx = k == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : k == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : 0;
        int dy = k == KeyEvent.KEYCODE_DPAD_UP ? -1 : k == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : 0;
        if (dx == 0 && dy == 0) return super.onKeyDown(k, e);
        cancelPress();
        if (menu != null) {
            menuSel = Math.max(0, Math.min(menu.length - 1, menuSel + dy));
            invalidate();
        } else if (moving != null) {
            shift(dx + dy * COLS);
        } else if (onBar) {
            if (dy < 0) focus(nearest(page, app(sel) != null ? sel : (bar == B_SETTINGS ? PER_PAGE - 1 : PER_PAGE - COLS)));
            else if (dx != 0) focusBar(Math.max(0, Math.min(2, bar + dx)));
        } else {
            step(dx, dy);
        }
        return true;
    }

    @Override public boolean onKeyUp(int k, KeyEvent e) {
        if (!isOk(k)) return super.onKeyUp(k, e);
        boolean click = okDown && !longDone;
        cancelPress();
        if (click) click();
        return true;
    }

    private void step(int dx, int dy) {
        int slot = sel % PER_PAGE, col = slot % COLS, row = slot / COLS;
        if (dx > 0) {
            if (col < COLS - 1 && app(sel + 1) != null) focus(sel + 1);
            else turn(page + 1, row, 0);
        } else if (dx < 0) {
            if (col > 0) focus(sel - 1);
            else turn(page - 1, row, COLS - 1);
        } else if (dy < 0) {
            if (row > 0) focus(sel - COLS);
        } else {
            int below = row < ROWS - 1 ? nearest(page, slot + COLS) : -1;
            if (below > sel && below % PER_PAGE / COLS > row) focus(below);
            else focusBar(col < 2 ? B_STORE : B_SETTINGS);
        }
    }

    /** Mueve el canal que se lleva en la mano, solo entre los del inicio. */
    private void shift(int by) {
        int to = sel + by;
        if (to < 0 || to >= chosen.size()) return;
        chosen.add(to, chosen.remove(sel));
        fill();
        prevSel = -1;
        sel = to;
        if (sel / PER_PAGE != page) slideTo(sel / PER_PAGE);
        invalidate();
    }

    private void back() {
        cancelPress();
        if (menu != null) menu = null;
        else if (moving != null) { moving = null; refresh(); }
        else if (page > 0) turn(0, 0, 0);
        invalidate();
    }

    private void click() {
        if (menu != null) { choose(); return; }
        if (moving != null) { App.saveOrder(home, chosen); moving = null; invalidate(); return; }
        if (!onBar) { if (app(sel) != null) home.open(app(sel)); }
        else if (bar == B_STORE) home.openStore();
        else if (bar == B_ACCOUNT) home.openAccounts();
        else home.open(Settings.ACTION_SETTINGS);
    }

    private void openMenu() {
        menuSel = 0;
        if (onBar) {
            if (bar == B_STORE) return;
            menuApp = null;
            if (bar == B_SETTINGS) menu = new int[] {R.string.settings, R.string.network, R.string.original, R.string.uninstall};
            else menu = photo == null ? new int[] {R.string.accounts, R.string.pick}
                    : new int[] {R.string.accounts, R.string.pick, R.string.no_photo};
        } else {
            menuApp = app(sel);
            if (menuApp == null) return;
            menu = page < homePages ? new int[] {R.string.open, R.string.move, R.string.remove, R.string.info}
                    : new int[] {R.string.open, R.string.add, R.string.info};
        }
        invalidate();
    }

    private void choose() {
        int what = menu[menuSel];
        menu = null;
        switch (what) {
            case R.string.open: home.open(menuApp); break;
            case R.string.move: moving = menuApp; break;
            case R.string.remove: App.setHidden(home, menuApp.pkg, true); refresh(); break;
            case R.string.add: App.setHidden(home, menuApp.pkg, false); refresh(); break;
            case R.string.info: home.info(menuApp); break;
            case R.string.settings: home.open(Settings.ACTION_SETTINGS); break;
            case R.string.network: home.open(Settings.ACTION_WIFI_SETTINGS); break;
            case R.string.accounts: home.openAccounts(); break;
            case R.string.pick: home.pickPhoto(); break;
            case R.string.no_photo: home.removePhoto(); break;
            case R.string.original: home.openOriginal(); break;
            case R.string.uninstall: home.uninstall(); break;
            default: break;
        }
        invalidate();
    }

    /** Lo que hay bajo el puntero: 0..11 canal, 100+ botón, 200/201 flechas, 300+ opción del menú, -1 nada. */
    private int hit(float px, float py) {
        float s = getWidth() / 1920f, x = px / s, y = py / s;
        if (menu != null) {
            float top = menuTop();
            for (int i = 0; i < menu.length; i++)
                if (Math.abs(x - 960) < 280 && y > top + 100 + i * 76 && y < top + 176 + i * 76) return 300 + i;
            return -1;
        }
        for (int i = 0; i < 3; i++) if (Math.hypot(x - BUTTONS[i][0], y - BUTTONS[i][1]) < BUTTONS[i][2] + 14) return 100 + i;
        for (int i = 0; i < PER_PAGE; i++)
            if (Math.abs(x - cx(i)) < TILE_W / 2f && Math.abs(y - cy(i)) < TILE_H / 2f) return app(page * PER_PAGE + i) != null ? i : -1;
        if (y < 840 && x < 130 && page > 0) return 200;
        if (y < 840 && x > 1790 && page < pages() - 1) return 201;
        return -1;
    }

    private void point(int h) {
        if (moving != null || h < 0) return;
        if (h >= 300) { if (menuSel != h - 300) { menuSel = h - 300; invalidate(); } }
        else if (h >= 200) return;
        else if (h >= 100) { if (!onBar || bar != h - 100) focusBar(h - 100); }
        else focus(page * PER_PAGE + h);
    }

    @Override public boolean onHoverEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_HOVER_MOVE) point(hit(e.getX(), e.getY()));
        return true;
    }

    private int touched = -1;
    private float downX, downY, downScroll;
    private boolean dragging;
    private VelocityTracker speed;

    @Override public boolean onTouchEvent(MotionEvent e) {
        int h = hit(e.getX(), e.getY());
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) speed = VelocityTracker.obtain();
        if (speed != null) speed.addMovement(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                stopSlide();
                downX = e.getX();
                downY = e.getY();
                downScroll = scroll;
                dragging = false;
                if (scroll != page) h = -1;   // A medio deslizar, tocar solo detiene la página.
                touched = h;
                longDone = false;
                point(h);
                if (h >= 0 && h < 200 && menu == null && moving == null) postDelayed(longPress, 600);
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - downX, slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
                if (!dragging && menu == null && moving == null && !longDone && Math.abs(dx) > slop
                        && Math.abs(dx) > Math.abs(e.getY() - downY)) dragging = true;
                if (dragging) {
                    removeCallbacks(longPress);
                    scroll = downScroll - dx / getWidth();
                    if (scroll < 0) scroll *= 0.25f;   // En los extremos cede un poco y vuelve.
                    if (scroll > pages() - 1) scroll = pages() - 1 + (scroll - pages() + 1) * 0.25f;
                    invalidate();
                } else if (h != touched) removeCallbacks(longPress);
                return true;
            case MotionEvent.ACTION_UP:
                removeCallbacks(longPress);
                speed.computeCurrentVelocity(1000);
                float v = speed.getXVelocity() / getWidth();
                endTouch();
                if (dragging) { dragging = false; drop(v); return true; }
                if (scroll != page) slideTo(page);
                if (longDone) return true;
                if (moving != null) click();
                else if (h < 0 && menu != null) { menu = null; invalidate(); }
                else if (h == 200) turn(page - 1, 0, 0);
                else if (h == 201) turn(page + 1, 0, 0);
                else if (h >= 0 && h == touched) { point(h); click(); }
                return true;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPress);
                endTouch();
                dragging = false;
                if (scroll != page) slideTo(page);
                return true;
            default:
                return true;
        }
    }

    private void endTouch() { if (speed != null) speed.recycle(); speed = null; }

    /** Al soltar: pasa de página con un gesto rápido o si se arrastró más de una quinta parte. */
    private void drop(float v) {
        float moved = scroll - page;
        int to = page;
        if (v < -0.4f || (moved > 0.2f && v < 0.4f)) to++;
        else if (v > 0.4f || moved < -0.2f) to--;
        to = Math.max(0, Math.min(pages() - 1, to));
        if (to == page) slideTo(page); else turn(to, 0, 0);
    }

    // ---- Dibujo -------------------------------------------------------------------------------------------

    private static float cx(int slot) { return 330 + slot % COLS * 420; }
    private static float cy(int slot) { return 176 + slot / COLS * 248; }

    @Override protected void onDraw(Canvas c) {
        c.drawRect(0, 0, getWidth(), getHeight(), stripes);
        c.save();
        c.scale(getWidth() / 1920f, getHeight() / 1080f);
        if (loaded) {
            int first = (int) Math.floor(scroll);
            for (int i = first; i <= first + 1; i++)
                if (i >= 0 && i < pages() && Math.abs(i - scroll) < 1) drawPage(c, i, (i - scroll) * 1920);
            boolean still = Math.abs(scroll - page) < 0.02f;
            if (still && page > 0) arrow(c, 66, -1);
            if (still && page < pages() - 1) arrow(c, 1854, 1);
        }
        drawBar(c);
        if (menu != null) drawMenu(c);
        c.restore();
    }

    private void drawPage(Canvas c, int pg, float dx) {
        c.save();
        c.translate(dx, 0);
        int focused = -1;
        for (int i = 0; i < PER_PAGE; i++) {
            int n = pg * PER_PAGE + i;
            if (n == sel && !onBar && app(n) != null) focused = i;
            else drawTile(c, app(n), cx(i), cy(i), n == prevSel ? 1 - focusT : 0, false);
        }
        if (focused >= 0) drawTile(c, app(sel), cx(focused), cy(focused), focusT, true);
        c.restore();
    }

    private void drawTile(Canvas c, App a, float x, float y, float f, boolean focused) {
        c.save();
        c.translate(x, y);
        float s = 1 + 0.08f * f;
        c.scale(s, s);
        r.set(-TILE_W / 2f, -TILE_H / 2f, TILE_W / 2f, TILE_H / 2f);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        if (f > 0) {
            for (int i = 3; i >= 1; i--) {
                p.setColor(moving != null && focused ? 0xFFFF9A2E : BLUE);
                p.setAlpha((int) (f * (i == 1 ? 235 : 45)));
                p.setStrokeWidth(5 + i * 5);
                c.drawRoundRect(r, 24, 24, p);
            }
        }
        p.setColor(f > 0 ? 0xFFFFFFFF : 0xFFC3C7CC);
        p.setStrokeWidth(8);
        c.drawRoundRect(r, 24, 24, p);
        p.setStyle(Paint.Style.FILL);
        if (a == null) {
            p.setColor(0xFFDADDE1);
        } else {
            BitmapShader b = new BitmapShader(a.tile, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            m.setScale(TILE_W / (float) a.tile.getWidth(), TILE_H / (float) a.tile.getHeight());
            m.postTranslate(r.left, r.top);
            b.setLocalMatrix(m);
            p.setColor(0xFFFFFFFF);
            p.setShader(b);
        }
        c.drawRoundRect(r, 22, 22, p);
        p.setShader(null);
        c.restore();
        if (focused && a != null)
            label(c, moving != null ? home.getString(R.string.moving) : a.label, x, y + TILE_H / 2f * s + 42, 28, 0xFF5A5F66, 410);
    }

    private void label(Canvas c, String s, float x, float y, float size, int color, float max) {
        text.setTextSize(size);
        text.setColor(color);
        text.setTextAlign(Paint.Align.CENTER);
        c.drawText(s, 0, s.length(), x, y, prepare(s, max));
    }

    private TextPaint prepare(String s, float max) {
        float w = text.measureText(s);
        if (w > max) text.setTextSize(Math.max(18, text.getTextSize() * max / w));
        return text;
    }

    private void arrow(Canvas c, float x, int dir) {
        Path a = new Path();
        a.moveTo(x + dir * 24, 424);
        a.lineTo(x - dir * 16, 388);
        a.lineTo(x - dir * 16, 460);
        a.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(BLUE);
        c.drawPath(a, p);
    }

    private void drawBar(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        p.setShader(panelShade);
        c.drawPath(panel, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(16);
        p.setColor(0xFFF8FAFB);
        c.drawPath(edge, p);
        p.setStrokeWidth(5);
        p.setColor(BLUE);
        c.drawPath(edge, p);

        Calendar now = Calendar.getInstance();
        boolean h24 = DateFormat.is24HourFormat(getContext());
        int h = now.get(h24 ? Calendar.HOUR_OF_DAY : Calendar.HOUR);
        if (!h24 && h == 0) h = 12;
        clock(c, h, now.get(Calendar.MINUTE));
        String line;
        if (moving == null && onBar) line = barName(bar);
        else if (page >= homePages) line = home.getString(R.string.installed);
        else line = today();
        label(c, line, 960, 1040, 42, 0xFF85898F, 760);

        for (int i = 0; i < 3; i++) {
            float x = BUTTONS[i][0], y = BUTTONS[i][1], rad = BUTTONS[i][2], f = onBar && bar == i ? focusT : 0;
            c.save();
            c.translate(x, y);
            c.scale(1 + 0.07f * f, 1 + 0.07f * f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFD3D6DA);
            c.drawCircle(0, 0, rad + 15, p);
            p.setColor(0xFFF1F3F5);
            c.drawCircle(0, 0, rad + 11, p);
            if (f > 0) { p.setShader(null); p.setColor(BLUE); p.setAlpha((int) (90 * f)); c.drawCircle(0, 0, rad + 15, p); }
            c.translate(-x, -y);
            p.setColor(0xFFFFFFFF);
            p.setShader(discShade);
            c.drawCircle(x, y, rad, p);
            p.setShader(null);
            c.translate(x, y);
            if (i == B_ACCOUNT) {
                iconAccount(c, rad);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(6);
                p.setColor(BLUE);
                c.drawCircle(0, 0, rad, p);
                if (i == B_STORE) iconStore(c); else iconGear(c);
            }
            c.restore();
        }
    }

    /** La fecha como se escribe en el idioma de los textos: 23 de diciembre de 2026, December 23, 2026… */
    private String today() {
        Locale l = home.getResources().getConfiguration().getLocales().get(0);
        String lang = home.getString(R.string.lang);
        if (!l.getLanguage().equals(lang)) l = new Locale(lang);
        return new SimpleDateFormat(DateFormat.getBestDateTimePattern(l, "dMMMMyyyy"), l).format(new Date());
    }

    // Dígitos de siete segmentos: a b c d e f g, un bit por segmento.
    private static final int[] SEG = {0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F};
    private static final float[][] LINE = {{8, 0, 42, 0}, {50, 8, 50, 32}, {50, 48, 50, 72}, {8, 80, 42, 80}, {0, 48, 0, 72},
            {0, 8, 0, 32}, {8, 40, 42, 40}};

    private void clock(Canvas c, int h, int min) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(10);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF979BA1);
        int[] d = {h / 10, h % 10, min / 10, min % 10};
        float[] x = {800, 880, 990, 1070};
        for (int i = 0; i < 4; i++) {
            if (i == 0 && d[0] == 0) continue;
            for (int s = 0; s < 7; s++)
                if ((SEG[d[i]] >> s & 1) == 1)
                    c.drawLine(x[i] + LINE[s][0], 884 + LINE[s][1], x[i] + LINE[s][2], 884 + LINE[s][3], p);
        }
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(960, 908, 6, p);
        c.drawCircle(960, 940, 6, p);
    }

    /** El icono de la Play Store instalada; si no está, una bolsa dibujada. */
    private void iconStore(Canvas c) {
        if (store != null) {
            float k = 88f / Math.max(store.getWidth(), store.getHeight()), w = store.getWidth() * k, h = store.getHeight() * k;
            r.set(-w / 2, -h / 2, w / 2, h / 2);
            p.setColor(0xFFFFFFFF);
            p.setStyle(Paint.Style.FILL);
            c.drawBitmap(store, null, r, p);
            return;
        }
        p.setColor(0xFF8A8F96);
        p.setStyle(Paint.Style.FILL);
        c.drawRoundRect(-32, -14, 32, 38, 8, 8, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(7);
        c.drawArc(-16, -34, 16, 2, 180, 180, false, p);
    }

    /** La foto en redondo; sin foto, una silueta. */
    private void iconAccount(Canvas c, float rad) {
        p.setStyle(Paint.Style.FILL);
        if (photo != null) {
            BitmapShader b = new BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            m.setScale(2 * rad / photo.getWidth(), 2 * rad / photo.getHeight());
            m.postTranslate(-rad, -rad);
            b.setLocalMatrix(m);
            p.setColor(0xFFFFFFFF);
            p.setShader(b);
            c.drawCircle(0, 0, rad, p);
            p.setShader(null);
        } else {
            Path in = new Path();
            in.addCircle(0, 0, rad, Path.Direction.CW);
            c.save();
            c.clipPath(in);
            p.setColor(0xFFA4AAB1);
            c.drawCircle(0, -10, 17, p);
            c.drawOval(-32, 14, 32, 74, p);
            c.restore();
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(0, 0, rad, p);
    }

    private void iconGear(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF8A8F96);
        c.save();
        for (int i = 0; i < 8; i++) {
            c.drawRoundRect(-9, -44, 9, -20, 4, 4, p);
            c.rotate(45);
        }
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(20);
        c.drawCircle(0, 0, 23, p);
    }

    private float menuTop() { return 540 - (120 + menu.length * 76) / 2f; }

    private void drawMenu(Canvas c) {
        c.drawColor(0x66000000);
        float top = menuTop();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFF6F8F9);
        r.set(660, top, 1260, top + 120 + menu.length * 76);
        c.drawRoundRect(r, 30, 30, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5);
        p.setColor(BLUE);
        c.drawRoundRect(r, 30, 30, p);
        label(c, menuApp != null ? menuApp.label : home.getString(bar == B_ACCOUNT ? R.string.menu_account : R.string.menu_home), 960, top + 65, 36, 0xFF5A5F66, 540);
        for (int i = 0; i < menu.length; i++) {
            float y = top + 100 + i * 76;
            if (i == menuSel) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(BLUE);
                c.drawRoundRect(690, y + 4, 1230, y + 72, 34, 34, p);
            }
            label(c, home.getString(menu[i]), 960, y + 50, 32, i == menuSel ? 0xFFFFFFFF : 0xFF5A5F66, 500);
        }
    }

    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v != VISIBLE) cancelPress();
    }
}
