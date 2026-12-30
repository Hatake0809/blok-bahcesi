package blok.bahcesi;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.Window;
import android.view.WindowInsets;

import java.util.Arrays;
import java.util.Collections;

/** Oyunun tek ekranı. Yalnız bir şey değişince çizer; bitmap tutmaz, çizimde nesne üretmez. */
@SuppressLint("ViewConstructor")
final class OyunGorunumu extends View {
    private static final int N = Motor.N;
    private static final int OLCEK = 3;  // Puan ölçeğinin sürümü
    private static final float KOMBO_G = .72f;  // Kombo rozetinin yarı genişliği (hücre)
    private static final int OYUN = 0, MENU = 1, YARDIM = 2, BITTI = 3;
    private static final int SIL_MS = 420, KUTLAMA_MS = 1600, DONDUR_MS = 140, GERI_MS = 150, GELIS_MS = 220;

    // Kutlamalar: ses İngilizce, yazı onun Türkçesi. Satır = tek hamlede silinen sıra sayısı - 1.
    private static final int[][] KUTLAMA_SES = {
            {Sesler.GOOD, Sesler.NICE, Sesler.WELL_DONE},
            {Sesler.GREAT, Sesler.EXCELLENT, Sesler.WONDERFUL},
            {Sesler.AMAZING, Sesler.FANTASTIC, Sesler.BRILLIANT},
            {Sesler.PERFECT}};
    private static final String[][] KUTLAMA_YAZI = {
            {"Güzel!", "Hoş!", "Aferin!"},
            {"Harika!", "Mükemmel!", "Şahane!"},
            {"İnanılmaz!", "Fantastik!", "Zekice!"},
            {"Kusursuz!"}};
    private static final String[] YARDIM_YAZI = {
            "Parçayı parmağınla tahtaya sürükle.",
            "Satır ya da sütun dolunca patlar.",
            "Döndürmek için parçaya dokun.",
            "Hak, dönmüş parçayı koyunca harcanır.",
            "Tek hamlede 2 sıra patlat, +1 hak kazan.",
            "Art arda patlat, kombo puanını katlasın."};
    private static final String[] TEMA_AD = {"Otomatik", "Açık", "Koyu"};

    // Göz yormayan, parlamayan tonlar. Sıra: yeşil, mavi, kiremit, hardal, mor, turkuaz, gül.
    private static final int[] ACIK_TAS = {0, 0xFF6F9474, 0xFF6C8CA8, 0xFFBE8464, 0xFFC2A055, 0xFF8F7FA6, 0xFF5F9A98, 0xFFB57883};
    private static final int[] KOYU_TAS = {0, 0xFF7FA184, 0xFF7C9AB4, 0xFFBB8A70, 0xFFBDA266, 0xFF9A8CB0, 0xFF6FA3A1, 0xFFB5828C};

    private final Activity ekran;
    private final SharedPreferences kayit;
    private final Sesler sesler = new Sesler();
    private final Motor motor = new Motor(System.nanoTime());
    private final Paint boya = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cizgi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint yazi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface kalin = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final RectF r = new RectF();
    private final int esik;
    private final float dp;

    private int[] tas;
    private int[] tasUst;
    private int cZemin, cTahta, cBos, cPanel, cYazi, cSoluk, cVurgu, cPerde;
    private boolean koyu;
    private int tema;
    private boolean titresim;

    private int ustBosluk, altBosluk, solBosluk, sagBosluk;
    private float c, tx, ty, tb;            // hücre, tahta sol/üst/boy
    private float ustY, seritY, yuvaY, yuvaG, yuvaB, yuvaX, yuvaAra, kc; // kc: alttaki küçük hücre
    private float dugmeX, dugmeY, dugmeR;

    private int sayfa = OYUN;
    private boolean yeniOnay;
    private final RectF[] dugme = new RectF[6];
    private int dugmeSayisi;
    private float panelX, panelY, panelG, panelH, satirH;

    private int enIyi;
    private boolean rekor;
    private String puanYazi = "0", enIyiYazi = "0", ipucu = "", bitisYazi = "";
    private final boolean[] sigan = new boolean[3], oynanir = new boolean[3], farkli = new boolean[3];

    private int parmak = -1, tutulan = -1;
    private boolean surukle;
    private float basX, basY, fx, fy;
    private int hedefX = -1, hedefY = -1;
    private final boolean[] satirDolar = new boolean[N], sutunDolar = new boolean[N];

    private long silT, kutT, donT, geriT, gelisT;
    private int donYuva, geriYuva;
    private float geriX, geriY;
    private String komboYazi = "";
    private String kutYazi = "", kutAlt = "";
    private int kutSira;

    private int soylenecek = -1;
    private final Runnable soyle = new Runnable() {
        @Override public void run() { if (soylenecek >= 0) sesler.cal(soylenecek); soylenecek = -1; }
    };
    private final Runnable bitir = new Runnable() {
        @Override public void run() { bitisGoster(); }
    };

    OyunGorunumu(Activity a) {
        super(a);
        ekran = a;
        dp = getResources().getDisplayMetrics().density;
        esik = Math.max(ViewConfiguration.get(a).getScaledTouchSlop(), (int) (10 * dp));
        cizgi.setStyle(Paint.Style.STROKE);
        cizgi.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < dugme.length; i++) dugme[i] = new RectF();
        kayit = a.getSharedPreferences("oyun", 0);
        enIyi = kayit.getInt("eniyi", 0);
        sesler.acik = kayit.getBoolean("ses", true);
        titresim = kayit.getBoolean("titresim", true);
        tema = kayit.getInt("tema", 0);
        rekor = kayit.getBoolean("rekor", false);
        // Puan ölçeği 1.3'te onda bire indi, 1.4'te 6 katına çıktı; motor yarım oyunu kendisi çevirir.
        int olcek = kayit.getInt("olcek", 0);
        boolean eskiOlcek = olcek < OLCEK;
        if (eskiOlcek) enIyi = Motor.puanCevir(enIyi, olcek < 2);
        if (!motor.yukle(kayit.getString("kayit", null))) { motor.yeniOyun(); rekor = false; }
        if (eskiOlcek) kaydet();
        if (!kayit.getBoolean("yardim", false)) sayfa = YARDIM;
        else if (motor.bitti) sayfa = BITTI;
        temaUygula();
        durumOku();
    }

    // ---- Yaşam döngüsü ----

    void basla() {
        sesler.ac(getContext());
        if (motor.bitti && sayfa == OYUN) bitisGoster();
        invalidate();
    }

    void dur() {
        birak();
        removeCallbacks(soyle);
        removeCallbacks(bitir);
        kaydet();
        sesler.kapat();
    }

    boolean geri() {
        if (sayfa == MENU || sayfa == YARDIM) { sayfaAc(motor.bitti ? BITTI : OYUN); return true; }
        return false;
    }

    private void kaydet() {
        kayit.edit().putString("kayit", motor.kaydet()).putInt("eniyi", enIyi).putInt("olcek", OLCEK).putBoolean("rekor", rekor)
                .putBoolean("ses", sesler.acik).putBoolean("titresim", titresim).putInt("tema", tema).apply();
    }

    @SuppressWarnings("deprecation")
    void temaUygula() {
        int gece = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        koyu = tema == 2 || (tema == 0 && gece == Configuration.UI_MODE_NIGHT_YES);
        tas = koyu ? KOYU_TAS : ACIK_TAS;
        cZemin = koyu ? 0xFF23282A : 0xFFE6E2D6;
        cTahta = koyu ? 0xFF2D3437 : 0xFFD3CEBF;
        cBos = koyu ? 0xFF384144 : 0xFFE0DBCD;
        cPanel = koyu ? 0xFF323A3D : 0xFFF0ECE1;
        cYazi = koyu ? 0xFFD9D6CB : 0xFF3F4A44;
        cSoluk = koyu ? 0xFFA3A79F : 0xFF666C62;
        cVurgu = koyu ? 0xFF87AB8C : 0xFF507557;
        cPerde = koyu ? 0xB0181C1D : 0xA8C9C4B5;
        tasUst = new int[tas.length];
        for (int i = 1; i < tas.length; i++) tasUst[i] = karistir(tas[i], 0xFFFFFFFF, koyu ? .12f : .18f);
        Window w = ekran.getWindow();
        setBackgroundColor(cZemin);
        int bayrak = 0;
        if (!koyu && Build.VERSION.SDK_INT >= 23) bayrak |= SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (!koyu && Build.VERSION.SDK_INT >= 26) bayrak |= SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        setSystemUiVisibility(bayrak);
        if (Build.VERSION.SDK_INT < 35) {
            w.setStatusBarColor(koyu || Build.VERSION.SDK_INT >= 23 ? cZemin : 0xFF6B7268);
            w.setNavigationBarColor(koyu || Build.VERSION.SDK_INT >= 26 ? cZemin : 0xFF3A403C);
        }
        invalidate();
    }

    private static int karistir(int a, int b, float t) {
        return Color.rgb((int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    // ---- Yerleşim ----

    @SuppressWarnings("deprecation")
    @Override public WindowInsets onApplyWindowInsets(WindowInsets i) {
        if (Build.VERSION.SDK_INT >= 30) {
            android.graphics.Insets s = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            solBosluk = s.left; ustBosluk = s.top; sagBosluk = s.right; altBosluk = s.bottom;
        } else {
            solBosluk = i.getSystemWindowInsetLeft(); ustBosluk = i.getSystemWindowInsetTop();
            sagBosluk = i.getSystemWindowInsetRight(); altBosluk = i.getSystemWindowInsetBottom();
        }
        yerlestir();
        return i;
    }

    @Override protected void onSizeChanged(int w, int h, int ew, int eh) { yerlestir(); }

    private void yerlestir() {
        float g = getWidth() - solBosluk - sagBosluk, y = getHeight() - ustBosluk - altBosluk;
        if (g <= 0 || y <= 0) return;
        birak();
        // Dikey pay (hücre): üst 1.9 + tahta N + şerit 1.5 + yuvalar 3.4 + boşluk .6
        c = (float) Math.floor(Math.min((g - 20 * dp) / N, y / (N + 7.4f)));
        tb = c * N;
        tx = Math.round(solBosluk + (g - tb) / 2);
        float artan = Math.max(0, y - c * (N + 7.4f));
        ustY = ustBosluk + artan * .2f;
        ty = Math.round(ustY + c * 1.9f + artan * .15f);
        seritY = ty + tb + c * .3f + artan * .1f;
        yuvaY = seritY + c * 1.35f + artan * .1f;
        yuvaAra = c * .25f;
        yuvaG = (tb - 2 * yuvaAra) / 3;
        yuvaB = Math.min(c * 3.4f + artan * .15f, yuvaG * 1.15f);
        yuvaX = tx;
        kc = Math.min(yuvaG, yuvaB) / 5.2f;
        dugmeR = Math.max(c * .55f, 22 * dp);
        dugmeX = tx + tb - dugmeR;
        dugmeY = ustY + c * .95f;
        if (Build.VERSION.SDK_INT >= 29) {
            setSystemGestureExclusionRects(Collections.singletonList(
                    new Rect(0, (int) yuvaY, getWidth(), (int) (yuvaY + yuvaB))));
        }
        invalidate();
    }

    // ---- Çizim ----

    @Override protected void onDraw(Canvas k) {
        if (c <= 0) return;
        long t = SystemClock.uptimeMillis();
        boolean suruyor = false;
        ustCiz(k);

        r.set(tx - c * .14f, ty - c * .14f, tx + tb + c * .14f, ty + tb + c * .14f);
        boya.setColor(cTahta);
        k.drawRoundRect(r, c * .3f, c * .3f, boya);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int renk = motor.tahta[y * N + x];
            if (renk == 0) bosCiz(k, tx + x * c, ty + y * c);
            else tasCiz(k, tx + x * c, ty + y * c, c, renk, 255);
        }

        if (silT != 0) {
            float p = (t - silT) / (float) SIL_MS;
            if (p >= 1) silT = 0;
            else {
                suruyor = true;
                float b = c * (1 - p * p);
                for (int i = 0; i < N * N; i++) if (motor.silinen[i] != 0) {
                    tasCiz(k, tx + i % N * c + (c - b) / 2, ty + i / N * c + (c - b) / 2, b, motor.silinen[i], (int) (255 * (1 - p)));
                }
            }
        }

        if (surukle && hedefX >= 0) hedefCiz(k);
        seritCiz(k);
        for (int i = 0; i < 3; i++) suruyor |= yuvaCiz(k, i, t);

        if (geriT != 0) {
            float p = (t - geriT) / (float) GERI_MS;
            if (p >= 1 || motor.parca[geriYuva] < 0) { geriT = 0; suruyor = true; }
            else {
                suruyor = true;
                int id = motor.parca[geriYuva], yon = motor.yon[geriYuva];
                float b = c + (kc - c) * p;
                parcaCiz(k, id, yon, geriX + (yuvaOrtaX(geriYuva) - geriX) * p - Sekil.GEN[id][yon] * b / 2,
                        geriY + (yuvaOrtaY() - geriY) * p - Sekil.YUK[id][yon] * b / 2, b, 255);
            }
        }
        if (surukle) {
            int id = motor.parca[tutulan], yon = motor.yon[tutulan];
            parcaCiz(k, id, yon, parcaX(id, yon), parcaY(id, yon), c, 235);
        }
        if (kutT != 0) {
            if (t - kutT >= KUTLAMA_MS) kutT = 0;
            else { suruyor = true; if (sayfa == OYUN) kutlamaCiz(k, t - kutT); }
        }
        if (sayfa != OYUN) sayfaCiz(k);
        if (suruyor) postInvalidateOnAnimation();
    }

    private void metin(Canvas k, String s, float x, float y, float boy, int renk, Paint.Align yer, boolean kal) {
        yazi.setTypeface(kal ? kalin : Typeface.DEFAULT);
        yazi.setTextSize(boy);
        yazi.setColor(renk);
        yazi.setTextAlign(yer);
        k.drawText(s, x, y - (yazi.ascent() + yazi.descent()) / 2, yazi);
    }

    /** Yazı verilen genişliğe sığmıyorsa sığacak boyu döndürür. */
    private float sigdir(String s, float boy, float en, boolean kal) {
        yazi.setTypeface(kal ? kalin : Typeface.DEFAULT);
        yazi.setTextSize(boy);
        float w = yazi.measureText(s);
        return w > en ? boy * en / w : boy;
    }

    private void ustCiz(Canvas k) {
        float y = ustY + c * .95f;
        metin(k, "En iyi", tx, y - c * .38f, c * .42f, cSoluk, Paint.Align.LEFT, false);
        metin(k, enIyiYazi, tx, y + c * .22f, c * .55f, cSoluk, Paint.Align.LEFT, true);
        float ox = tx + tb / 2, sag = dugmeX - dugmeR - c * .15f;
        if (motor.kombo > 0) { komboCiz(k, sag - KOMBO_G * c, y); sag -= (2 * KOMBO_G + .15f) * c; }
        yazi.setTypeface(kalin);
        yazi.setTextSize(c * .55f);
        float sol = tx + yazi.measureText(enIyiYazi) + c * .25f;
        if (sag - ox < c * 1.5f) ox = (sol + sag) / 2;  // Dar ekranda puan boş alanın ortasına kayar.
        metin(k, puanYazi, ox, y, sigdir(puanYazi, c * 1.15f, 2 * Math.min(sag - ox, ox - sol), true), cYazi, Paint.Align.CENTER, true);
        boya.setColor(cPanel);
        k.drawCircle(dugmeX, dugmeY, dugmeR, boya);
        cizgi.setColor(cYazi);
        cizgi.setStrokeWidth(c * .08f);
        for (int i = -1; i <= 1; i++) {
            k.drawLine(dugmeX - dugmeR * .4f, dugmeY + i * dugmeR * .32f, dugmeX + dugmeR * .4f, dugmeY + i * dugmeR * .32f, cizgi);
        }
    }

    /** Kombo rozeti; altındaki noktalar kombo bozulmadan kalan boş hamle hakkıdır. */
    private void komboCiz(Canvas k, float ox, float y) {
        float g = c * KOMBO_G;
        r.set(ox - g, y - c * .5f, ox + g, y + c * .5f);
        boya.setColor(cVurgu);
        k.drawRoundRect(r, c * .28f, c * .28f, boya);
        int ust = koyu ? 0xFF1E2423 : 0xFFF6F3EA;
        metin(k, "Kombo", ox, y - c * .25f, c * .3f, ust, Paint.Align.CENTER, false);
        metin(k, komboYazi, ox, y + c * .09f, c * .44f, ust, Paint.Align.CENTER, true);
        boya.setColor(ust);
        for (int i = 0; i < motor.komboHak; i++) {
            k.drawCircle(ox + (i - (motor.komboHak - 1) / 2f) * c * .2f, y + c * .38f, c * .05f, boya);
        }
    }

    private void bosCiz(Canvas k, float x, float y) {
        float a = c * .04f;
        r.set(x + a, y + a, x + c - a, y + c - a);
        boya.setColor(cBos);
        k.drawRoundRect(r, c * .14f, c * .14f, boya);
    }

    private void tasCiz(Canvas k, float x, float y, float b, int renk, int alfa) {
        float a = b * .04f;
        r.set(x + a, y + a, x + b - a, y + b - a);
        boya.setColor(tas[renk]);
        boya.setAlpha(alfa);
        k.drawRoundRect(r, b * .16f, b * .16f, boya);
        r.set(x + b * .13f, y + b * .11f, x + b * .87f, y + b * .8f);
        boya.setColor(tasUst[renk]);
        boya.setAlpha(alfa);
        k.drawRoundRect(r, b * .12f, b * .12f, boya);
    }

    private void parcaCiz(Canvas k, int id, int yon, float x, float y, float b, int alfa) {
        int[] h = Sekil.HUCRE[id][yon];
        for (int i = 0; i < h.length; i += 2) tasCiz(k, x + h[i] * b, y + h[i + 1] * b, b, Sekil.RENK[id], alfa);
    }

    private void hedefCiz(Canvas k) {
        int id = motor.parca[tutulan];
        parcaCiz(k, id, motor.yon[tutulan], tx + hedefX * c, ty + hedefY * c, c, 120);
        // Patlayacak sıraları önceden belli et.
        boya.setColor(koyu ? 0x30FFFFFF : 0x60FFFFFF);
        for (int i = 0; i < N; i++) {
            if (satirDolar[i]) { r.set(tx, ty + i * c, tx + tb, ty + (i + 1) * c); k.drawRoundRect(r, c * .16f, c * .16f, boya); }
            if (sutunDolar[i]) { r.set(tx + i * c, ty, tx + (i + 1) * c, ty + tb); k.drawRoundRect(r, c * .16f, c * .16f, boya); }
        }
    }

    private void seritCiz(Canvas k) {
        float y = seritY + c * .35f, x = tx;
        metin(k, "Döndürme hakkı", x, y, c * .5f, cYazi, Paint.Align.LEFT, true);
        for (int i = 0; i < Motor.HAK_MAX; i++) {
            float ox = tx + tb - c * .4f - (Motor.HAK_MAX - 1 - i) * c * .85f;
            donmeCiz(k, ox, y, c * .27f, i < motor.hak ? cVurgu : cTahta, c * .1f);
        }
        metin(k, ipucu, tx + tb / 2, seritY + c * 1.03f, sigdir(ipucu, c * .4f, tb, false), cSoluk, Paint.Align.CENTER, false);
    }

    /** Dönen ok simgesi. */
    private void donmeCiz(Canvas k, float x, float y, float yc, int renk, float kalinlik) {
        cizgi.setColor(renk);
        cizgi.setStrokeWidth(kalinlik);
        r.set(x - yc, y - yc, x + yc, y + yc);
        k.drawArc(r, -30, -280, false, cizgi);
        float ux = x + yc * .87f, uy = y - yc * .5f;
        k.drawLine(ux, uy, ux + yc * .1f, uy - yc * .7f, cizgi);
        k.drawLine(ux, uy, ux - yc * .7f, uy - yc * .02f, cizgi);
    }

    private float yuvaOrtaX(int i) { return yuvaX + i * (yuvaG + yuvaAra) + yuvaG / 2; }

    private float yuvaOrtaY() { return yuvaY + yuvaB / 2; }

    private boolean yuvaCiz(Canvas k, int i, long t) {
        float x = yuvaX + i * (yuvaG + yuvaAra);
        r.set(x, yuvaY, x + yuvaG, yuvaY + yuvaB);
        boya.setColor(cPanel);
        k.drawRoundRect(r, c * .3f, c * .3f, boya);
        int id = motor.parca[i];
        if (id < 0) return false;
        if (farkli[i]) {
            cizgi.setColor(cVurgu);
            cizgi.setStrokeWidth(c * .07f);
            k.drawRoundRect(r, c * .3f, c * .3f, cizgi);
        }
        if ((surukle && tutulan == i) || (geriT != 0 && geriYuva == i)) return false;
        boolean suruyor = false;
        float b = kc, aci = 0;
        if (gelisT != 0) {
            float p = (t - gelisT) / (float) GELIS_MS;
            if (p >= 1) gelisT = 0; else { b *= .6f + .4f * p; suruyor = true; }
        }
        if (donT != 0 && donYuva == i) {
            float p = (t - donT) / (float) DONDUR_MS;
            if (p >= 1) { donT = 0; suruyor = true; } else { aci = -90 * (1 - p); suruyor = true; }
        }
        float ox = yuvaOrtaX(i), oy = yuvaOrtaY();
        k.save();
        if (aci != 0) k.rotate(aci, ox, oy);
        int yon = motor.yon[i];
        // Hiç sığmayan parça soluk, yalnız döndürülünce sığan yarı soluk görünür.
        parcaCiz(k, id, yon, ox - Sekil.GEN[id][yon] * b / 2, oy - Sekil.YUK[id][yon] * b / 2, b,
                sigan[i] ? 255 : oynanir[i] ? 170 : 90);
        k.restore();
        if (motor.hak > 0 && !Sekil.simetrik(id)) {
            donmeCiz(k, x + yuvaG - c * .36f, yuvaY + c * .36f, c * .15f, farkli[i] || !sigan[i] && oynanir[i] ? cVurgu : cSoluk, c * .06f);
        }
        return suruyor;
    }

    private void kutlamaCiz(Canvas k, long gecen) {
        float p = gecen / (float) KUTLAMA_MS;
        float al = p < .1f ? p / .1f : p > .75f ? (1 - p) / .25f : 1;
        int alfa = (int) (255 * al);
        float boy = c * (1.15f + .15f * kutSira), oy = ty + tb * .42f;
        yazi.setTypeface(kalin);
        yazi.setTextSize(boy);
        float en = yazi.measureText(kutYazi), sinir = tb - c * 1.4f;
        if (en > sinir) { boy *= sinir / en; en = sinir; }
        yazi.setTypeface(Typeface.DEFAULT);
        yazi.setTextSize(c * .52f);
        float g = Math.min(Math.max(Math.max(en, yazi.measureText(kutAlt)) / 2 + c * .7f, c * 2.6f), tb / 2);
        r.set(tx + tb / 2 - g, oy - boy * .85f, tx + tb / 2 + g, oy + boy * .6f + c * .95f);
        boya.setColor(cPanel);
        boya.setAlpha((int) (alfa * .94f));
        k.drawRoundRect(r, c * .5f, c * .5f, boya);
        metin(k, kutYazi, tx + tb / 2, oy, boy, cVurgu & 0xFFFFFF | alfa << 24, Paint.Align.CENTER, true);
        metin(k, kutAlt, tx + tb / 2, oy + boy * .6f + c * .3f, sigdir(kutAlt, c * .52f, tb - c * .8f, false), cYazi & 0xFFFFFF | alfa << 24, Paint.Align.CENTER, false);
    }

    // ---- Menü, yardım ve bitiş panelleri ----

    private void sayfaAc(int s) {
        sayfa = s;
        yeniOnay = false;
        dugmeSayisi = 0;  // Yeni panel çizilene kadar eski düğmeler çalışmasın.
        birak();
        invalidate();
    }

    private void panelKur(int dugmeAdet, float govde) {
        satirH = c * 1.35f;
        panelG = tb;
        panelX = tx + (tb - panelG) / 2;
        panelH = c * 1.9f + govde + dugmeAdet * satirH + c * .45f;
        panelY = Math.max(ustBosluk + c * .3f, ty + tb / 2 - panelH / 2);
        dugmeSayisi = dugmeAdet;
        for (int i = 0; i < dugmeAdet; i++) {
            float y = panelY + c * 1.9f + govde + i * satirH;
            dugme[i].set(panelX + c * .5f, y, panelX + panelG - c * .5f, y + satirH - c * .2f);
        }
    }

    private void sayfaCiz(Canvas k) {
        k.drawColor(cPerde);
        float govde = sayfa == YARDIM ? YARDIM_YAZI.length * c * .85f + c * .3f : sayfa == BITTI ? c * 2.6f : 0;
        panelKur(sayfa == MENU ? 6 : 1, govde);
        r.set(panelX, panelY, panelX + panelG, panelY + panelH);
        boya.setColor(cPanel);
        k.drawRoundRect(r, c * .5f, c * .5f, boya);
        float ox = panelX + panelG / 2, by = panelY + c;
        if (sayfa == MENU) {
            metin(k, "Menü", ox, by, c * .8f, cYazi, Paint.Align.CENTER, true);
            dugmeCiz(k, 0, "Devam et", true);
            dugmeCiz(k, 1, sesler.acik ? "Ses: Açık" : "Ses: Kapalı", false);
            dugmeCiz(k, 2, titresim ? "Titreşim: Açık" : "Titreşim: Kapalı", false);
            dugmeCiz(k, 3, TEMA_YAZI[tema], false);
            dugmeCiz(k, 4, "Nasıl oynanır?", false);
            dugmeCiz(k, 5, yeniOnay ? "Emin misin? Tekrar dokun" : "Yeni oyun", yeniOnay);
        } else if (sayfa == YARDIM) {
            metin(k, "Nasıl oynanır?", ox, by, c * .75f, cYazi, Paint.Align.CENTER, true);
            for (int i = 0; i < YARDIM_YAZI.length; i++) {
                metin(k, YARDIM_YAZI[i], ox, panelY + c * 2.15f + i * c * .85f,
                        sigdir(YARDIM_YAZI[i], c * .44f, panelG - c * .6f, false), cYazi, Paint.Align.CENTER, false);
            }
            dugmeCiz(k, 0, "Anladım", true);
        } else {
            metin(k, rekor ? "Yeni rekor!" : "Oyun bitti", ox, by, c * .9f, rekor ? cVurgu : cYazi, Paint.Align.CENTER, true);
            metin(k, puanYazi, ox, panelY + c * 2.5f, c * 1.4f, cYazi, Paint.Align.CENTER, true);
            metin(k, bitisYazi, ox, panelY + c * 3.7f, c * .5f, cSoluk, Paint.Align.CENTER, false);
            dugmeCiz(k, 0, "Yeniden oyna", true);
        }
    }

    private static final String[] TEMA_YAZI = {
            "Görünüm: " + TEMA_AD[0], "Görünüm: " + TEMA_AD[1], "Görünüm: " + TEMA_AD[2]};

    private void dugmeCiz(Canvas k, int i, String s, boolean vurgu) {
        boya.setColor(vurgu ? cVurgu : cBos);
        k.drawRoundRect(dugme[i], c * .3f, c * .3f, boya);
        metin(k, s, dugme[i].centerX(), dugme[i].centerY(), c * .52f, vurgu ? (koyu ? 0xFF1E2423 : 0xFFF6F3EA) : cYazi, Paint.Align.CENTER, true);
    }

    private void sayfaDokun(float x, float y) {
        int i = 0;
        while (i < dugmeSayisi && !dugme[i].contains(x, y)) i++;
        if (i == dugmeSayisi) return;
        if (sayfa == YARDIM) {
            kayit.edit().putBoolean("yardim", true).apply();
            sayfaAc(motor.bitti ? BITTI : OYUN);
        } else if (sayfa == BITTI) {
            yeniOyun();
        } else {
            if (i != 5) yeniOnay = false;
            switch (i) {
                case 0: sayfaAc(motor.bitti ? BITTI : OYUN); break;
                case 1:
                    sesler.acik = !sesler.acik;
                    if (sesler.acik) sesler.ac(getContext()); else sesler.kapat();
                    break;
                case 2: titresim = !titresim; titre(HapticFeedbackConstants.VIRTUAL_KEY); break;
                case 3: tema = (tema + 1) % 3; temaUygula(); break;
                case 4: sayfaAc(YARDIM); break;
                default: if (yeniOnay) yeniOyun(); else yeniOnay = true;
            }
            kaydet();
        }
        invalidate();
    }

    // ---- Oyun akışı ----

    private void yeniOyun() {
        removeCallbacks(bitir);
        removeCallbacks(soyle);
        motor.yeniOyun();
        rekor = false;
        silT = kutT = 0;
        gelisT = SystemClock.uptimeMillis();
        durumOku();
        kaydet();
        sayfaAc(OYUN);
    }

    /** Motor durumundan ekranda gösterilenleri bir kez hesaplar; çizimde tekrar hesaplanmaz. */
    private void durumOku() {
        puanYazi = Integer.toString(motor.puan);
        enIyiYazi = Integer.toString(enIyi);
        bitisYazi = "En iyi: " + enIyi;
        komboYazi = "x" + Math.min(motor.kombo, Motor.CARPAN_MAX);
        boolean bekleyen = false;
        for (int i = 0; i < 3; i++) {
            boolean var = motor.parca[i] >= 0;
            sigan[i] = var && motor.sigarMi(i);
            oynanir[i] = var && motor.oynanabilir(i);
            farkli[i] = var && motor.farkli(i);
            bekleyen |= farkli[i];
        }
        ipucu = motor.bitti ? "Yer kalmadı"
                : bekleyen ? "Çerçeveli parçayı koyunca 1 hak harcanır"
                : motor.yalnizDondurerek() ? "Döndürerek devam edebilirsin!"
                : motor.hak == 0 ? "Tek hamlede 2 sıra patlat, hak kazan"
                : "Döndürmek için parçaya dokun";
    }

    private void bitisGoster() {
        if (!motor.bitti || sayfa == BITTI) return;
        sayfaAc(BITTI);
        sesler.cal(rekor ? Sesler.NEW_RECORD : Sesler.GAME_OVER);
    }

    private void dondur(int i) {
        int sonuc = motor.dondur(i);
        if (sonuc == Motor.DONDU) {
            donT = SystemClock.uptimeMillis();
            donYuva = i;
            sesler.cal(Sesler.DONDUR);
            titre(HapticFeedbackConstants.VIRTUAL_KEY);
            durumOku();
            kaydet();
        } else if (sonuc == Motor.YOK) {
            sesler.cal(Sesler.OLMAZ);
            ipucu = motor.hak == 0 ? "Döndürme hakkın bitti" : "Önce çerçeveli parçayı geri çevir";
        }
        invalidate();
    }

    private void yerlestirParca(int i, int x, int y) {
        long t = SystemClock.uptimeMillis();
        if (!motor.koy(i, x, y)) return;
        sesler.cal(motor.sonSira > 0 ? Sesler.SIL : Sesler.KOY);
        titre(motor.sonSira > 1 ? HapticFeedbackConstants.LONG_PRESS : HapticFeedbackConstants.VIRTUAL_KEY);
        if (motor.puan > enIyi) {
            rekor = enIyi > 0 || rekor;
            enIyi = motor.puan;
        }
        if (motor.sonSira > 0) {
            silT = kutT = t;
            int d = motor.sonTahtaBos ? 3 : Math.min(motor.sonSira, 4) - 1;
            int s = (int) (t % KUTLAMA_SES[d].length);
            kutSira = d;
            kutYazi = KUTLAMA_YAZI[d][s];
            soylenecek = KUTLAMA_SES[d][s];
            if (d == 0 && motor.sonCarpan >= 3) {  // Tek sıralık seri: kutlanan şey kombo.
                kutYazi = "Kombo!";
                soylenecek = Sesler.COMBO;
                kutSira = 1;
            }
            kutAlt = "+" + motor.sonPuan + (motor.sonCarpan > 1 ? "  •  kombo x" + motor.sonCarpan : "")
                    + (motor.sonHakKazandi ? "  •  +1 hak" : "");
            removeCallbacks(soyle);
            postDelayed(soyle, 260);
        }
        if (motor.sonYeniUclu) gelisT = t;
        durumOku();
        kaydet();
        if (motor.bitti) postDelayed(bitir, motor.sonSira > 0 ? 1900 : 1100);
    }

    private void titre(int tur) { if (titresim) performHapticFeedback(tur); }

    // ---- Dokunma ----

    private float parcaX(int id, int yon) { return fx - Sekil.GEN[id][yon] * c / 2; }

    /** Parça parmağın üstünde durur ki el onu kapatmasın. */
    private float parcaY(int id, int yon) { return fy - (Sekil.YUK[id][yon] + 1.3f) * c; }

    private void birak() {
        parmak = tutulan = -1;
        surukle = false;
        hedefX = hedefY = -1;
    }

    private void hedefBul() {
        int id = motor.parca[tutulan], yon = motor.yon[tutulan];
        float gx = (parcaX(id, yon) - tx) / c, gy = (parcaY(id, yon) - ty) / c;
        int ox = Math.round(gx), oy = Math.round(gy), bx = -1, by = -1;
        float en = 1.0f;  // Bir hücreye kadar kaymayı hoş gör.
        // Parmak yuvaların içindeyken hedef arama: yana kaydırılan parça son satıra düşmesin.
        if (fy < yuvaY) for (int y = oy - 1; y <= oy + 1; y++) for (int x = ox - 1; x <= ox + 1; x++) {
            float u = (x - gx) * (x - gx) + (y - gy) * (y - gy);
            if (u < en && motor.sigar(tutulan, x, y)) { en = u; bx = x; by = y; }
        }
        if (bx == hedefX && by == hedefY) return;
        hedefX = bx; hedefY = by;
        Arrays.fill(satirDolar, false);
        Arrays.fill(sutunDolar, false);
        if (bx < 0) return;
        int[] h = Sekil.HUCRE[id][yon];
        for (int i = 0; i < N; i++) {
            int s = 0, u = 0;
            for (int j = 0; j < N; j++) {
                if (motor.tahta[i * N + j] != 0) s++;
                if (motor.tahta[j * N + i] != 0) u++;
            }
            for (int j = 0; j < h.length; j += 2) {
                if (by + h[j + 1] == i) s++;
                if (bx + h[j] == i) u++;
            }
            satirDolar[i] = s == N;
            sutunDolar[i] = u == N;
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                birak();
                parmak = e.getPointerId(0);
                basX = fx = e.getX();
                basY = fy = e.getY();
                if (sayfa == OYUN && !motor.bitti && fy > yuvaY - c * .3f && fy < yuvaY + yuvaB + c * .5f) {
                    int i = (int) Math.floor((fx - yuvaX + yuvaAra / 2) / (yuvaG + yuvaAra));
                    if (i >= 0 && i < 3 && motor.parca[i] >= 0) tutulan = i;
                }
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                izle(e, e.findPointerIndex(parmak));
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP:
                if (e.getPointerId(e.getActionIndex()) != parmak) return true;
                // Avuç içi sayılıp iptal edilen parmak hamle yapmasın.
                if (Build.VERSION.SDK_INT >= 33 && (e.getFlags() & MotionEvent.FLAG_CANCELED) != 0) { iptal(); return true; }
                izle(e, e.getActionIndex());
                birakildi();
                return true;
            case MotionEvent.ACTION_UP:
                if (parmak < 0) return true;
                if (sayfa != OYUN) { if (Math.hypot(e.getX() - basX, e.getY() - basY) < c) sayfaDokun(e.getX(), e.getY()); birak(); }
                else if (tutulan < 0) {
                    if (Math.hypot(basX - dugmeX, basY - dugmeY) < dugmeR * 1.3f
                            && Math.hypot(e.getX() - dugmeX, e.getY() - dugmeY) < dugmeR * 1.6f && !motor.bitti) sayfaAc(MENU);
                    birak();
                } else { izle(e, e.findPointerIndex(parmak)); birakildi(); }
                return true;
            case MotionEvent.ACTION_CANCEL:
                iptal();
                return true;
            default:
                return true;
        }
    }

    private void izle(MotionEvent e, int n) {
        if (n < 0 || tutulan < 0) return;
        fx = e.getX(n);
        fy = e.getY(n);
        if (!surukle && Math.hypot(fx - basX, fy - basY) > esik) {
            surukle = true;
            geriT = kutT = 0;  // Kutlama yazısı tahtayı kapatmasın.
        }
        if (surukle) { hedefBul(); invalidate(); }
    }

    private void iptal() {
        if (surukle) geriGonder();
        birak();
        invalidate();
    }

    private void birakildi() {
        int i = tutulan, x = hedefX, y = hedefY;
        boolean s = surukle;
        if (s && x < 0) geriGonder();
        birak();
        if (i >= 0) {
            if (!s) dondur(i);
            else if (x >= 0) yerlestirParca(i, x, y);
        }
        invalidate();
    }

    private void geriGonder() {
        int id = motor.parca[tutulan], yon = motor.yon[tutulan];
        geriYuva = tutulan;
        geriX = fx;
        geriY = parcaY(id, yon) + Sekil.YUK[id][yon] * c / 2;
        geriT = SystemClock.uptimeMillis();
    }
}
