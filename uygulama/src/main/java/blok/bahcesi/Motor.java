package blok.bahcesi;

import java.util.Arrays;

/** Oyun kuralları. Hamle sırasında nesne üretmez; yalnız kaydet/yukle üretir. */
final class Motor {
    static final int N = 9, HAK_BAS = 3, HAK_MAX = 5, CARPAN_MAX = 8;
    static final int YOK = 0, DONDU = 1, SIMETRIK = 2;

    /** Şekillerin gelme ağırlığı (Sekil id sırasıyla): oyunun başında KOLAY, ZIRVE puanından sonra ZOR. İkisinin toplamı eşittir. */
    static final int[] KOLAY = {
        2, 24, 28, 14, 4, 18, 1, 7, 28, 3, 13, 13, 12, 6, 6,
        6, 2, 2, 1, 6, 2, 2
    };
    static final int[] ZOR = {
        1, 17, 21, 11, 5, 13, 3, 9, 20, 5, 11, 11, 11, 8, 8,
        11, 4, 6, 6, 8, 5, 6
    };
    /** Zorluğun en üste çıktığı puan; arada doğrusal artar. */
    static final int ZIRVE = 3000;

    /** Yerleşen her kare, silinen sıra tabanı ve boşalan tahta için puan. */
    static final int KARE_PUAN = 6, SIRA_PUAN = 10 * KARE_PUAN, BOS_PUAN = 100 * KARE_PUAN;

    /** Taşma sınırları: kombo tavanı her zaman puanla tutarlıdır. */
    static final int PUAN_MAX = 2147483640 /* 6'nın katı */, KOMBO_MAX = 1000000;

    /** Silmeyen kaç hamle komboyu bozmaz. */
    private static final int SABIR = 2;
    /** Başlangıç dolgusu sınırları: hücrelerin %15'i (yukarı) ile %22'si (aşağı). */
    private static final int DOLGU_EN_AZ = (15 * N * N + 99) / 100, DOLGU_EN_COK = 22 * N * N / 100;
    private static final int TEK_KARE = 0;
    private static final String SURUM = "B4";

    final byte[] tahta = new byte[N * N];
    final int[] parca = new int[3], basYon = new int[3], yon = new int[3];
    int hak, puan, kombo, komboHak;
    boolean bitti;

    int sonPuan, sonSira, sonCarpan;
    boolean sonHakKazandi, sonHakHarcandi, sonTahtaBos, sonYeniUclu;
    final byte[] silinen = new byte[N * N];

    private long uretec; // xorshift64 durumu, hiçbir zaman 0 değil

    Motor(long tohum) {
        // Yakın tohumlar (0, 1, 2...) benzer oyun üretmesin diye karıştırılır.
        long z = tohum + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        uretec = z == 0 ? 1 : z;
        yeniOyun();
    }

    void yeniOyun() {
        hak = HAK_BAS;
        puan = 0;
        kombo = 0;
        komboHak = 0;
        sonucuSifirla();
        baslangicDolgusu();
        for (int i = 0; i < 3; i++) {
            do {
                rastgeleParca(i);
            } while (!sigarMi(i));
        }
        bitti = bittiMi();
    }

    boolean farkli(int i) {
        return dolu(i) && !Sekil.ayni(parca[i], basYon[i], yon[i]);
    }

    int dondur(int i) {
        if (!dolu(i)) return YOK;
        int id = parca[i];
        if (Sekil.simetrik(id)) return SIMETRIK;
        int yeni = yon[i];
        do {
            yeni = (yeni + 1) & 3;
        } while (Sekil.ayni(id, yeni, yon[i]));
        if (!Sekil.ayni(id, yeni, basYon[i])) {
            int bekleyen = 1;
            for (int j = 0; j < 3; j++) {
                if (j != i && farkli(j)) bekleyen++;
            }
            if (bekleyen > hak) return YOK;
        }
        yon[i] = yeni;
        return DONDU;
    }

    boolean sigar(int i, int x, int y) {
        return dolu(i) && sigar(parca[i], yon[i], x, y);
    }

    boolean sigarMi(int i) {
        return dolu(i) && yerVar(parca[i], yon[i]);
    }

    boolean oynanabilir(int i) {
        if (!dolu(i)) return false;
        if (hak == 0) return yerVar(parca[i], basYon[i]);
        // Bekleyen diğer parçalar bedava geri çevrilebildiği için tek hak yeter.
        for (int d = 0; d < 4; d++) {
            if (yerVar(parca[i], d)) return true;
        }
        return false;
    }

    boolean yalnizDondurerek() {
        return !bitti && !dondurmedenSigan();
    }

    boolean koy(int i, int x, int y) {
        if (bitti || !sigar(i, x, y)) return false;
        sonucuSifirla();

        int id = parca[i];
        int[] h = Sekil.HUCRE[id][yon[i]];
        boya(h, x, y, Sekil.RENK[id]);
        if (farkli(i)) {
            hak--;
            sonHakHarcandi = true;
        }
        parca[i] = -1;
        basYon[i] = 0;
        yon[i] = 0;

        sonPuan = h.length / 2 * KARE_PUAN;
        sonSira = siralariSil();
        if (sonSira > 0) {
            kombo = Math.min(KOMBO_MAX, kombo + (sonSira >= 2 ? 2 : 1));
            komboHak = SABIR;
            sonCarpan = Math.min(CARPAN_MAX, kombo);
            sonPuan += SIRA_PUAN * sonSira * sonSira * sonCarpan;
            sonTahtaBos = tahtaBos();
            if (sonTahtaBos) sonPuan += BOS_PUAN;
            if (sonSira >= 2 && hak < HAK_MAX) {
                hak++;
                sonHakKazandi = true;
            }
        } else if (komboHak > 0) {
            komboHak--;
        } else {
            kombo = 0;
        }
        puan = (int) Math.min(PUAN_MAX, (long) puan + sonPuan);

        if (parca[0] < 0 && parca[1] < 0 && parca[2] < 0) {
            yeniUclu();
            sonYeniUclu = true;
        }
        bitti = bittiMi();
        return true;
    }

    /** Biçim: B2;hak;puan;kombo;komboHak;uretec;3x(parca,basYon,yon);N*N rakam;sağlama */
    String kaydet() {
        StringBuilder s = new StringBuilder(192);
        s.append(SURUM).append(';').append(hak).append(';').append(puan).append(';')
            .append(kombo).append(';').append(komboHak).append(';').append(uretec);
        for (int i = 0; i < 3; i++) {
            s.append(';').append(parca[i]).append(';').append(basYon[i]).append(';').append(yon[i]);
        }
        s.append(';');
        for (int k = 0; k < tahta.length; k++) s.append((char) ('0' + tahta[k]));
        int saglama = saglama(s);
        return s.append(';').append(saglama).toString();
    }

    boolean yukle(String s) {
        if (s == null || s.length() > 300) return false;
        if (s.startsWith("B2;") || s.startsWith("B3;")) s = eskidenCevir(s);
        String[] a = s.split(";", -1);
        if (a.length != 17 || !a[0].equals(SURUM) || a[15].length() != N * N) return false;
        Motor m = new Motor(0);
        try {
            m.hak = Integer.parseInt(a[1]);
            m.puan = Integer.parseInt(a[2]);
            m.kombo = Integer.parseInt(a[3]);
            m.komboHak = Integer.parseInt(a[4]);
            m.uretec = Long.parseLong(a[5]);
            for (int i = 0; i < 3; i++) {
                m.parca[i] = Integer.parseInt(a[6 + i * 3]);
                m.basYon[i] = Integer.parseInt(a[7 + i * 3]);
                m.yon[i] = Integer.parseInt(a[8 + i * 3]);
            }
        } catch (NumberFormatException e) {
            return false;
        }
        for (int k = 0; k < N * N; k++) {
            int renk = a[15].charAt(k) - '0';
            if (renk < 0 || renk > 7) return false;
            m.tahta[k] = (byte) renk;
        }
        // Yeniden yazılan metnin aynı olması hem sağlamayı hem sayı yazımını doğrular.
        if (!m.gecerli() || !m.kaydet().equals(s)) return false;

        System.arraycopy(m.tahta, 0, tahta, 0, tahta.length);
        System.arraycopy(m.parca, 0, parca, 0, 3);
        System.arraycopy(m.basYon, 0, basYon, 0, 3);
        System.arraycopy(m.yon, 0, yon, 0, 3);
        hak = m.hak;
        puan = m.puan;
        kombo = m.kombo;
        komboHak = m.komboHak;
        uretec = m.uretec;
        sonucuSifirla();
        bitti = bittiMi();
        return true;
    }

    /** Eski ölçekteki puanı bugünküne çevirir: B2'de (1.1-1.2) kare 10, B3'te (1.3) kare 1 puandı. */
    static int puanCevir(long puan, boolean b2) {
        return (int) Math.min(PUAN_MAX, (b2 ? puan / 10 : puan) * KARE_PUAN);
    }

    /** B2 ve B3 kaydını bugünkü ölçeğe çevirir. Bozuksa olduğu gibi döner ve sürümü tutmadığı için reddedilir. */
    private static String eskidenCevir(String s) {
        int son = s.lastIndexOf(';');
        String govde = s.substring(0, son);
        String[] a = govde.split(";", -1);
        if (a.length != 16 || !s.substring(son + 1).equals(Integer.toString(saglama(govde)))) return s;
        boolean b2 = a[0].equals("B2");
        int puan;
        try {
            puan = Integer.parseInt(a[2]);
        } catch (NumberFormatException e) {
            return s;
        }
        if (puan < 0 || b2 && puan % 10 != 0) return s;
        a[0] = SURUM;
        a[2] = Integer.toString(puanCevir(puan, b2));
        StringBuilder y = new StringBuilder(192).append(a[0]);
        for (int k = 1; k < a.length; k++) y.append(';').append(a[k]);
        int saglama = saglama(y);
        return y.append(';').append(saglama).toString();
    }

    private boolean gecerli() {
        if (hak < 0 || hak > HAK_MAX || puan < 0 || puan > PUAN_MAX || puan % KARE_PUAN != 0 || uretec == 0) {
            return false;
        }
        if (kombo < 0 || kombo > KOMBO_MAX || komboHak < 0 || komboHak > (kombo > 0 ? SABIR : 0)
                || puan < enAzPuan(kombo)) {
            return false;
        }
        int adet = 0, bekleyen = 0;
        for (int i = 0; i < 3; i++) {
            if (parca[i] == -1) {
                if (basYon[i] != 0 || yon[i] != 0) return false;
                continue;
            }
            if (parca[i] < 0 || parca[i] >= Sekil.SAYI) return false;
            if (basYon[i] < 0 || basYon[i] > 3 || yon[i] < 0 || yon[i] > 3) return false;
            adet++;
            if (farkli(i)) bekleyen++;
        }
        if (adet == 0 || bekleyen > hak) return false;
        for (int j = 0; j < N; j++) {
            if (satirDolu(j) || sutunDolu(j)) return false;
        }
        // El değmemiş üçlüde, tek kare dışında bir şekil sığabiliyorsa biri döndürmeden sığar.
        return adet < 3 || dondurmedenSigan() || siganAgirlik() == 0;
    }

    /** Bu komboya ulaşmanın en ucuz yolu: her seferinde tek kareyle tek sıra silmek. */
    private static long enAzPuan(int kombo) {
        long k = Math.min(kombo, CARPAN_MAX);
        return KARE_PUAN * (long) kombo + SIRA_PUAN / 2 * k * (k + 1) + (long) SIRA_PUAN * CARPAN_MAX * (kombo - k);
    }

    private static int saglama(CharSequence s) {
        int h = 17;
        for (int k = 0; k < s.length(); k++) h = h * 31 + s.charAt(k);
        return h;
    }

    private boolean dolu(int i) {
        return i >= 0 && i < 3 && parca[i] >= 0;
    }

    private boolean sigar(int id, int d, int x, int y) {
        if (x < 0 || y < 0 || x > N - Sekil.GEN[id][d] || y > N - Sekil.YUK[id][d]) return false;
        int[] h = Sekil.HUCRE[id][d];
        for (int k = 0; k < h.length; k += 2) {
            if (tahta[(y + h[k + 1]) * N + x + h[k]] != 0) return false;
        }
        return true;
    }

    private boolean yerVar(int id, int d) {
        for (int y = N - Sekil.YUK[id][d]; y >= 0; y--) {
            for (int x = N - Sekil.GEN[id][d]; x >= 0; x--) {
                if (sigar(id, d, x, y)) return true;
            }
        }
        return false;
    }

    private boolean dondurmedenSigan() {
        for (int i = 0; i < 3; i++) {
            if (parca[i] >= 0 && yerVar(parca[i], basYon[i])) return true;
        }
        return false;
    }

    private boolean bittiMi() {
        return !oynanabilir(0) && !oynanabilir(1) && !oynanabilir(2);
    }

    private boolean satirDolu(int y) {
        for (int x = 0; x < N; x++) {
            if (tahta[y * N + x] == 0) return false;
        }
        return true;
    }

    private boolean sutunDolu(int x) {
        for (int y = 0; y < N; y++) {
            if (tahta[y * N + x] == 0) return false;
        }
        return true;
    }

    private boolean tahtaBos() {
        for (int k = 0; k < tahta.length; k++) {
            if (tahta[k] != 0) return false;
        }
        return true;
    }

    /** Dolu sıraları önce işaretler, sonra birlikte siler; silinen sıra sayısını döndürür. */
    private int siralariSil() {
        int adet = 0;
        for (int j = 0; j < N; j++) {
            if (satirDolu(j)) {
                adet++;
                System.arraycopy(tahta, j * N, silinen, j * N, N);
            }
            if (sutunDolu(j)) {
                adet++;
                for (int y = 0; y < N; y++) silinen[y * N + j] = tahta[y * N + j];
            }
        }
        if (adet > 0) {
            for (int k = 0; k < tahta.length; k++) {
                if (silinen[k] != 0) tahta[k] = 0;
            }
        }
        return adet;
    }

    private void sonucuSifirla() {
        sonPuan = 0;
        sonSira = 0;
        sonCarpan = 0;
        sonHakKazandi = false;
        sonHakHarcandi = false;
        sonTahtaBos = false;
        sonYeniUclu = false;
        Arrays.fill(silinen, (byte) 0);
    }

    private int rastgele(int sinir) {
        uretec ^= uretec << 13;
        uretec ^= uretec >>> 7;
        uretec ^= uretec << 17;
        return (int) ((uretec >>> 33) % sinir);
    }

    /** ilk ve sonrası arasından ağırlıklı şekil seçer. */
    /** Şeklin şu anki puana göre ağırlığı. */
    int agirlik(int id) {
        int p = Math.min(puan, ZIRVE);
        return KOLAY[id] * (ZIRVE - p) + ZOR[id] * p;
    }

    private int rastgeleSekil(int ilk) {
        int toplam = 0, id = ilk;
        for (int k = ilk; k < Sekil.SAYI; k++) toplam += agirlik(k);
        int r = rastgele(toplam);
        while (r >= agirlik(id)) r -= agirlik(id++);
        return id;
    }

    private void rastgeleParca(int i) {
        int id = rastgeleSekil(0);
        yerlestir(i, id, rastgele(4));
    }

    /** Tahtayı temizleyip dağınık gerçek şekillerle doldurur; her sırada en az 2 boşluk kalır. */
    private void baslangicDolgusu() {
        Arrays.fill(tahta, (byte) 0);
        // Hedef tavandan 1 eksik kalır ki 2 karelik şekil her zaman tamamlayabilsin.
        int hedef = DOLGU_EN_AZ + rastgele(DOLGU_EN_COK - DOLGU_EN_AZ), adet = 0;
        while (adet < hedef) {
            int id = rastgeleSekil(TEK_KARE + 1), d = rastgele(4);
            int[] h = Sekil.HUCRE[id][d];
            int x = rastgele(N - Sekil.GEN[id][d] + 1), y = rastgele(N - Sekil.YUK[id][d] + 1);
            if (adet + h.length / 2 > DOLGU_EN_COK || !sigar(id, d, x, y)) continue;
            boya(h, x, y, Sekil.RENK[id]);
            if (siraCokDolu()) boya(h, x, y, 0);
            else adet += h.length / 2;
        }
    }

    private void boya(int[] h, int x, int y, int renk) {
        for (int k = 0; k < h.length; k += 2) {
            tahta[(y + h[k + 1]) * N + x + h[k]] = (byte) renk;
        }
    }

    /** Dolmasına 2'den az kare kalan satır ya da sütun var mı? */
    private boolean siraCokDolu() {
        for (int j = 0; j < N; j++) {
            int satir = 0, sutun = 0;
            for (int k = 0; k < N; k++) {
                if (tahta[j * N + k] != 0) satir++;
                if (tahta[k * N + j] != 0) sutun++;
            }
            if (satir > N - 2 || sutun > N - 2) return true;
        }
        return false;
    }

    private void yeniUclu() {
        for (int i = 0; i < 3; i++) rastgeleParca(i);
        if (!dondurmedenSigan()) siganKoy(rastgele(3));
    }

    /** Tek kare dışında tahtaya sığan (şekil, yön) çiftlerinin toplam ağırlığı. */
    private int siganAgirlik() {
        int toplam = 0;
        for (int k = 4 * (TEK_KARE + 1); k < Sekil.SAYI * 4; k++) {
            if (yerVar(k >> 2, k & 3)) toplam += agirlik(k >> 2);
        }
        return toplam;
    }

    /** Yuvaya, tek kare dışında sığanlar arasından ağırlıklı seçim yapar (sığan yoksa dokunmaz). */
    private void siganKoy(int i) {
        int toplam = siganAgirlik();
        if (toplam == 0) return;
        int r = rastgele(toplam);
        for (int k = 4 * (TEK_KARE + 1); k < Sekil.SAYI * 4; k++) {
            if (!yerVar(k >> 2, k & 3)) continue;
            r -= agirlik(k >> 2);
            if (r < 0) {
                yerlestir(i, k >> 2, k & 3);
                return;
            }
        }
    }

    private void yerlestir(int i, int id, int d) {
        parca[i] = id;
        basYon[i] = d;
        yon[i] = d;
    }
}
