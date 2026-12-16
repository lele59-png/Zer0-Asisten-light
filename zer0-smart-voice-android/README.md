# Zer0 Smart Voice (Android Studio + GitHub Actions APK)

Aplikasi Android lengkap untuk mengawal ESP32 (`Zer0-Voice`) melalui **Bluetooth Classic SPP** dengan kawalan suara offline Bahasa Melayu & English, wake word `"Hey Zer0"` (aktif hanya apabila aplikasi dibuka), dan maklum balas suara `TextToSpeech`.

## Ciri-Ciri Utama
- **Dua Tema Moden**: Hitam-Merah-Putih (`DARK_CRIMSON`) dan Putih-Hijau (`LIGHT_EMERALD`).
- **Wake Word `"Hey Zer0"`**: Hanya aktif semasa aplikasi dibuka (`ON_RESUME` / `ON_PAUSE`), berhenti secara automatik apabila aplikasi ditutup atau diminimumkan.
- **Kawalan Suara Offline (BM & English)**: Menggunakan `SpeechRecognizer` (`EXTRA_PREFER_OFFLINE = true`) dengan sokongan `ms-MY` dan `en-US`.
- **Protokol ESP32 Bluetooth Classic SPP (`00001101-0000-1000-8000-00805F9B34FB`)**:
  - `PING` -> `PONG`
  - `STATUS` -> `Zer0-Voice:READY`
  - `LED1:ON` / `LED1:OFF` (GPIO 23)
  - `LED2:ON` / `LED2:OFF` (GPIO 22)
  - `LED3:ON` / `LED3:OFF` (GPIO 21)
  - `RELAY1:ON` / `RELAY1:OFF` (GPIO 19)
  - `RELAY2:ON` / `RELAY2:OFF` (GPIO 18)
- **Voice Feedback (`TextToSpeech`)**: Pengesahan suara dwibahasa tanpa mencetuskan semula mikrofon.

## Bina APK Menggunakan GitHub Actions
1. Muat naik repositori ini ke GitHub (`git push`).
2. Buka tab **Actions** di repositori GitHub anda.
3. Workflow **Build Zer0 Smart Voice APK** akan menjalankan ujian unit dan membina APK secara automatik.
4. Muat turun artifak **`Zer0-Smart-Voice-Debug-APK`** (`app-debug.apk`) terus ke telefon Android anda.

## Keperluan Offline Voice Pack (Pada Telefon Android)
Untuk pengesanan suara tanpa internet, pastikan pek bahasa offline dipasang pada telefon:
- **Settings -> System / General Management -> Language & input -> Speech -> Offline speech recognition** -> Muat turun **Bahasa Melayu (Malaysia)** dan **English (US)**.
