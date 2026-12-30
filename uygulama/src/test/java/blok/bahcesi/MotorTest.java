package blok.bahcesi;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Random;
import org.junit.Test;

public class MotorTest {
    private static final int N = Motor.N;
    private static final int TEK = 0, CUBUK2 = 1, CUBUK3 = 2, CUBUK5 = 4, KARE2 = 5, KARE3 = 6,
        L = 10, T = 12, S = 13,
        ARTI = 15, U = 16, BUYUK_T = 17, W = 18, CAPRAZ = 19, UZUN_L = 20, UZUN_J = 21;

    /** Boş tahta, verilen üç parça (yön 0), verilen hak. */
    private static Motor kur(int hak, int a, int b, int c) {
        Motor m = new Motor(1);
        Arrays.fill(m.tahta, (byte) 0);
        m.hak = hak;
        int[] p = {a, b, c};
        for (int i = 0; i < 3; i++) {
            m.parca[i] = p[i];
            m.basYon[i] = 0;
            m.yon[i] = 0;
        }
        return m;
    }

    private static void satir(Motor m, int y, int bosX) {
        for (int x = 0; x < N; x++) if (x != bosX) m.tahta[y * N + x] = 3;
    }

    private static void sutun(Motor m, int x, int bosY) {
        for (int y = 0; y < N; y++) if (y != bosY) m.tahta[y * N + x] = 2;
    }

    /** Dama gibi: hiçbir sıra dolmaz, yalnız tek kare ve çapraz ikili sığar. */
    private static void dama(Motor m) {
        for (int k = 0; k < N * N; k++) m.tahta[k] = (byte) ((k / N + k % N) % 2);
    }

    private static int doluSayisi(byte[] t) {
        int n = 0;
        for (byte b : t) if (b != 0) n++;
        return n;
    }

    // --- Şekiller ---

    @Test public void sekilTablosuTutarli() {
        int[] kare = {1, 2, 3, 4, 5, 4, 9, 6, 3, 5, 4, 4, 4, 4, 4,
            5, 5, 5, 5, 2, 5, 5};
        int[] bicim = {1, 2, 2, 2, 2, 1, 1, 2, 4, 4, 4, 4, 4, 2, 2,
            1, 4, 4, 4, 2, 4, 4};
        assertEquals(kare.length, Sekil.SAYI);
        assertEquals(Sekil.SAYI, Sekil.RENK.length);
        assertEquals(Sekil.SAYI, Motor.KOLAY.length);
        assertEquals(Sekil.SAYI, Motor.ZOR.length);
        for (int id = 0; id < Sekil.SAYI; id++) {
            assertTrue(Sekil.RENK[id] >= 1 && Sekil.RENK[id] <= 7);
            int farkliBicim = 0;
            for (int d = 0; d < 4; d++) {
                int[] h = Sekil.HUCRE[id][d];
                assertEquals(kare[id] * 2, h.length);
                int minX = 9, minY = 9, maxX = 0, maxY = 0;
                for (int k = 0; k < h.length; k += 2) {
                    minX = Math.min(minX, h[k]);
                    maxX = Math.max(maxX, h[k]);
                    minY = Math.min(minY, h[k + 1]);
                    maxY = Math.max(maxY, h[k + 1]);
                }
                assertEquals(0, minX);
                assertEquals(0, minY);
                assertEquals(Sekil.GEN[id][d], maxX + 1);
                assertEquals(Sekil.YUK[id][d], maxY + 1);
                boolean yeni = true;
                for (int e = 0; e < d; e++) yeni &= !Sekil.ayni(id, d, e);
                if (yeni) farkliBicim++;
            }
            assertEquals("şekil " + id, bicim[id], farkliBicim);
            assertEquals(bicim[id] == 1, Sekil.simetrik(id));
        }
    }

    @Test public void yeniSekillerinDortYonu() {
        String[] arti = {".#./###/.#.", ".#./###/.#.", ".#./###/.#.", ".#./###/.#."};
        yonler(ARTI, arti);
        yonler(U, "#.#/###", "##/#./##", "###/#.#", "##/.#/##");
        yonler(BUYUK_T, "###/.#./.#.", "..#/###/..#", ".#./.#./###", "#../###/#..");
        yonler(W, "#../##./.##", ".##/##./#..", "##./.##/..#", "..#/.##/##.");
        yonler(CAPRAZ, "#./.#", ".#/#.", "#./.#", ".#/#.");
        yonler(UZUN_L, "#./#./#./##", "####/#...", "##/.#/.#/.#", "...#/####");
        yonler(UZUN_J, ".#/.#/.#/##", "#.../####", "##/#./#./#.", "####/...#");
        assertEquals(UZUN_J + 1, Sekil.SAYI);
    }

    private static void yonler(int id, String... cizim) {
        for (int d = 0; d < 4; d++) {
            char[][] c = new char[Sekil.YUK[id][d]][Sekil.GEN[id][d]];
            for (char[] satir : c) Arrays.fill(satir, '.');
            int[] h = Sekil.HUCRE[id][d];
            for (int k = 0; k < h.length; k += 2) c[h[k + 1]][h[k]] = '#';
            StringBuilder s = new StringBuilder();
            for (char[] satir : c) s.append(s.length() > 0 ? "/" : "").append(satir);
            assertEquals("şekil " + id + " yön " + d, cizim[d], s.toString());
        }
    }

    @Test public void donusSaatYonunde() {
        // T: üstte üç, altta orta. Saat yönünde dönünce çıkıntı sola bakar.
        Motor m = kur(3, T, TEK, TEK);
        assertEquals(Motor.DONDU, m.dondur(0));
        assertTrue(m.koy(0, 0, 0));
        int[] dolu = {1, N, N + 1, 2 * N + 1};
        for (int k : dolu) assertNotEquals(0, m.tahta[k]);
        assertEquals(4, doluSayisi(m.tahta));
    }

    // --- Puan ve silme ---

    @Test public void yerlesenKareBirPuan() {
        Motor m = kur(3, KARE3, TEK, TEK);
        assertTrue(m.koy(0, 4, 4));
        assertEquals(54, m.sonPuan);
        assertEquals(54, m.puan);
        assertEquals(0, m.sonSira);
        assertEquals(0, m.sonCarpan);
        assertEquals(0, m.kombo);
        assertEquals(0, m.komboHak);
        assertEquals(-1, m.parca[0]);
        assertEquals(0, doluSayisi(m.silinen));
    }

    @Test public void tekSatirSilinirHakVermez() {
        Motor m = kur(3, TEK, TEK, TEK);
        satir(m, 4, 7);
        m.tahta[0] = 5;
        assertTrue(m.koy(0, 7, 4));
        assertEquals(66, m.sonPuan);
        assertEquals(1, m.sonSira);
        assertEquals(1, m.kombo);
        assertEquals(2, m.komboHak);
        assertEquals(1, m.sonCarpan);
        assertEquals(3, m.hak);
        assertFalse(m.sonHakKazandi);
        assertFalse(m.sonTahtaBos);
        assertEquals(1, doluSayisi(m.tahta));
        assertEquals(N, doluSayisi(m.silinen));
        assertEquals(3, m.silinen[4 * N]);
        assertEquals(Sekil.RENK[TEK], m.silinen[4 * N + 7]);
    }

    @Test public void satirVeSutunBirlikteSilinir() {
        Motor m = kur(3, TEK, TEK, TEK);
        satir(m, 4, 7);
        sutun(m, 7, 4);
        m.tahta[0] = 5;
        assertTrue(m.koy(0, 7, 4));
        assertEquals(2, m.sonSira);
        assertEquals(6 + 240 * 2, m.sonPuan);
        assertEquals(2, m.sonCarpan);
        assertEquals(2 * N - 1, doluSayisi(m.silinen));
        assertEquals(1, doluSayisi(m.tahta));
        assertTrue(m.sonHakKazandi);
        assertEquals(4, m.hak);
    }

    @Test public void besSiraKarePuanlanir() {
        Motor m = kur(0, CUBUK5, TEK, TEK);
        m.basYon[0] = 1;
        m.yon[0] = 1;
        for (int y = 0; y < 5; y++) satir(m, y, 2);
        m.tahta[N * N - 1] = 1;
        assertTrue(m.koy(0, 2, 0));
        assertEquals(5, m.sonSira);
        assertEquals(30 + 1500 * 2, m.sonPuan);
        assertEquals("tek hamlede en çok bir hak", 1, m.hak);
    }

    /** Tahtayı kurup tek kareyle tam olarak sira (0, 1, 2) sıra siler; kombo durumu korunur. */
    private static void hamle(Motor m, int sira) {
        Arrays.fill(m.tahta, (byte) 0);
        if (sira > 0) satir(m, 0, 0);
        if (sira > 1) sutun(m, 0, 0);
        m.tahta[N * N - 1] = 1;
        if (sira > 1) m.tahta[0] = 0;
        for (int i = 0; i < 3; i++) {
            m.parca[i] = TEK;
            m.basYon[i] = m.yon[i] = 0;
        }
        m.bitti = false;
        assertTrue(m.koy(0, 0, 0));
        assertEquals(sira, m.sonSira);
    }

    private static void kombo(Motor m, int kombo, int hak, int carpan) {
        assertEquals("kombo", kombo, m.kombo);
        assertEquals("komboHak", hak, m.komboHak);
        assertEquals("çarpan", carpan, m.sonCarpan);
        assertEquals(6 + 60 * m.sonSira * m.sonSira * carpan, m.sonPuan);
    }

    @Test public void komboArtarVeTavandaKalir() {
        Motor m = kur(3, TEK, TEK, TEK);
        for (int k = 1; k <= 12; k++) {
            hamle(m, 1);
            kombo(m, k, 2, Math.min(k, 8));
        }
        m = kur(3, TEK, TEK, TEK);
        for (int k = 1; k <= 6; k++) {
            hamle(m, 2);
            kombo(m, 2 * k, 2, Math.min(2 * k, 8));
        }
        m = kur(3, TEK, TEK, TEK);
        hamle(m, 1);
        hamle(m, 2);
        kombo(m, 3, 2, 3);
        assertEquals(8, Motor.CARPAN_MAX);
    }

    @Test public void komboSabriIkiBosHamledir() {
        Motor m = kur(3, TEK, TEK, TEK);
        hamle(m, 0);
        kombo(m, 0, 0, 0);
        hamle(m, 2);
        hamle(m, 0);
        kombo(m, 2, 1, 0);
        hamle(m, 0);
        kombo(m, 2, 0, 0);
        hamle(m, 1); // iki boş hamle bozmaz, sabır yenilenir
        kombo(m, 3, 2, 3);
        hamle(m, 0);
        hamle(m, 0);
        kombo(m, 3, 0, 0);
        hamle(m, 0); // üçüncüsü bozar
        kombo(m, 0, 0, 0);
        hamle(m, 1);
        kombo(m, 1, 2, 1);
        m.yeniOyun();
        assertEquals(0, m.kombo);
        assertEquals(0, m.komboHak);
        assertEquals(0, m.sonCarpan);
    }

    @Test public void puanVeKomboTasmaz() {
        Motor m = kur(3, TEK, TEK, TEK);
        m.kombo = Motor.KOMBO_MAX - 1;
        m.komboHak = 2;
        m.puan = Motor.PUAN_MAX - 48;
        for (int k = 0; k < 3; k++) {
            hamle(m, 2);
            assertEquals(6 + 240 * 8, m.sonPuan);
            assertEquals(Motor.KOMBO_MAX, m.kombo);
            assertEquals(Motor.PUAN_MAX, m.puan);
            assertTrue(new Motor(3).yukle(m.kaydet()));
        }
    }

    @Test public void bosTahtaOdulu() {
        Motor m = kur(3, TEK, TEK, TEK);
        satir(m, N - 1, N - 1);
        assertTrue(m.koy(0, N - 1, N - 1));
        assertTrue(m.sonTahtaBos);
        assertEquals(6 + 60 + 600, m.sonPuan);
        assertTrue(m.koy(1, 0, 0));
        assertFalse(m.sonTahtaBos);
        assertEquals(0, doluSayisi(m.silinen));
    }

    @Test public void gecersizHamleDurumuDegistirmez() {
        Motor m = kur(3, KARE2, TEK, TEK);
        m.tahta[0] = 1;
        String once = m.kaydet();
        assertFalse(m.koy(0, 0, 0));
        assertFalse(m.koy(0, N - 1, 5));
        assertFalse(m.koy(0, -1, 5));
        assertFalse(m.koy(0, 5, Integer.MAX_VALUE));
        assertFalse(m.koy(3, 5, 5));
        assertFalse(m.koy(-1, 5, 5));
        assertEquals(once, m.kaydet());
        assertTrue(m.koy(0, 5, 5));
        assertFalse("boş yuva", m.koy(0, 1, 1));
        assertFalse(m.sigarMi(0));
        assertFalse(m.oynanabilir(0));
        assertFalse(m.farkli(0));
        assertEquals(Motor.YOK, m.dondur(0));
        assertEquals("başarısız koy sonucu bozmaz", 24, m.sonPuan);
    }

    // --- Döndürme hakkı ---

    @Test public void onizlemeBedavaYerlestirmeHarcar() {
        Motor m = kur(3, L, L, TEK);
        for (int k = 0; k < 3; k++) {
            assertEquals(Motor.DONDU, m.dondur(0));
            assertTrue(m.farkli(0));
            assertEquals(3, m.hak);
        }
        assertEquals(Motor.DONDU, m.dondur(0));
        assertFalse(m.farkli(0));
        assertTrue(m.koy(0, 0, 0));
        assertFalse(m.sonHakHarcandi);
        assertEquals(3, m.hak);
        m.dondur(1);
        assertTrue(m.koy(1, 5, 5));
        assertTrue(m.sonHakHarcandi);
        assertEquals(2, m.hak);
    }

    @Test public void ikiBicimliParcaIkiDokunustaBasaDoner() {
        for (int id : new int[] {CUBUK3, S}) {
            Motor m = kur(1, id, TEK, TEK);
            assertEquals(Motor.DONDU, m.dondur(0));
            assertTrue(m.farkli(0));
            assertEquals(Motor.DONDU, m.dondur(0));
            assertFalse(m.farkli(0));
            assertTrue(m.koy(0, 0, 0));
            assertEquals(1, m.hak);
        }
    }

    @Test public void simetrikParcaDonmez() {
        Motor m = kur(3, KARE3, TEK, KARE2);
        for (int i = 0; i < 3; i++) assertEquals(Motor.SIMETRIK, m.dondur(i));
        assertEquals(0, m.yon[0]);
    }

    @Test public void bekleyenFarkliHakkiAsamaz() {
        Motor m = kur(1, L, T, CUBUK2);
        assertEquals(Motor.DONDU, m.dondur(0));
        String once = m.kaydet();
        assertEquals(Motor.YOK, m.dondur(1));
        assertEquals(Motor.YOK, m.dondur(2));
        assertEquals(once, m.kaydet());
        assertEquals("zaten farklı olan dönmeye devam eder", Motor.DONDU, m.dondur(0));
        m.dondur(0);
        m.dondur(0);
        assertFalse(m.farkli(0));
        assertEquals(Motor.DONDU, m.dondur(1));
        assertTrue(m.koy(1, 0, 0));
        assertEquals(0, m.hak);
        assertEquals(Motor.YOK, m.dondur(0));
        assertEquals(Motor.YOK, m.dondur(2));
    }

    @Test public void hakTavaniVeAyniHamledeHarcaKazan() {
        Motor m = kur(5, TEK, CUBUK2, TEK);
        satir(m, 0, 0);
        satir(m, 1, 0);
        sutun(m, 0, 0);
        m.tahta[N] = 0;
        m.tahta[(N - 1) * N] = 0;
        // Dik çubuk iki satırı bitirir: önce harcanır, sonra kazanılır.
        assertEquals(Motor.DONDU, m.dondur(1));
        assertTrue(m.koy(1, 0, 0));
        assertEquals(2, m.sonSira);
        assertTrue(m.sonHakHarcandi);
        assertTrue(m.sonHakKazandi);
        assertEquals(5, m.hak);

        m = kur(5, TEK, TEK, TEK);
        satir(m, 4, 7);
        sutun(m, 7, 4);
        assertTrue(m.koy(0, 7, 4));
        assertEquals(5, m.hak);
        assertFalse("tavanda kazanılmaz", m.sonHakKazandi);
    }

    // --- Bitiş ---

    /** Satır 0'da yatay 3'lük tek boşluk kalır; TEK parça sağ alt köşeye konur. */
    private static Motor sonaYakin(int hak, int basYon) {
        Motor m = kur(hak, TEK, CUBUK3, CUBUK3);
        dama(m);
        m.tahta[0] = m.tahta[1] = m.tahta[2] = 0;
        m.tahta[N] = m.tahta[N + 2] = 1;
        m.basYon[1] = m.yon[1] = m.basYon[2] = m.yon[2] = basYon;
        assertTrue(m.koy(0, N - 1, N - 1));
        assertEquals(0, m.sonSira);
        return m;
    }

    @Test public void hakVarsaDondurerekSurer() {
        Motor m = sonaYakin(1, 1);
        assertFalse(m.bitti);
        assertTrue(m.yalnizDondurerek());
        assertFalse(m.sigarMi(1));
        assertTrue(m.oynanabilir(1));
        assertEquals(Motor.DONDU, m.dondur(1));
        assertTrue("önizleme sonucu değiştirmez", m.yalnizDondurerek());
        assertTrue("diğer parça bekliyor olsa da oynanabilir", m.oynanabilir(2));
        assertTrue(m.koy(1, 0, 0));
        assertEquals(0, m.hak);
        assertTrue(m.bitti);
        assertFalse(m.yalnizDondurerek());
    }

    @Test public void hakYoksaBiter() {
        Motor m = sonaYakin(0, 1);
        assertTrue(m.bitti);
        assertFalse(m.oynanabilir(1));
        assertFalse(m.koy(1, 0, 0));
        Motor k = new Motor(9);
        assertTrue(k.yukle(m.kaydet()));
        assertTrue(k.bitti);
        k.yeniOyun();
        assertFalse(k.bitti);
        assertEquals(Motor.HAK_BAS, k.hak);
        assertEquals(0, k.puan);
        baslangicGecerli(k);
    }

    @Test public void baslangicYonundeSigarsaSurer() {
        Motor m = sonaYakin(0, 0);
        assertFalse(m.bitti);
        assertFalse(m.yalnizDondurerek());
    }

    @Test public void yeniUcludeBiriDondurmedenSigar() {
        for (int tohum = 0; tohum < 300; tohum++) {
            Motor m = new Motor(tohum);
            m.parca[0] = TEK;
            m.parca[1] = m.parca[2] = -1;
            m.basYon[0] = m.yon[0] = 0;
            dama(m);
            assertTrue(m.koy(0, 0, 0));
            assertTrue(m.sonYeniUclu);
            assertFalse(m.bitti);
            assertFalse(m.yalnizDondurerek());
        }
    }

    @Test public void kurtarmadaTekKareGelmez() {
        // Damada yalnız tek kare ve çapraz ikili sığar; kurtarma hep çaprazı seçmeli.
        int tekli = 0, kurtarilan = 0;
        for (int tohum = 0; tohum < 2000; tohum++) {
            Motor m = new Motor(tohum);
            m.parca[0] = TEK;
            m.parca[1] = m.parca[2] = -1;
            m.basYon[0] = m.yon[0] = 0;
            dama(m);
            assertTrue(m.koy(0, 0, 0));
            boolean tek = false;
            for (int i = 0; i < 3; i++) tek |= m.parca[i] == TEK;
            if (tek) tekli++;
            else kurtarilan++;
        }
        assertTrue("tek kareli üçlü: " + tekli, tekli < 80);
        assertTrue(kurtarilan > 0);
    }

    /** Boş hücreler birbirine komşu değildir: yalnız tek kare sığar, hiçbir sıra dolmaz. */
    private static void yalnizTekSigar(Motor m) {
        Arrays.fill(m.tahta, (byte) 1);
        for (int y = 0; y < N; y++) m.tahta[y * N + 2 * y % N] = 0;
    }

    @Test public void yalnizTekKareSigarsaKurtarmaYapilmaz() {
        int biten = 0;
        for (int tohum = 0; tohum < 300; tohum++) {
            Motor m = new Motor(tohum);
            m.parca[0] = TEK;
            m.parca[1] = m.parca[2] = -1;
            m.basYon[0] = m.yon[0] = 0;
            yalnizTekSigar(m);
            m.tahta[4] = 0;
            assertTrue(m.koy(0, 4, 0));
            assertTrue(m.sonYeniUclu);
            boolean tek = m.parca[0] == TEK || m.parca[1] == TEK || m.parca[2] == TEK;
            assertEquals(!tek, m.bitti);
            if (m.bitti) biten++;
            Motor k = new Motor(1);
            assertTrue("bu bitmiş oyun kaydı geçerlidir", k.yukle(m.kaydet()));
            assertEquals(m.bitti, k.bitti);
        }
        assertTrue(biten > 250);
    }

    // --- Başlangıç ---

    private static void baslangicGecerli(Motor m) {
        int dolu = doluSayisi(m.tahta);
        assertTrue("dolu " + dolu, dolu * 100 >= 15 * N * N && dolu * 100 <= 22 * N * N);
        for (int j = 0; j < N; j++) {
            int satir = 0, sutun = 0;
            for (int k = 0; k < N; k++) {
                if (m.tahta[j * N + k] != 0) satir++;
                if (m.tahta[k * N + j] != 0) sutun++;
            }
            assertTrue(satir <= N - 2 && sutun <= N - 2);
        }
        for (int i = 0; i < 3; i++) {
            assertTrue(m.sigarMi(i));
            assertFalse(m.farkli(i));
        }
        assertFalse(m.bitti);
        assertEquals(0, m.puan);
        assertEquals(0, m.sonPuan);
        assertEquals(0, m.kombo);
        assertEquals(0, m.komboHak);
        assertEquals(Motor.HAK_BAS, m.hak);
        assertEquals(0, doluSayisi(m.silinen));
    }

    @Test public void baslangicDolgusuKurallaraUyar() {
        assertEquals(9, N);
        boolean[] gorulen = new boolean[N * N + 1];
        java.util.Set<String> tahtalar = new java.util.HashSet<>();
        Motor yukleyen = new Motor(1);
        for (int tohum = 0; tohum < 1500; tohum++) {
            Motor m = new Motor(tohum);
            for (int k = 0; k < 2; k++) {
                baslangicGecerli(m);
                gorulen[doluSayisi(m.tahta)] = true;
                tahtalar.add(Arrays.toString(m.tahta));
                assertTrue(yukleyen.yukle(m.kaydet()));
                m.yeniOyun();
            }
        }
        for (int d = 13; d <= 17; d++) assertTrue("hiç çıkmadı: " + d, gorulen[d]);
        assertTrue(tahtalar.size() > 2990);
    }

    private static int toplamAgirlik(Motor m) {
        int toplam = 0;
        for (int id = 0; id < Sekil.SAYI; id++) toplam += m.agirlik(id);
        return toplam;
    }

    @Test public void zorlukPuanlaArtar() {
        Motor m = new Motor(5);
        int sabit = toplamAgirlik(m);
        double onceki = 0;
        for (int puan = 0; puan <= 2 * Motor.ZIRVE; puan += 40) {
            m.puan = puan;
            assertEquals("puan " + puan, sabit, toplamAgirlik(m));
            double kare = 0;  // Gelen parçanın ortalama büyüklüğü zorluğun ölçüsüdür.
            for (int id = 0; id < Sekil.SAYI; id++) {
                assertTrue(m.agirlik(id) > 0);
                kare += m.agirlik(id) * (Sekil.HUCRE[id][0].length / 2);
            }
            kare /= sabit;
            if (puan > 0 && puan <= Motor.ZIRVE) assertTrue(kare > onceki);
            if (puan > Motor.ZIRVE) assertEquals(onceki, kare, 1e-9);
            onceki = kare;
            assertTrue(m.agirlik(TEK) * 100 <= sabit);
            assertTrue(m.agirlik(U) * 100 <= 2 * sabit);
        }
        m.puan = Motor.PUAN_MAX;
        assertEquals(sabit, toplamAgirlik(m));
        m.yeniOyun();
        assertEquals(Motor.KOLAY[ARTI] * Motor.ZIRVE, m.agirlik(ARTI));
    }

    /** Oyun içinde, verilen puan düzeyinde gelen üçlüler (kurtarma dahil); on binde. */
    private static int[] siklik(int puan) {
        int[] say = new int[Sekil.SAYI];
        int adet = 0;
        Motor m = new Motor(99);
        Random r = new Random(99);
        while (adet < 60000) {
            if (m.bitti) m.yeniOyun();
            m.puan = puan;
            rastgeleHamle(m, r);
            if (!m.sonYeniUclu) continue;
            for (int id : m.parca) say[id]++;
            adet += 3;
        }
        for (int i = 0; i < say.length; i++) say[i] = say[i] * 10000 / adet;
        return say;
    }

    @Test public void sekilSikliklari() {
        int[] bas = siklik(0), son = siklik(Motor.ZIRVE);
        assertTrue("tek kare " + bas[TEK] + " " + son[TEK], bas[TEK] <= 110 && son[TEK] <= 100);
        assertTrue("U " + bas[U] + " " + son[U], bas[U] >= 50 && bas[U] <= 150 && son[U] >= 120 && son[U] <= 250);
        assertTrue("artı " + bas[ARTI] + " " + son[ARTI], bas[ARTI] >= 200 && son[ARTI] > bas[ARTI] && son[ARTI] <= 650);
        assertTrue(son[CAPRAZ] > bas[CAPRAZ] && son[W] > bas[W]);
    }

    // --- Kayıt ---

    private static String imzala(String govde) {
        int h = 17;
        for (int k = 0; k < govde.length(); k++) h = h * 31 + govde.charAt(k);
        return govde + ";" + h;
    }

    /** Geçerli bir kaydın tek alanını değiştirip sağlamayı yeniden hesaplar. */
    private static String degistir(String kayit, int alan, String deger) {
        String[] a = kayit.split(";");
        a[alan] = deger;
        return imzala(String.join(";", Arrays.copyOf(a, a.length - 1)));
    }

    private static void reddet(String s) {
        Motor m = new Motor(77);
        rastgeleHamle(m, new Random(77));
        String once = m.kaydet();
        int puan = m.sonPuan;
        assertFalse(s, m.yukle(s));
        assertEquals(once, m.kaydet());
        assertEquals(puan, m.sonPuan);
    }

    @Test public void kayittanAyniOyunSurer() {
        Motor a = new Motor(5);
        Random r = new Random(5);
        for (int k = 0; k < 12; k++) rastgeleHamle(a, r);
        Motor b = new Motor(6);
        assertTrue(b.yukle(a.kaydet()));
        assertEquals(0, b.sonPuan);
        Random ra = new Random(8), rb = new Random(8);
        for (int k = 0; k < 200 && !a.bitti; k++) {
            assertEquals(a.kaydet(), b.kaydet());
            assertEquals(a.bitti, b.bitti);
            rastgeleHamle(a, ra);
            rastgeleHamle(b, rb);
        }
        assertEquals(a.kaydet(), b.kaydet());
    }

    @Test public void gecersizAlanlarReddedilir() {
        Motor m = kur(1, L, T, TEK);
        String iyi = m.kaydet();
        assertTrue(new Motor(3).yukle(iyi));
        assertTrue("yardımcı doğru imzalıyor", new Motor(3).yukle(degistir(iyi, 1, "2")));

        reddet(null);
        reddet("");
        reddet(";;;;;;;;;;;;;;;;");
        reddet(iyi + " ");
        reddet(iyi + ";0");
        reddet(degistir(iyi, 0, "B1"));
        reddet(degistir(iyi, 0, "B5"));
        reddet(degistir(iyi, 2, "15"));
        for (String h : new String[] {"-1", "6", "+1", "01", "x", "", "99999999999"}) {
            reddet(degistir(iyi, 1, h));
        }
        reddet(degistir(iyi, 2, "-10"));
        reddet(degistir(iyi, 3, "-1"));
        reddet(degistir(iyi, 2, "2147483650"));
        reddet(degistir(iyi, 5, "0"));
        reddet(degistir(iyi, 6, String.valueOf(Sekil.SAYI)));
        reddet(degistir(iyi, 6, "-2"));
        reddet(degistir(iyi, 7, "4"));
        reddet(degistir(iyi, 8, "-1"));
        reddet(degistir(degistir(iyi, 6, "-1"), 7, "1"));

        // Bekleyen farklı sayısı (2) hakkı (1) aşıyor.
        reddet(degistir(degistir(iyi, 8, "1"), 11, "1"));
        // Üç yuva da boş.
        reddet(degistir(degistir(degistir(iyi, 6, "-1"), 9, "-1"), 12, "-1"));

        String bos = iyi.split(";")[15];
        reddet(degistir(iyi, 15, bos.substring(1)));
        reddet(degistir(iyi, 15, "8" + bos.substring(1)));
        reddet(degistir(iyi, 15, "111111111" + bos.substring(N)));
        StringBuilder sutun = new StringBuilder(bos);
        for (int y = 0; y < N; y++) sutun.setCharAt(y * N + 3, '2');
        reddet(degistir(iyi, 15, sutun.toString()));

        // El değmemiş üçlüden hiçbiri sığmıyor: kurala göre oluşamaz.
        Motor d = kur(0, KARE3, KARE3, KARE3);
        dama(d);
        reddet(d.kaydet());
    }

    @Test public void eskiSurumKaydiReddedilir() {
        char[] tahta = new char[100];
        Arrays.fill(tahta, '0');
        String b1 = "B1;3;0;0;12345;2;0;0;5;0;0;7;0;0;" + new String(tahta);
        reddet(imzala(b1));
        reddet(imzala("B2" + b1.substring(2)));
        reddet(imzala("B2;3;0;0;0;12345;2;0;0;5;0;0;7;0;0;" + new String(tahta)));
    }

    /** B2 (kare 10 puan) ve B3 (kare 1 puan) kayıtları aynı oyunu bugünkü puanla (kare 6) açar. */
    @Test public void eskiOlcekliKayitCevrilir() {
        for (int tohum = 0; tohum < 300; tohum++) {
            Motor m = new Motor(tohum);
            Random r = new Random(tohum);
            for (int k = r.nextInt(12); k > 0 && !m.bitti; k--) rastgeleHamle(m, r);
            String yeni = m.kaydet();
            for (String surum : new String[] {"B2", "B3"}) {
                int eskiPuan = m.puan / 6 * (surum.equals("B2") ? 10 : 1);
                String eski = degistir(degistir(yeni, 2, String.valueOf(eskiPuan)), 0, surum);
                Motor n = new Motor(1);
                assertTrue(eski, n.yukle(eski));
                assertEquals(yeni, n.kaydet());
                assertEquals(m.bitti, n.bitti);
                reddet(eski + "1");
                reddet(eski.substring(0, eski.length() - 1));
            }
        }
        String b2 = degistir(degistir(new Motor(4).kaydet(), 2, "150"), 0, "B2"), b3 = degistir(b2, 0, "B3");
        assertTrue(new Motor(1).yukle(b2));
        assertTrue(new Motor(1).yukle(b3));
        reddet(degistir(b2, 2, "155"));
        for (String p : new String[] {"-10", "", "x0", "99999999990"}) {
            reddet(degistir(b2, 2, p));
            reddet(degistir(b3, 2, p));
        }
        for (String s : new String[] {"B2;", "B2;;", "B2;1;2", "B3;", "B3;;"}) reddet(s);
        assertEquals(3366, Motor.puanCevir(561, false));
        assertEquals(3366, Motor.puanCevir(5610, true));
        assertEquals(Motor.PUAN_MAX, Motor.puanCevir(Integer.MAX_VALUE, false));
    }

    /** Boş tahtada verilen puan/kombo/sabır alanlarıyla imzalı kayıt. */
    private static String komboKaydi(int puan, int kombo, int sabir) {
        Motor m = kur(1, L, T, TEK);
        m.puan = puan;
        m.kombo = kombo;
        m.komboHak = sabir;
        return m.kaydet();
    }

    @Test public void komboAlanlariDogrulanir() {
        for (int sabir = 0; sabir <= 2; sabir++) {
            assertTrue(new Motor(3).yukle(komboKaydi(66, 1, sabir)));
        }
        reddet(komboKaydi(66, 1, 3));
        reddet(komboKaydi(66, 1, -1));
        reddet(komboKaydi(66, 0, 1));
        reddet(komboKaydi(600, -1, 0));
        // En ucuz yol: her sıra bir tek kareyle silinir.
        int[][] enAz = {{1, 66}, {2, 192}, {3, 378}, {8, 2208}, {9, 2694}};
        for (int[] e : enAz) {
            Motor m = new Motor(3);
            assertTrue(m.yukle(komboKaydi(e[1], e[0], 2)));
            assertEquals(e[0], m.kombo);
            assertEquals(2, m.komboHak);
            reddet(komboKaydi(e[1] - 6, e[0], 2));
        }
        reddet(komboKaydi(Motor.PUAN_MAX, Motor.KOMBO_MAX + 1, 2));
        reddet(komboKaydi(Motor.PUAN_MAX, Integer.MAX_VALUE, 2));
    }

    @Test public void kesikVeBozukKayitReddedilir() {
        Motor m = new Motor(11);
        Random r = new Random(11);
        for (int k = 0; k < 10; k++) rastgeleHamle(m, r);
        String iyi = m.kaydet();
        for (int k = 0; k < iyi.length(); k++) reddet(iyi.substring(0, k));
        for (int k = 0; k < 5000; k++) {
            StringBuilder s = new StringBuilder(iyi);
            for (int n = 1 + r.nextInt(4); n > 0; n--) {
                int yer = r.nextInt(s.length());
                switch (r.nextInt(3)) {
                    case 0: s.setCharAt(yer, (char) (r.nextInt(10) == 0 ? r.nextInt(65536) : 32 + r.nextInt(95))); break;
                    case 1: s.deleteCharAt(yer); break;
                    default: s.insert(yer, (char) ('0' + r.nextInt(12)));
                }
            }
            if (!s.toString().equals(iyi)) reddet(s.toString());
        }
        // Sağlaması doğru ama alanları rastgele kayıtlar: istisna yok, kabul edilen geçerli.
        for (int k = 0; k < 5000; k++) {
            String s = degistir(iyi, 1 + r.nextInt(14), String.valueOf(r.nextInt(20) - 3));
            Motor y = new Motor(1);
            if (y.yukle(s)) {
                assertEquals(s, y.kaydet());
                degismezler(y);
            }
        }
    }

    // --- Rastgele oyun ---

    private static void rastgeleHamle(Motor m, Random r) {
        if (m.bitti) return;
        while (true) {
            int i = r.nextInt(3);
            for (int d = r.nextInt(4); d > 0; d--) m.dondur(i);
            int x = r.nextInt(N), y = r.nextInt(N);
            if (m.koy(i, x, y)) return;
        }
    }

    private static void degismezler(Motor m) {
        assertTrue(m.hak >= 0 && m.hak <= Motor.HAK_MAX);
        assertTrue(m.kombo >= 0 && m.komboHak >= 0 && m.komboHak <= (m.kombo > 0 ? 2 : 0));
        int bekleyen = 0, adet = 0;
        boolean oynanir = false;
        for (int i = 0; i < 3; i++) {
            if (m.parca[i] >= 0) adet++;
            if (m.farkli(i)) bekleyen++;
            oynanir |= m.oynanabilir(i);
        }
        assertTrue(adet > 0);
        assertTrue(bekleyen <= m.hak);
        assertEquals(!oynanir, m.bitti);
        for (int j = 0; j < N; j++) {
            boolean satir = true, sutun = true;
            for (int k = 0; k < N; k++) {
                satir &= m.tahta[j * N + k] != 0;
                sutun &= m.tahta[k * N + j] != 0;
            }
            assertFalse(satir || sutun);
        }
    }

    @Test public void rastgeleHamlelerdeDegismezler() {
        Motor m = new Motor(2024), kopya = new Motor(1);
        Random r = new Random(2024);
        int silen = 0, biten = 0;
        for (int k = 0; k < 6000; k++) {
            if (m.bitti) {
                biten++;
                m.yeniOyun();
            }
            int puan = m.puan, hak = m.hak, kombo = m.kombo, sabir = m.komboHak, dolu = doluSayisi(m.tahta);
            rastgeleHamle(m, r);
            degismezler(m);
            int fark = doluSayisi(m.tahta) + doluSayisi(m.silinen) - dolu;
            assertTrue(fark >= 1 && fark <= 9);
            int beklenen = fark * 6;
            if (m.sonSira > 0) {
                silen++;
                kombo += m.sonSira >= 2 ? 2 : 1;
                assertEquals(kombo, m.kombo);
                assertEquals(2, m.komboHak);
                assertEquals(Math.min(kombo, 8), m.sonCarpan);
                beklenen += 60 * m.sonSira * m.sonSira * m.sonCarpan + (m.sonTahtaBos ? 600 : 0);
            } else {
                assertEquals(0, m.sonCarpan);
                assertEquals(sabir > 0 ? kombo : 0, m.kombo);
                assertEquals(Math.max(0, sabir - 1), m.komboHak);
            }
            assertEquals(beklenen, m.sonPuan);
            assertEquals(puan + beklenen, m.puan);
            assertEquals(hak - (m.sonHakHarcandi ? 1 : 0) + (m.sonHakKazandi ? 1 : 0), m.hak);
            if (m.sonYeniUclu) assertFalse(m.bitti || m.yalnizDondurerek());
            assertTrue(kopya.yukle(m.kaydet()));
            assertArrayEquals(m.tahta, kopya.tahta);
            assertEquals(m.bitti, kopya.bitti);
        }
        assertTrue(silen > 50 && biten > 50);
    }

    @Test public void ayniTohumAyniOyunVeHerSekilGelir() {
        assertEquals(new Motor(42).kaydet(), new Motor(42).kaydet());
        assertNotEquals(new Motor(0).kaydet(), new Motor(1).kaydet());
        boolean[][] geldi = new boolean[Sekil.SAYI][4];
        Motor m = new Motor(42);
        for (int k = 0; k < 3000; k++) {
            m.yeniOyun();
            for (int i = 0; i < 3; i++) geldi[m.parca[i]][m.basYon[i]] = true;
        }
        for (boolean[] g : geldi) for (boolean b : g) assertTrue(b);
    }
}
