"""Oyunun seslerini üretir: İngilizce kutlamalar (Pocket TTS'in İngilizce modeli, yerel) ve sentezlenen efektler.

pocket-tts, faster-whisper ve scipy kurulu bir Python ile, sırayla çalıştırılır (iki model aynı anda belleğe girmesin diye ayrı adımlar):
    python -B ses_uret.py aday GECICI     her söz için kişi/tohum adayları (wav)
    python -B ses_uret.py tani GECICI     adayları Whisper ile yazıya döker, GECICI/tani.json
    python -B ses_uret.py paket GECICI    en iyi adayları ve efektleri .ogg yapar
    python -B ses_uret.py dogrula GECICI  çıkan .ogg dosyalarını tanır ve ölçer

Model: huggingface.co/kyutai/pocket-tts-without-voice-cloning, languages/english_2026-09 (CC BY 4.0).
"""

import json
import os
import re
import subprocess
import sys
from pathlib import Path

import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, resample_poly, sosfiltfilt

# İkisi de yerel klasör: faster-whisper modeli ve indirilen Pocket TTS dosyaları (model, tokenizer, sesler).
WHISPER = Path(os.environ["BLOK_WHISPER"])
INGILIZCE = Path(os.environ["BLOK_TTS"])
CIKTI = Path(__file__).resolve().parent.parent / "uygulama/src/main/res/raw"
HIZ = 22050
SESLER = ("jane", "mary", "eve", "michael")
ERKEK = "michael"
TOHUMLAR = range(1, 6)
SOZLER = {
    "s_good": "Good!", "s_nice": "Nice!", "s_well_done": "Well done!", "s_great": "Great!",
    "s_excellent": "Excellent!", "s_wonderful": "Wonderful!", "s_amazing": "Amazing!",
    "s_fantastic": "Fantastic!", "s_brilliant": "Brilliant!", "s_perfect": "Perfect!",
    "s_combo": "Combo!", "s_new_record": "New record!", "s_game_over": "Game over.",
}
# Çeşit olsun diye bu sözleri erkek ses söyler; kalanların hepsi tek bir kadın sesidir.
ERKEK_SOZ = {"s_great", "s_amazing", "s_brilliant", "s_combo"}


def aday(gecici: Path) -> None:
    import torch
    from pocket_tts import TTSModel

    import pocket_tts

    torch.set_num_threads(4)
    ayar = (Path(pocket_tts.__file__).parent / "config/english_2026-09.yaml").read_text("utf-8")
    ayar = re.sub(r"(?m)^weights_path:.*$", f"weights_path: {(INGILIZCE / 'model.safetensors').as_posix()}", ayar)
    ayar = re.sub(r"(?m)^weights_path_without_voice_cloning:.*$",
                  f"weights_path_without_voice_cloning: {(INGILIZCE / 'model.safetensors').as_posix()}", ayar)
    ayar = re.sub(r"tokenizer_path:.*", f"tokenizer_path: {(INGILIZCE / 'tokenizer.json').as_posix()}", ayar)
    yol = gecici / "ingilizce.yaml"
    yol.write_text(ayar, "utf-8")
    model = TTSModel.load_model(config=str(yol), temp=0.5)
    for ses in SESLER:
        durum = model.get_state_for_audio_prompt(INGILIZCE / f"{ses}.safetensors")
        for ad, soz in SOZLER.items():
            for tohum in TOHUMLAR:
                torch.manual_seed(tohum)
                dalga = model.generate_audio(durum, soz, frames_after_eos=2).numpy().ravel()
                wavfile.write(gecici / f"{ad}-{ses}-{tohum}.wav", model.sample_rate, dalga.astype(np.float32))
        print(ses, flush=True)


def sec(gecici: Path) -> dict[str, str]:
    """Doğru tanınan ve makul uzunluktaki adaylardan en güvenilir olanı seçer."""
    puan: dict[tuple[str, str], tuple[float, str]] = {}
    for t in json.loads((gecici / "tani.json").read_text("utf-8")):
        ad, ses, _ = t["dosya"].split("-")
        if t["dogru"] and 0.3 <= t["sure"] <= 1.6:
            puan[ad, ses] = max(puan.get((ad, ses), (0.0, "")), (t["guven"], t["dosya"]))
    kadin_soz = [ad for ad in SOZLER if ad not in ERKEK_SOZ]
    kadin = max((s for s in SESLER if s != ERKEK),
                key=lambda s: sum(puan.get((ad, s), (-1, ""))[0] for ad in kadin_soz))
    secim = {}
    for ad in SOZLER:
        sira = [ERKEK, kadin] if ad in ERKEK_SOZ else [kadin, ERKEK]
        secim[ad] = next(puan[ad, s] for s in sira if (ad, s) in puan)
        print(ad, secim[ad], flush=True)
    return {ad: dosya for ad, (_, dosya) in secim.items()}


def _duz(metin: str) -> str:
    return re.sub(r"[^a-z ]", "", metin.lower()).strip()


def _tani(yollar: list[Path]) -> list[dict]:
    # pip ile kurulan CUDA kütüphaneleri Windows'un arama yolunda değil.
    for klasor in (Path(sys.prefix) / "Lib/site-packages/nvidia").glob("*/bin"):
        os.add_dll_directory(str(klasor))
        os.environ["PATH"] = f"{klasor}{os.pathsep}{os.environ['PATH']}"
    from faster_whisper import WhisperModel

    # Ekran kartında birkaç saniye, işlemcide 260 kayıt için yarım saate yakın sürer.
    model = WhisperModel(str(WHISPER), device="cuda", compute_type="int8_float16")
    sonuc = []
    for yol in yollar:
        ham = subprocess.run(["ffmpeg", "-v", "error", "-i", str(yol), "-af", "adelay=300,apad=pad_dur=0.5",
                              "-ac", "1", "-ar", "16000", "-f", "f32le", "-"], capture_output=True, check=True).stdout
        dalga = np.frombuffer(ham, np.float32)
        parcalar = list(model.transcribe(dalga, language="en", beam_size=1, temperature=0,
                                         condition_on_previous_text=False)[0])
        metin = " ".join(p.text.strip() for p in parcalar)
        ad = yol.stem.split("-")[0]
        sonuc.append({"dosya": yol.name, "metin": metin, "dogru": _duz(metin) == _duz(SOZLER[ad]),
                      "guven": round(float(np.exp(np.mean([p.avg_logprob for p in parcalar] or [-9]))), 3),
                      "sure": round(len(dalga) / 16000 - 0.8, 2)})
        print(sonuc[-1], flush=True)
    return sonuc


def tani(gecici: Path) -> None:
    kayit = gecici / "tani.json"
    eski = json.loads(kayit.read_text("utf-8")) if kayit.exists() else []
    bilinen = {s["dosya"] for s in eski}
    yeni = _tani([y for y in sorted(gecici.glob("s_*-*.wav")) if y.name not in bilinen])
    kayit.write_text(json.dumps(eski + yeni, ensure_ascii=False, indent=0), "utf-8")


def _kenar(x: np.ndarray, bas: float, son: float) -> np.ndarray:
    """Tıklama olmasın diye başa ve sona kısa yumuşak geçiş (saniye)."""
    x, b, s = x.copy(), int(bas * HIZ), int(son * HIZ)
    x[:b] *= 0.5 - 0.5 * np.cos(np.linspace(0, np.pi, b))
    x[-s:] *= 0.5 + 0.5 * np.cos(np.linspace(0, np.pi, s))
    return x


def _konusma(yol: Path) -> np.ndarray:
    hiz, ham = wavfile.read(yol)
    x = ham.astype(np.float64)
    x = resample_poly(x, HIZ // 150, hiz // 150)
    x = sosfiltfilt(butter(2, 80, "highpass", fs=HIZ, output="sos"), x)
    kare = HIZ // 100
    guc = np.sqrt((x[:len(x) // kare * kare].reshape(-1, kare) ** 2).mean(1))
    dolu = np.flatnonzero(guc > guc.max() * 0.02)  # -34 dB altı sessizlik sayılır.
    x = x[max(0, dolu[0] - 2) * kare:(dolu[-1] + 5) * kare]
    x = _kenar(x, 0.008, 0.04)
    sesli = guc[guc > guc.max() * 0.1]
    x *= 10 ** (-19 / 20) / np.sqrt((sesli ** 2).mean())  # Konuşulan kısmın düzeyi -19 dBFS
    return x * min(1, 0.75 / np.abs(x).max())


def _vurus(frekans: float, sure: float, sonum: float, kisimlar) -> np.ndarray:
    """Tahta/marimba vuruşu: (kat, güç, sönüm hızı) kısımlarının toplamı."""
    t = np.arange(int(sure * HIZ)) / HIZ
    return sum(g * np.sin(2 * np.pi * frekans * k * t) * np.exp(-t * h / sonum) for k, g, h in kisimlar)


def _efektler() -> dict[str, np.ndarray]:
    """Enerji 200-1600 Hz arasında: küçük hoparlörde duyulur, tiz olmaz."""
    uret = np.random.default_rng(7)
    koy = _vurus(330, 0.08, 0.018, [(1, 1, 1), (2.4, 0.4, 2)])
    darbe = sosfiltfilt(butter(2, [300, 1500], "bandpass", fs=HIZ, output="sos"), uret.normal(size=len(koy)))
    koy += 0.5 * darbe / np.abs(darbe).max() * np.exp(-np.arange(len(koy)) / HIZ / 0.006)
    t = np.arange(int(0.07 * HIZ)) / HIZ
    dondur = np.sin(2 * np.pi * (420 * t + 1500 * t ** 2)) * np.sin(np.pi * t / t[-1]) ** 2
    sil = np.zeros(int(0.45 * HIZ))
    for i, nota in enumerate((392.0, 493.88, 587.33, 783.99)):  # Sol, si, re, sol
        bas = int(i * 0.07 * HIZ)
        sil[bas:] += _vurus(nota, 0.45, 0.09, [(1, 1, 1), (3.9, 0.08, 4)])[:len(sil) - bas]
    olmaz = _vurus(196, 0.12, 0.05, [(1, 1, 1), (2, 0.45, 1.2), (3, 0.15, 1.6)])
    tepe = {"e_koy": 0.32, "e_dondur": 0.16, "e_sil": 0.26, "e_olmaz": 0.24}
    ham = {"e_koy": koy, "e_dondur": dondur, "e_sil": sil, "e_olmaz": olmaz}
    ham = {ad: _kenar(x, 0.003, len(x) / HIZ * 0.3) for ad, x in ham.items()}
    return {ad: x / np.abs(x).max() * tepe[ad] for ad, x in ham.items()}


def paket(gecici: Path) -> None:
    CIKTI.mkdir(parents=True, exist_ok=True)
    dalgalar = {ad: _konusma(gecici / dosya) for ad, dosya in sec(gecici).items()} | _efektler()
    for ad, x in dalgalar.items():
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(HIZ), "-ac", "1", "-i", "-",
                        "-map_metadata", "-1", "-c:a", "libvorbis", "-q:a", "5", str(CIKTI / f"{ad}.ogg")],
                       input=x.astype(np.float32).tobytes(), check=True)


def dogrula(gecici: Path) -> None:
    yollar = sorted(CIKTI.glob("*.ogg"))
    tanilar = {t["dosya"]: t for t in _tani([y for y in yollar if y.stem in SOZLER])}
    for yol in yollar:
        bilgi = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=codec_name,channels,sample_rate,duration",
                                "-of", "csv=p=0", str(yol)], capture_output=True, text=True, check=True).stdout.strip()
        ham = subprocess.run(["ffmpeg", "-v", "error", "-i", str(yol), "-f", "f32le", "-"], capture_output=True, check=True)
        x = np.frombuffer(ham.stdout, np.float32)
        tepe, rms = (20 * np.log10(v) for v in (np.abs(x).max(), np.sqrt((x ** 2).mean())))
        t = tanilar.get(yol.name, {})
        print(yol.name, bilgi, f"{len(x) / HIZ * 1000:.0f} ms", f"{yol.stat().st_size} B", f"tepe {tepe:.1f} rms {rms:.1f} dBFS",
              t.get("metin", "-"), t.get("dogru", ""), t.get("guven", ""), sep=" | ")
    print("Toplam", sum(y.stat().st_size for y in yollar), "bayt,", len(yollar), "dosya")


if __name__ == "__main__":
    klasor = Path(sys.argv[2])
    klasor.mkdir(parents=True, exist_ok=True)
    {"aday": aday, "tani": tani, "paket": paket, "dogrula": dogrula}[sys.argv[1]](klasor)
