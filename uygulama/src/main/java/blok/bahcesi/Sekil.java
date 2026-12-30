package blok.bahcesi;

/** Değişmez şekil tablosu. Yönler saat yönünde 90'ar derecedir. */
final class Sekil {
    // Satırlar '/' ile ayrılır; '#' dolu hücredir.
    private static final String[] CIZIM = {
        "#",             // 0  tek kare
        "##",            // 1  çubuk 2
        "###",           // 2  çubuk 3
        "####",          // 3  çubuk 4
        "#####",         // 4  çubuk 5
        "##/##",         // 5  kare 2x2
        "###/###/###",   // 6  kare 3x3
        "###/###",       // 7  dikdörtgen 2x3
        "#./##",         // 8  küçük köşe
        "#../#../###",   // 9  büyük köşe
        "#./#./##",      // 10 L
        ".#/.#/##",      // 11 J
        "###/.#.",       // 12 T
        ".##/##.",       // 13 S
        "##./.##",       // 14 Z
        ".#./###/.#.",   // 15 artı
        "#.#/###",       // 16 U (köşeli ayraç)
        "###/.#./.#.",   // 17 büyük T
        "#../##./.##",   // 18 W basamak
        "#./.#",         // 19 çapraz 2
        "#./#./#./##",   // 20 uzun L
        ".#/.#/.#/##",   // 21 uzun J
    };

    static final int SAYI = CIZIM.length;
    static final int[][][] HUCRE = new int[SAYI][4][];
    static final int[][] GEN = new int[SAYI][4];
    static final int[][] YUK = new int[SAYI][4];
    /** 1 kareler, 2 çubuklar, 3 dikdörtgen/artı, 4 köşeler/U, 5 L/J, 6 T, 7 basamaklar (S/Z/W/çapraz). */
    static final int[] RENK = {1, 2, 2, 2, 2, 1, 1, 3, 4, 4, 5, 5, 6, 7, 7, 3, 4, 6, 7, 7, 5, 5};

    /** Hücre kümesinin 5x5'lik bit görüntüsü; biçim karşılaştırması için. */
    private static final int[][] MASKE = new int[SAYI][4];

    static {
        for (int id = 0; id < SAYI; id++) {
            String[] satir = CIZIM[id].split("/");
            int gen = satir[0].length(), yuk = satir.length, adet = 0;
            int[] h = new int[gen * yuk * 2];
            for (int y = 0; y < yuk; y++) {
                for (int x = 0; x < gen; x++) {
                    if (satir[y].charAt(x) == '#') {
                        h[adet++] = x;
                        h[adet++] = y;
                    }
                }
            }
            h = java.util.Arrays.copyOf(h, adet);
            for (int yon = 0; yon < 4; yon++) {
                HUCRE[id][yon] = h;
                GEN[id][yon] = gen;
                YUK[id][yon] = yuk;
                int[] sonraki = new int[adet];
                for (int k = 0; k < adet; k += 2) {
                    MASKE[id][yon] |= 1 << (h[k + 1] * 5 + h[k]);
                    sonraki[k] = yuk - 1 - h[k + 1];
                    sonraki[k + 1] = h[k];
                }
                h = sonraki;
                int g = gen;
                gen = yuk;
                yuk = g;
            }
        }
    }

    private Sekil() {}

    static boolean ayni(int id, int yonA, int yonB) {
        return MASKE[id][yonA] == MASKE[id][yonB];
    }

    static boolean simetrik(int id) {
        return ayni(id, 0, 1) && ayni(id, 0, 2) && ayni(id, 0, 3);
    }
}
