# Blok Bahçesi

A calm block puzzle for Android that I made for my mother. She plays a similar game every day, but it ended whenever a piece fit only if you could turn it. In this one you can.

<img src="images/board.jpg" width="200" alt="9x9 board with four rows one column short of clearing"> <img src="images/preview.jpg" width="200" alt="The rows that will clear light up while a piece is dragged"> <img src="images/perfect.jpg" width="200" alt="Kusursuz! shown after clearing four rows at once"> <img src="images/dark.jpg" width="200" alt="Dark theme">

**[Download the APK](https://github.com/Hatake0809/blok-bahcesi/releases/latest)** (155 KB, Android 5.0 or later)

## How it plays

- Drag the three pieces onto a 9x9 board. Full rows and columns clear.
- Tap a piece to rotate it. A rotation is spent only when the turned piece is placed, so trying costs nothing.
- Clear two or more lines in one move to earn a rotation.
- Consecutive clears build a combo, up to x8.
- Every game starts with a few pieces on the board and gets harder until 3,000 points.
- Praise is spoken in English and written in Turkish, so she picks up a few words while playing: you hear "Perfect!" and read "Kusursuz!".

## Problems and solutions

| Problem | Solution |
|---|---|
| Her phone is short on memory | One custom view, plain Java, no libraries. About 17 MB of RAM on an Android 17 emulator, and no frames are drawn while nothing moves. |
| Long sessions tire the eyes | Muted colors, light and dark themes, no flashing effects. |
| Unlimited rotation would make it too easy | Rotations are limited and earned. I compared rule sets by letting a simple bot play thousands of games. |
| Flat difficulty got boring | Piece odds shift gradually from an easy set to a hard set as the score grows. |
| The first voice sounded robotic | Clips are generated offline with Pocket TTS, checked with Whisper, and shipped as small OGG files. |
| Phones kill apps in the background | The game is saved after every move and continues where it stopped. |

No ads, no internet access, no permissions.

## Build

You need JDK 17 and the Android SDK (platform 37).

```
./gradlew testDebugUnitTest assembleDebug
```

On Windows, keep the project in a path with only ASCII characters.

- `Motor.java`: game rules, no Android code. The rules are written down in [MOTOR.md](MOTOR.md) (Turkish) and covered by 34 tests.
- `OyunGorunumu.java`: drawing and touch
- `araclar/ses_uret.py`: generates the sounds

Code and comments are in Turkish. I wrote the code together with Claude Code.

## Credits

Voices are generated with [Pocket TTS](https://huggingface.co/kyutai/pocket-tts-without-voice-cloning) by Kyutai (CC BY 4.0), using two speakers from the VCTK corpus (CC BY 4.0). The clips were trimmed and leveled. Sound effects are synthesized in code.

## License

The code is released under the [MIT License](LICENSE). The voice clips in `res/raw/s_*.ogg` are covered by the CC BY 4.0 credits above.
