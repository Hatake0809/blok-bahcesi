package blok.bahcesi;

import android.app.Activity;
import android.content.res.Configuration;
import android.media.AudioManager;
import android.os.Bundle;

public final class Ana extends Activity {
    private OyunGorunumu oyun;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        oyun = new OyunGorunumu(this);
        setContentView(oyun);
    }

    @Override protected void onStart() { super.onStart(); oyun.basla(); }

    @Override protected void onStop() { oyun.dur(); super.onStop(); }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        oyun.temaUygula();
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (!oyun.geri()) super.onBackPressed();
    }
}
