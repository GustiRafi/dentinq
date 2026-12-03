# PaySound Listener (`gopay-sound-listener`)

Aplikasi Android berbasis **Kotlin & Jetpack Compose** yang mendeteksi notifikasi pembayaran masuk (QRIS, E-Wallet, Mobile Banking, maupun aplikasi kasir kustom) secara real-time, lalu membunyikan nada bel (*chime*) dan membacakan nominal pembayaran melalui **Text-to-Speech (TTS)** — baik langsung di 1 HP maupun melalui mode **Relay 2 HP terenkripsi** (HP Kasir/Listener → HP Speaker).

---

## Fitur Utama

- **3 Mode Operasional Perangkat**:
  - **1 HP (Listener + Speaker)**: Membaca notifikasi pembayaran dan langsung membunyikan suara di HP yang sama.
  - **HP Listener (Kasir)**: Membaca notifikasi pembayaran di HP kasir, lalu mengirim sinyal terenkripsi ke HP Speaker via MQTT (opsional tetap membunyikan suara lokal).
  - **HP Speaker (Penerima)**: Berjalan sebagai *Foreground Service* (`mediaPlayback`) untuk menerima sinyal pembayaran dari HP Listener dan membunyikan suara tanpa perlu akses notifikasi di HP Speaker.
- **Katalog Merchant Lengkap + Aplikasi Kustom**:
  - Mendukung 15+ preset E-Wallet & Bank Indonesia (GoPay, DANA, OVO, ShopeePay, BCA, BRI, Mandiri, BNI, SeaBank, Bank Jago) serta **penambahan aplikasi kustom** apa pun yang terpasang di perangkat.
  - Saat pertama kali di-install, seluruh aplikasi dalam kondisi **nonaktif secara default** sehingga pengguna bebas memilih aplikasi yang ingin didengarkan.
  - Perubahan daftar aplikasi di menu **Aplikasi** (toggle, edit nama/aturan, tambah/hapus app kustom) langsung tersinkron otomatis ke halaman **Beranda**.
- **Parser Notifikasi Cerdas & Anti-Duplikat**:
  - 3 mode filter per aplikasi: `STRICT_INCOMING` (ketat pembayaran masuk), `AMOUNT_ONLY` (semua nominal, abaikan promo), dan `ALL_NOTIFICATIONS`.
  - Filter kata kunci positif/negatif, filter notifikasi berjalan (*ongoing*), batas nominal minimum, jendela anti-duplikat (0–30 detik), serta fitur **Uji Parser** langsung di editor aturan.
- **Audio Bel & Suara TTS yang Dapat Dikustomisasi**:
  - 5 nada bel bawaan (*Classic*, *Modern*, *Coin*, *Soft*, *Alert*) + dukungan **audio kustom (MP3/WAV)** dari penyimpanan perangkat.
  - Pilihan karakter suara TTS, pengaturan kecepatan bicara (*speech rate*), *pitch*, preset/template kalimat (`{merchant}` & `{amount}`), serta opsi naikkan volume media otomatis (*auto boost volume*).
  - Formatter nominal Bahasa Indonesia (`IndonesianNumberFormatter`) untuk pelafalan angka Rupiah yang natural.
- **Riwayat Transaksi & Log Notifikasi Mentah**:
  - Ringkasan total pemasukan & jumlah transaksi harian, pencarian transaksi, serta tombol putar ulang suara (*replay*).
  - Tab **Log Notifikasi** untuk menginspeksi notifikasi mentah yang masuk dan menambahkannya ke daftar aplikasi terpantau dalam 1 ketukan.
- **Dark Mode & Light Mode**:
  - Tema adaptif penuh (termasuk Hero Card, status pill, bottom sheet, dialog, dan system bar) dengan **toggle switch Mode Gelap** di menu Pengaturan (default mengikuti tema sistem).
- **Multibahasa (i18n)**:
  - Mendukung **Bahasa Indonesia**, **English**, dan **Ikuti Sistem** dengan pergantian bahasa instan tanpa perlu restart aplikasi.

---

## Arsitektur & Alur Kerja

```mermaid
flowchart LR
    A[Notifikasi Pembayaran Masuk] --> B[PaymentNotificationListener]
    B --> C[PaymentNotificationParser]
    C -->|Cocok & Lolos Filter| D{AppMode}
    D -->|SINGLE_DEVICE| E[PaymentAnnouncer\nChime + TTS]
    D -->|LISTENER_ONLY| F[PayloadCrypto\nAES-256-GCM]
    F --> G[MqttRelayManager\nTLS MQTT Broker]
    G --> H[SpeakerRelayService\nHP Speaker]
    H --> I[PayloadCrypto Decrypt]
    I --> E
    C --> J[TransactionHistoryStore]
```

---

## Merchant Bawaan

Semua merchant di bawah ini tersedia di [MerchantCatalog.kt](app/src/main/kotlin/com/gustirafi/gopaysoundlistener/parser/MerchantCatalog.kt) dan dalam status **nonaktif secara default** saat install baru:

| Kategori | Merchant | Package Utama |
| :--- | :--- | :--- |
| **E-Wallet** | GoPay Merchant / GoFood | `com.gojek.gopaymerchant`, `com.gobiz.app`, `com.gojek.resto`, `com.gojek.merchant` |
| **E-Wallet** | GoPay / Gojek | `com.gojek.gopay`, `com.gojek.app`, `com.gopay.app` |
| **E-Wallet** | DANA Kasir / Bisnis | `id.dana.kasir`, `id.dana.merchant` |
| **E-Wallet** | DANA | `id.dana` |
| **E-Wallet** | OVO Merchant / GrabMerchant | `com.grab.merchant`, `id.ovo.merchant` |
| **E-Wallet** | OVO | `ovo.id` |
| **E-Wallet** | Shopee Partner | `com.shopeepay.merchant.id`, `com.shopee.merchant.id` |
| **E-Wallet** | ShopeePay / Shopee | `com.shopeepay.id`, `com.shopee.pay.id`, `com.shopee.id` |
| **Bank & QRIS** | BCA mobile | `com.bca` |
| **Bank & QRIS** | myBCA | `com.bca.mybca.omni.android` |
| **Bank & QRIS** | BRImo / BRI | `id.co.bri.brimo`, `id.co.bri.merchant` |
| **Bank & QRIS** | Livin' by Mandiri | `id.bmri.livin`, `id.bmri.livinmerchant` |
| **Bank & QRIS** | wondr / BNI Mobile | `id.co.bni.wondr`, `id.bni.wondr`, `src.com.bni`, `com.bni` |
| **Bank & QRIS** | SeaBank | `id.co.bankbkemobile.digitalbank` |
| **Bank & QRIS** | Bank Jago | `com.jago.digitalBanking` |
| **Kustom** | Aplikasi Kustom | Pilih aplikasi terpasang mana pun melalui tombol **+ Kustom** |

---

## Keamanan & Privasi

- **Enkripsi End-to-End (Relay 2 HP)**: Payload transaksi dienkripsi menggunakan **AES-256-GCM** (`AES/GCM/NoPadding`, IV acak 12-byte, tag 128-bit) dengan kunci yang diturunkan via **SHA-256** dari kombinasi `Room ID` + `PIN` ([PayloadCrypto.kt](app/src/main/kotlin/com/gustirafi/gopaysoundlistener/relay/PayloadCrypto.kt)).
- **Transport TLS**: Koneksi MQTT default menggunakan `ssl://broker.emqx.io:8883` (TLS) dan mendukung konfigurasi **Broker MQTT Kustom** (host, port, TLS, username, password).
- **Penyimpanan Lokal**: Preferensi dan riwayat disimpan lokal di perangkat (`android:allowBackup="false"` di `AndroidManifest.xml`).

---

## Tech Stack & Spesifikasi

- **Bahasa**: Kotlin (JVM Target 17)
- **UI**: Jetpack Compose (BOM `2024.10.01`), Material 3, Material Icons Extended
- **Android SDK**: `minSdk = 26` (Android 8.0), `targetSdk = 35`, `compileSdk = 35`
- **Concurrency & State**: Kotlin Coroutines & `StateFlow`
- **Networking (Relay)**: Eclipse Paho MQTT Client (`org.eclipse.paho.client.mqttv3:1.2.5`)
- **QR Code Pairing**: ZXing Core (`com.google.zxing:core:3.5.3`)
- **Testing**: JUnit 4 + `org.json`

---

## Struktur Proyek

```text
app/src/
├── main/
│   ├── AndroidManifest.xml
│   ├── kotlin/com/gustirafi/gopaysoundlistener/
│   │   ├── MainActivity.kt                     # Entry point, bottom bar, theme & language wrapper
│   │   ├── PaySoundApplication.kt              # Singleton dependencies & mode/service observer
│   │   ├── PaymentNotificationListener.kt      # NotificationListenerService
│   │   ├── NotificationLog.kt                  # In-memory raw notification inspector log
│   │   ├── audio/
│   │   │   ├── IndonesianNumberFormatter.kt    # Konversi nominal Rupiah ke teks bahasa Indonesia
│   │   │   └── PaymentAnnouncer.kt             # Antrean audio Chime + Android TextToSpeech
│   │   ├── data/
│   │   │   ├── AppModels.kt                    # Model data (ThemeMode, AppLanguage, AppMode, dll.)
│   │   │   ├── AppPreferencesRepository.kt     # Persistensi SharedPreferences + StateFlow
│   │   │   └── TransactionHistoryStore.kt      # Penyimpanan riwayat transaksi & statistik harian
│   │   ├── parser/
│   │   │   ├── InstalledAppsHelper.kt          # Daftar aplikasi terpasang & ikon aplikasi
│   │   │   ├── MerchantCatalog.kt              # Katalog aturan merchant bawaan
│   │   │   └── PaymentNotificationParser.kt    # Ekstraksi nominal, keyword filter, & anti-duplikat
│   │   ├── relay/
│   │   │   ├── MqttRelayManager.kt             # Koneksi MQTT async, auto-reconnect, publish/subscribe
│   │   │   └── PayloadCrypto.kt                # Enkripsi/dekripsi AES-256-GCM
│   │   ├── service/
│   │   │   └── SpeakerRelayService.kt          # Foreground service untuk mode HP Speaker
│   │   └── ui/
│   │       ├── components/
│   │       │   ├── MerchantLogo.kt             # Logo merchant & logo aplikasi
│   │       │   └── PairingComponents.kt        # Kartu pairing 2 HP, QR dialog, simulasi pembayaran
│   │       ├── i18n/
│   │       │   └── LocalizationHelper.kt       # ProvideAppLanguage & localized enum helpers
│   │       ├── screens/
│   │       │   ├── HomeScreen.kt               # Beranda (Hero card, live listened apps, recent tx)
│   │       │   ├── AppsScreen.kt               # Kelola merchant & aplikasi kustom
│   │       │   ├── HistoryScreen.kt            # Riwayat transaksi & log notifikasi mentah
│   │       │   └── SettingsScreen.kt           # Pengaturan tema, bahasa, audio, filter, & relay
│   │       └── theme/
│   │           └── PaySoundTheme.kt            # Light/Dark color scheme & komponen UI bersama
│   └── res/
│       ├── drawable/                           # Logo merchant & ikon launcher
│       ├── raw/                                # 5 file audio chime (.wav)
│       ├── values/strings.xml                  # Resource bahasa default (English)
│       ├── values-in/strings.xml               # Resource Bahasa Indonesia
│       └── values/themes.xml                   # AppCompat DayNight NoActionBar theme
└── test/kotlin/com/gustirafi/gopaysoundlistener/
    ├── audio/IndonesianNumberFormatterTest.kt  # Unit test pelafalan angka & template
    ├── parser/PaymentNotificationParserTest.kt # Unit test parsing, filter, dedup, & default rules
    └── relay/PayloadCryptoTest.kt              # Unit test enkripsi & dekripsi AES-256-GCM
```

---

## Memulai (Build & Run)

### Prasyarat
- **JDK 17**
- **Android SDK** (Platform 35 & Build Tools)
- Android Emulator atau perangkat fisik Android 8.0+ (API 26+)

### 1. Build Debug APK
```bash
./gradlew assembleDebug
```
Output APK berada di `app/build/outputs/apk/debug/app-debug.apk`.

### 2. Jalankan Unit Test
```bash
./gradlew testDebugUnitTest
```

### 3. Install & Jalankan di Emulator / Perangkat
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.gustirafi.gopaysoundlistener/.MainActivity
```

---

## Panduan Konfigurasi Awal di Aplikasi

1. **Aktifkan Akses Notifikasi**: Ketuk banner peringatan atau ikon lonceng di kanan atas Beranda → izinkan **PaySound Listener** di *Notification Access* (wajib untuk mode `1 HP` dan `Listener`).
2. **Izinkan Notifikasi & Kecualikan Optimasi Baterai**: Disarankan agar *Foreground Service* (mode `Speaker`) dan pembacaan notifikasi tidak tertunda saat layar mati.
3. **Pilih Aplikasi yang Didengarkan**: Buka tab **Aplikasi**, aktifkan merchant yang digunakan (atau ketuk **+ Kustom** untuk memilih aplikasi lain).
4. **Atur Tema & Bahasa**: Buka tab **Pengaturan → Tampilan & Bahasa** untuk mengganti **Mode Gelap/Terang** atau **Bahasa Aplikasi**.
5. **Uji Suara**: Gunakan tombol **Test Suara** atau **Simulasi** di Beranda untuk memastikan nada bel dan TTS berjalan lancar.

---

## Troubleshooting

- **Suara TTS tidak keluar / bahasa salah**: Pastikan paket suara **Bahasa Indonesia** sudah terpasang di *Pengaturan Android → Text-to-Speech* (bisa diakses lewat menu **Status Izin & Sistem → Cek TTS**).
- **Notifikasi tidak terbaca**:
  1. Pastikan izin **Akses Notifikasi** aktif dan aplikasi target sudah diaktifkan di tab **Aplikasi**.
  2. Cek tab **Riwayat → Log Notifikasi** untuk melihat teks notifikasi mentah yang masuk, lalu sesuaikan kata kunci/mode filter lewat editor aturan merchant dan gunakan tombol **Uji Parser**.
- **Mode 2 HP (Relay) terputus**: Pastikan kode `ROOM:PIN` di kedua HP identik, koneksi internet aktif, dan optimasi baterai dikecualikan di HP Speaker.
