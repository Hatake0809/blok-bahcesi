package blok.bahcesi;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

/** Kısa sesler. Uygulama arka plana geçince bellekten tamamen atılır. */
final class Sesler {
    static final int KOY = 0, DONDUR = 1, SIL = 2, OLMAZ = 3, GOOD = 4, NICE = 5, WELL_DONE = 6,
            GREAT = 7, EXCELLENT = 8, WONDERFUL = 9, AMAZING = 10, FANTASTIC = 11, BRILLIANT = 12,
            PERFECT = 13, NEW_RECORD = 14, GAME_OVER = 15, COMBO = 16;
    private static final int[] DOSYA = {
            R.raw.e_koy, R.raw.e_dondur, R.raw.e_sil, R.raw.e_olmaz, R.raw.s_good, R.raw.s_nice,
            R.raw.s_well_done, R.raw.s_great, R.raw.s_excellent, R.raw.s_wonderful, R.raw.s_amazing,
            R.raw.s_fantastic, R.raw.s_brilliant, R.raw.s_perfect, R.raw.s_new_record, R.raw.s_game_over, R.raw.s_combo};

    private final int[] kimlik = new int[DOSYA.length];
    private SoundPool havuz;
    boolean acik = true;

    void ac(Context c) {
        if (havuz != null || !acik) return;
        havuz = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        for (int i = 0; i < DOSYA.length; i++) kimlik[i] = havuz.load(c, DOSYA[i], 1);
    }

    void kapat() {
        if (havuz != null) { havuz.release(); havuz = null; }
    }

    void cal(int ses) {
        float duzey = ses >= GOOD ? 1f : .65f;  // Efektler konuşmayı bastırmasın.
        if (acik && havuz != null) havuz.play(kimlik[ses], duzey, duzey, ses >= GOOD ? 2 : 1, 0, 1f);
    }
}
