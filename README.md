# F55 SoundLab — 31-Band Pro Equalizer (Galaxy F55 5G • SM-E556B/DS)

Yeh complete Android project aapke **Samsung Galaxy F55 5G (SM-E556B/DS)** ke liye design kiya gaya hai.
Isme **Android `DynamicsProcessing` API** use hui hai jo bina root ke maximum studio-level sound customization deti hai:

- **31-Band ISO Graphic Equalizer** (20 Hz se 20 kHz, ±15 dB, 0.5 dB precision) + **10-Band Quick Mode**
- **Auto-Preamp Anti-Clipping** + Manual Input Gain
- **4-Band Multiband Compressor (MBC)** (Sub-Bass, Low-Mid, Mid-High, Treble)
- **Brickwall Limiter** (distortion rokne ke liye)
- **Bass Boost, Stereo Virtualizer & Loudness Enhancer**
- **Global Output Mix (Session 0)** + Automatic Spotify/YouTube Music/Samsung Music session attach
- **Galaxy F55 5G Presets:** `F55 Speaker+`, `Bass Punch`, `Studio V`, `Vocals`, `Gaming`, `Treble Air`, `Flat` + **Custom Preset Save**
- **Dark AMOLED UI** + Live Frequency Response Curve

## Ready-to-Install `.APK` Kaise Banayein (Bina Android Studio / Heavy Laptop ke)

Is project mein **GitHub Actions** pehle se setup hai (`.github/workflows/build-apk.yml`).

1. **GitHub par Naya Repo Banayein** (phone ya laptop browser se): `F55-SoundLab` (Public ya Private).
2. Is `.zip` ko unzip karke saari files (including `.github` folder!) us repo mein upload / push kar dein.
3. Repo ke **Actions** tab mein jaayein → **Build Galaxy F55 Equalizer APK** automatic start ho jayega (lagbhag 2–3 minute lagega).
4. Green tick aane ke baad workflow par click karein aur niche **Artifacts** se **`F55SoundLab-Equalizer-APK`** download kar lein.
5. Download hui zip ko phone mein extract karein aur `app-debug.apk` install kar lein!

## Galaxy F55 5G par Best Sound ke Liye Settings
- **Settings → Sounds & vibration → Sound quality and effects → Equalizer:** `Normal` par rakhein.
- **App Info → F55 SoundLab → Battery:** `Unrestricted` select karein.
- **Spotify / Music App:** App ke andar wala EQ `Off/Flat` rakhein.
