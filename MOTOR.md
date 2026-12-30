# Oyun kuralları ve Motor sözleşmesi

Paket `blok.bahcesi`, saf Java 8 (android.* yok, bağımlılık yok). Hamle sırasında gereksiz nesne üretilmez.

## Kurallar
- Tahta 9x9 (`N` sabitinden türer, kodda 9 yazılmaz). Altta 3 parça; üçü de yerleşince yeni üçlü gelir.
- Yeni oyun dolu başlar: tahtaya tohumlu rastgele gerçek şekillerden dağınık yerleştirilir, hücrelerin yaklaşık %15-22'si dolar. Hiçbir satır/sütun dolu ya da 1 eksikle dolmak üzere olmaz, her başlangıç üçlüsünün üçü de döndürmeden sığar. Bu dolgu puan vermez.
- Zorluk puanla artar: şekil ağırlıkları 0 puanda `KOLAY`, `ZIRVE` (3.000) puanda ve sonrasında `ZOR`, arada doğrusal karışımdır. Yeni oyun hep kolaydan başlar.
- Tek kare parça çok seyrektir (yeni parçaların en çok %1'i) ve "en az biri sığsın" kurtarmasında hiç kullanılmaz.
- Dolan satır ve sütunlar aynı anda silinir (kesişim iki sırada da sayılır).
- Puan: yerleşen her kare 6. L sıra silinirse taban 60*L*L; bu taban kombo çarpanıyla çarpılır. Silme sonunda tahta tamamen boşsa ayrıca +600 (çarpılmaz).
- Kombo: sıra silen her hamle `kombo`yu 1 artırır, L >= 2 olan hamle 2 artırır. Çarpan = artıştan sonraki kombo, en az 1, en çok 8. (İlk hamlede tek sıra: x1. İlk hamlede 2 sıra: x2.)
- Kombo sabrı: silen hamle `komboHak`ı 2 yapar. Silmeyen hamle kombo > 0 iken `komboHak`ı 1 azaltır; 0 iken silmeyen hamle komboyu 0 yapar. Yani arada en çok 2 silmeyen hamle komboyu bozmaz, 3.sü bozar. Kombo 0 iken komboHak 0'dır.
- Döndürme hakkı: başlangıç 3, en çok 5. Tek hamlede L >= 2 ise +1.
- Döndürmek bedava önizlemedir; hak, parça başlangıçtaki biçiminden FARKLI biçimde yerleştirilince 1 azalır (biçim karşılaştırılır: çubuğun 180 derecesi aynı biçimdir).
- Farklı biçimde bekleyen parça sayısı hiçbir zaman hak sayısını aşamaz; aşacaksa `dondur` YOK döner ve durum değişmez.
- Oyun biter: kalan hiçbir parça mevcut haklarla (hak > 0 ise her yönde, hak = 0 ise yalnız başlangıç yönünde) sığmıyorsa.
- Yeni üçlüde, tek kare dışında herhangi bir şekil herhangi bir yönde sığıyorsa en az bir parça döndürmeden sığar.

## API
```java
final class Sekil {               // değişmez tablo
  static final int SAYI;          // şekil sayısı
  static final int[][][] HUCRE;   // [id][yon 0..3] -> {x0,y0,x1,y1,...}, sol üste dayalı, yön saat yönünde 90 derece
  static final int[][] GEN, YUK;  // [id][yon]
  static final int[] RENK;        // [id] -> 1..7, aynı aile aynı renk
  static boolean ayni(int id, int yonA, int yonB); // hücre kümesi aynı mı
  static boolean simetrik(int id);                 // dört yönü de aynı mı
}
final class Motor {
  static final int N = 9, HAK_BAS = 3, HAK_MAX = 5, CARPAN_MAX = 8;
  static final int YOK = 0, DONDU = 1, SIMETRIK = 2;
  final byte[] tahta;             // N*N, indeks y*N+x, 0 boş, 1..7 renk
  final int[] parca, basYon, yon; // 3'er; parca[i] = -1 ise yuva boş
  int hak, puan, kombo, komboHak; boolean bitti;
  // son başarılı koy() sonucu:
  int sonPuan, sonSira, sonCarpan; // kazanılan puan, silinen sıra sayısı, uygulanan çarpan (silme yoksa 0)
  boolean sonHakKazandi, sonHakHarcandi, sonTahtaBos, sonYeniUclu;
  final byte[] silinen;           // N*N, son hamlede silinen hücrelerin eski rengi, diğerleri 0
  int agirlik(int id);            // şeklin şu anki puandaki ağırlığı
  Motor(long tohum);
  void yeniOyun();
  boolean farkli(int i);          // parça başlangıç biçiminden farklı mı
  int dondur(int i);              // saat yönünde bir SONRAKİ FARKLI biçime; DONDU / YOK (hak yetmiyor) / SIMETRIK
  boolean sigar(int i, int x, int y);          // şu anki yönüyle, sol üst (x,y)
  boolean sigarMi(int i);         // mevcut yönüyle tahtada herhangi bir yere
  boolean oynanabilir(int i);     // mevcut haklarla herhangi bir yolla yerleşebilir mi
  boolean yalnizDondurerek();     // oyun bitmedi ama hiçbir parça başlangıç yönüyle sığmıyor
  boolean koy(int i, int x, int y);            // sığmazsa false, durum değişmez
  // Kayıt sürümü B4. B2 (1.1-1.2, kare 10 puan) ve B3 (1.3, kare 1 puan) yüklenirken çevrilir; B1 (10x10) reddedilir.
  String kaydet();                // kısa ASCII metin (rastgele üreteç durumu dahil)
  boolean yukle(String s);        // bozuk/geçersiz/null ise false, durum değişmez, asla istisna atmaz
}
```
