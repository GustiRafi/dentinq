# dentinq

> **Payment has a sound.**

Aplikasi Android ringan (**2.1 MB** release APK) berbasis **Kotlin & Jetpack Compose** yang mendeteksi notifikasi pembayaran masuk (QRIS, E-Wallet, Mobile Banking, maupun aplikasi kasir kustom) secara real-time, lalu membunyikan nada bel (*chime*) dan membacakan nominal pembayaran melalui **Text-to-Speech (TTS)** — baik langsung di **1 HP** maupun melalui mode **Relay 2 HP terenkripsi** (HP Kasir/Listener → 1 atau lebih HP Speaker).

- **Application ID / Package**: `com.gustirafi.dentiq`
- **Minimum SDK**: Android 8.0 (API 26) • **Target / Compile SDK**: Android 15 (API 35)
- **Ukuran Release**: **2.1 MB** APK (`app-release.apk`) • **4.4 MB** AAB (`app-release.aab`, termasuk `proguard.map`)

---

## Fitur Utama

### 1. Tiga Mode Operasional Perangkat & Multi-Cabang
- **1 HP (`SINGLE_DEVICE`)**: Membaca notifikasi pembayaran dan langsung membunyikan suara di HP yang sama.
- **HP Kasir / Pengirim (`LISTENER_ONLY`)**: Membaca notifikasi pembayaran di HP kasir, mengenkripsi payload, lalu mengirimkannya ke HP Speaker via MQTT. Menampilkan kode `ROOM:PIN` (salin & QR Code), tombol **Kode Baru**, serta **jumlah & nama perangkat Speaker yang sedang terhubung secara real-time**.
- **HP Speaker / Pengeras Suara (`SPEAKER_ONLY`)**: Berjalan sebagai *Foreground Service* (`mediaPlayback`) untuk menerima sinyal pembayaran tanpa perlu izin baca notifikasi. Langsung menampilkan input `ROOM:PIN` (kosong secara default), otomatis menyembunyikan input saat sudah terhubung dengan tombol **Ganti Kode**, serta menyembunyikan tab **Aplikasi** secara otomatis.
- **Multi-Cabang & Speaker Outlet**: 1 HP Owner dapat mengelola beberapa cabang sekaligus, masing-masing dengan **kode `ROOM:PIN` & QR pribadi** (enkripsi AES-256-GCM terpisah antar cabang). Transaksi otomatis dirutekan berdasarkan **kata kunci outlet** dan/atau **aplikasi pembayaran khusus** (`BranchRouter`), dilengkapi status speaker online/offline per cabang, tombol **Tes Cabang**, serta **auto-fallback** ke HP Owner jika speaker cabang sedang offline.

### 2. Katalog Merchant Lengkap, Ikon Dinamis & Aplikasi Kustom
- Mendukung **15+ preset E-Wallet & Bank Indonesia** (GoPay, DANA, OVO, ShopeePay, BCA, BRI, Mandiri, BNI, SeaBank, Bank Jago) ditambah **aplikasi kustom** apa pun yang terpasang di perangkat.
- **Ikon Aplikasi Asli & Status Instalasi**: Otomatis memuat ikon dari aplikasi yang terpasang di perangkat (tanpa menyimpan aset logo merek pihak ketiga di APK). Aplikasi yang belum terpasang menampilkan fallback inisial, keterangan *"Belum terinstall"* berwarna merah, dan toggle nonaktif.
- Saat pertama kali di-install, seluruh aplikasi dalam status **nonaktif secara default** sehingga pengguna bebas memilih aplikasi yang ingin didengarkan.
- Perubahan di tab **Aplikasi** (toggle aktif/nonaktif, edit nama/aturan, tambah/hapus app kustom) langsung tersinkron secara real-time ke halaman **Beranda**.

### 3. Parser Notifikasi Cerdas & Anti-Duplikat
- **3 mode filter per aplikasi**:
  - `STRICT_INCOMING`: Wajib cocok kata kunci masuk, tanpa kata promo/keluar, dan memiliki nominal.
  - `AMOUNT_ONLY`: Membaca notifikasi apa pun yang memiliki nominal uang dan tidak mengandung kata negatif.
  - `ALL_NOTIFICATIONS`: Membaca seluruh notifikasi dari aplikasi target (cocok untuk aplikasi kasir khusus).
- Mendukung format nominal standar (`Rp 50.000`, `IDR 75,000.00`) maupun **nominal ringkas** (`50rb`, `50 ribu`, `25k`, `1,2jt`, `1.5 juta`) serta **ekstraksi nama pengirim (`{sender}`)** otomatis dari notifikasi (`dari`/`from`/`oleh`).
- Filter kata kunci positif/negatif, filter notifikasi berjalan (*ongoing*), batas nominal minimum, jendela anti-duplikat (0–30 detik), serta fitur **Uji Parser** langsung di dialog editor aturan.

### 4. Audio Bel, TTS, Jam Tenang & Hari Libur
- **5 nada bel bawaan** (*Classic*, *Modern*, *Coin*, *Soft*, *Alert* dalam format `.m4a` AAC) + dukungan **file audio kustom (MP3/WAV/M4A)** dari penyimpanan HP.
- Pengaturan karakter suara TTS, kecepatan bicara (*speech rate*), *pitch*, preset/template kalimat (`{merchant}`, `{amount}`, `{sender}` termasuk preset **Dengan Pengirim**), **Ulangi Pengumuman (1× / 2×)**, serta **Naikkan Volume Otomatis** (*auto boost volume*).
- **Pelafalan Nama Merchant Cerdas**: Otomatis menyingkat nama merchant bergaris miring (mis. `GoPay Merchant / GoFood` → `GoPay Merchant`), sedangkan nama seperti `Bank Jago` tetap dibacakan utuh.
- **Jam Tenang & Hari Libur**: Atur rentang jam bisu harian (mendukung lintas hari seperti `21:00–06:00` via Material 3 `TimePicker` dial/ketik) serta pilih **Hari Libur (Bisu Seharian)** (`Sen`–`Min`). Pembayaran masuk tetap tersimpan di Riwayat tanpa membunyikan suara.
- **Auto Pause Musik & Video** (aktif secara default): menggunakan `AudioManager.AUDIOFOCUS_GAIN_TRANSIENT` agar pemutar musik/video (YouTube, Spotify, TikTok, dll.) otomatis jeda saat suara pembayaran berbunyi lalu lanjut kembali setelah selesai.
- **Toggle Play / Stop** di seluruh kartu & tombol pemutar suara (Beranda, Riwayat, dan Pengaturan): klik saat diam untuk memutar, klik lagi saat sedang berbunyi untuk langsung berhenti.
- Pelafalan angka Rupiah natural dalam Bahasa Indonesia lewat [IndonesianNumberFormatter.kt](app/src/main/kotlin/com/gustirafi/dentiq/audio/IndonesianNumberFormatter.kt).

### 5. Riwayat GZIP, Export CSV/JSON, Backup Pindah HP & Onboarding
- **Riwayat Transaksi Terkompresi (GZIP)**: Disimpan di `payment_history.json.gz` hingga **3.000 transaksi / retensi 60 hari**, dilengkapi filter tanggal (*Hari Ini*, *7 Hari Terakhir*, *Bulan Ini*, *Bulan Lalu*, *Semua*), pencarian, ringkasan pemasukan sesuai filter, konfirmasi hapus riwayat, serta putar/hentikan ulang suara.
- **Export Laporan (CSV & JSON)**: Export riwayat transaksi terfilter melalui Android Storage Access Framework (`HistoryExporter.kt`).
- **Backup & Pulihkan Lokal (`.dentiq`)**: Cadangkan seluruh pengaturan (aturan merchant + app kustom, audio, jam tenang & hari libur, filter, pairing relay, tema, bahasa) beserta riwayat transaksi ke satu file `.dentiq` terkompresi GZIP untuk dipindah saat ganti HP (`AppBackupManager.kt`).
- **Onboarding 3 Langkah & Tentang/Privasi**: Panduan awal pilihan bahasa/mode & izin Akses Notifikasi saat pertama kali buka (dapat diputar ulang dari *Pengaturan → Tentang & Privasi*).
- **Ketahanan Latar Belakang (OEM Guard)**: Dilengkapi `ListenerGuardJob` (*JobScheduler* periodik tiap 15 menit yang memanggil `NotificationListenerService.requestRebind()`) dan `ListenerBootReceiver` (`BOOT_COMPLETED` & `MY_PACKAGE_REPLACED`).
- **Dark Mode, Light Mode & Multibahasa (i18n)**: Tema adaptif penuh serta pergantian bahasa instan (**Bahasa Indonesia**, **English**, **Ikuti Sistem**) tanpa restart aplikasi.

---

## Arsitektur & Alur Kerja

```mermaid
flowchart LR
    A[Notifikasi Pembayaran Masuk] --> B[PaymentNotificationListener]
    B --> C[PaymentNotificationParser]
    C -->|Cocok & Lolos Filter| D{AppMode}
    D -->|SINGLE_DEVICE| E[PaymentAnnouncer\nAudioFocus + Chime + TTS]
    D -->|LISTENER_ONLY| F[PayloadCrypto v2\nPBKDF2 + AES-256-GCM + AAD]
    F --> G[MqttRelayManager\nTLS + Opaque Topic v2]
    G --> H[SpeakerRelayService\nHP Speaker]
    H --> I[PayloadCrypto Decrypt\n& Verify AAD]
    I --> E
    H -.->|Encrypted Retained Presence + LWT| G
    G -.->|Live Speaker Count| D
    C --> J[TransactionHistoryStore]
```

---

## Keamanan & Privasi

Arsitektur relay 2 HP dirancang agar aman meskipun memakai broker MQTT publik secara default (`ssl://broker.emqx.io:8883`):

| Lapisan | Implementasi |
| :--- | :--- |
| **Transport Encryption** | TLS (`ssl://`, port `8883`) antara perangkat dan broker MQTT. |
| **Key Derivation (KDF)** | **PBKDF2WithHmacSHA256** (60.000 iterasi, key 256-bit, di-cache di memori) dari `Room ID` + **PIN 8 digit**. |
| **Payload Encryption** | **AES-256-GCM** (`AES/GCM/NoPadding`, IV acak 12-byte, tag 128-bit) dengan **AAD** terikat ke `roomId` dan `purpose` (`payments` / `presence`) untuk mencegah replay antar-room atau antar-topik ([PayloadCrypto.kt](app/src/main/kotlin/com/gustirafi/dentiq/relay/PayloadCrypto.kt)). |
| **Opaque MQTT Topics** | Topik menggunakan hash token 32-hex (`paysound/v2/{sha256_token}/payments` & `.../presence/{clientId}`) sehingga `Room ID` tidak pernah terekspos di broker publik. |
| **Encrypted Presence + LWT** | Nama perangkat speaker dienkripsi dengan AES-256-GCM; presence palsu tanpa PIN otomatis ditolak. *Last Will & Testament (LWT)* otomatis membersihkan status saat speaker offline. |
| **Anti-Replay** | Menolak pesan berusia > 10 menit dan menduplikasi filter berdasarkan `eventId`. |
| **Custom Broker & Privasi Lokal** | Mendukung broker MQTT pribadi (host, port, TLS, username, password). Data lokal tidak di-backup ke cloud (`android:allowBackup="false"`). |

---

## Merchant Bawaan

Seluruh aturan merchant bawaan berada di [MerchantCatalog.kt](app/src/main/kotlin/com/gustirafi/dentiq/parser/MerchantCatalog.kt) dan berstatus **nonaktif secara default** saat install baru:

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

## Tech Stack & Optimasi Build

- **Bahasa**: Kotlin (JVM Target 17)
- **UI**: Jetpack Compose (BOM `2024.10.01`), Material 3, Material Icons Extended (tree-shaken oleh R8)
- **State & Async**: Kotlin Coroutines & `StateFlow`
- **MQTT Client**: Eclipse Paho MQTTv3 (`1.2.5`)
- **QR Code**: ZXing Core (`3.5.3`)
- **Testing**: JUnit 4 + `org.json`
- **Optimasi Ukuran & Aset ([app/build.gradle.kts](app/build.gradle.kts) & [app/proguard-rules.pro](app/proguard-rules.pro))**:
  - `isMinifyEnabled = true` & `isShrinkResources = true` pada build `release`
  - `resourceConfigurations += listOf("en", "in")` untuk membuang 80+ locale library tidak terpakai
  - Konversi aset: `logo_dentinq.webp` (`7.9 KB`) & 5 audio chime `.m4a` AAC 96 kbps (`~50 KB` total)
  - Hasil: **2.1 MB** release APK (turun dari debug APK ~19 MB) & **4.4 MB** release AAB (sudah termasuk `proguard.map`)

---

## Struktur Proyek

```text
app/
├── build.gradle.kts                            # Konfigurasi SDK, dependencies, R8 & resource shrinking
├── proguard-rules.pro                          # Keep rules untuk Paho MQTT, ZXing, & komponen Android
└── src/
    ├── main/
    │   ├── AndroidManifest.xml                 # Permissions, TTS_SERVICE & launcher queries, services
    │   ├── kotlin/com/gustirafi/dentiq/
    │   │   ├── MainActivity.kt                 # Entry point, bottom bar dinamis, theme & i18n wrapper
    │   │   ├── PaySoundApplication.kt          # Dependency graph & observer mode/relay service
    │   │   ├── PaymentNotificationListener.kt  # NotificationListenerService
    │   │   ├── audio/
    │   │   │   ├── IndonesianNumberFormatter.kt# Pelafalan nominal Rupiah Bahasa Indonesia
    │   │   │   └── PaymentAnnouncer.kt         # AudioFocus (auto-pause), Chime MediaPlayer, TTS, toggle play/stop
    │   │   ├── data/
    │   │   │   ├── AppBackupManager.kt         # Export & restore backup lokal terkompresi GZIP (.dentiq)
    │   │   │   ├── AppModels.kt                # ThemeMode, AppLanguage, AppMode, AudioConfig, RelayConfig, dll.
    │   │   │   ├── AppPreferencesRepository.kt # SharedPreferences + StateFlow & 8-digit PIN generator
    │   │   │   ├── HistoryExporter.kt          # Export riwayat transaksi ke CSV & JSON via SAF
    │   │   │   └── TransactionHistoryStore.kt  # Riwayat GZIP (3.000 tx / 60 hari) & filter tanggal
    │   │   ├── parser/
    │   │   │   ├── InstalledAppsHelper.kt      # Daftar aplikasi terpasang & loader ikon
    │   │   │   ├── MerchantCatalog.kt          # Katalog aturan merchant bawaan (default nonaktif)
    │   │   │   └── PaymentNotificationParser.kt# Ekstraksi nominal (termasuk 50rb/1,2jt), {sender}, & dedup
    │   │   ├── relay/
    │   │   │   ├── MqttRelayManager.kt         # MQTT async, multi-branch routing, presence + LWT, & offline fallback
    │   │   │   └── PayloadCrypto.kt            # PBKDF2 + AES-256-GCM + AAD + opaque topic token
    │   │   ├── service/
    │   │   │   ├── ListenerBootReceiver.kt     # Auto-rebind & restart layanan setelah reboot/update
    │   │   │   ├── ListenerGuard.kt            # Penjadwalan JobScheduler & requestRebind listener
    │   │   │   ├── ListenerGuardJob.kt         # Periodic JobService (15 menit) untuk ketahanan OEM
    │   │   │   └── SpeakerRelayService.kt      # Foreground service mediaPlayback (bilingual notification)
    │   │   └── ui/
    │   │       ├── components/
    │   │       │   ├── BranchManagementSheet.kt# Kelola cabang/outlet, QR per cabang, status online, & tes suara
    │   │       │   ├── MerchantLogo.kt         # Logo merchant & logo dentinq
    │   │       │   └── PairingComponents.kt    # Kartu pairing Listener/Speaker, QR dialog, simulasi
    │   │       ├── i18n/
    │   │       │   └── LocalizationHelper.kt   # ProvideAppLanguage, LocalAppLanguage, & enum helpers
    │   │       ├── screens/
    │   │       │   ├── HomeScreen.kt           # Beranda (Hero card, live listened apps, recent tx)
    │   │       │   ├── AppsScreen.kt           # Kelola merchant & aplikasi kustom
    │   │       │   ├── HistoryScreen.kt        # Riwayat transaksi, filter tanggal, export CSV/JSON, & replay
    │   │       │   ├── OnboardingScreen.kt     # Panduan setup awal 3 langkah
    │   │       │   └── SettingsScreen.kt       # Tema, bahasa, audio, cabang, jam tenang & libur, backup, & tentang
    │   │       └── theme/
    │   │           └── PaySoundTheme.kt        # Light/Dark color scheme, ExtraColors, CleanBottomSheet
    │   └── res/
    │       ├── drawable/                       # Logo dentinq (.webp)
    │       ├── raw/                            # 5 file audio chime (.m4a)
    │       ├── values/strings.xml              # Resource bahasa default (English)
    │       ├── values-in/strings.xml           # Resource Bahasa Indonesia
    │       └── values/themes.xml               # AppCompat DayNight NoActionBar theme
    └── test/kotlin/com/gustirafi/dentiq/
        ├── audio/IndonesianNumberFormatterTest.kt
        ├── data/AppBackupManagerTest.kt
        ├── data/BranchRouterTest.kt
        ├── data/HistoryAndQuietHoursTest.kt
        ├── parser/PaymentNotificationParserTest.kt
        └── relay/PayloadCryptoTest.kt
```

---

## Memulai (Build, Test & Run)

### Prasyarat
- **JDK 17**
- **Android SDK** (Platform 35 & Build Tools)
- Android Emulator atau perangkat fisik Android 8.0+ (API 26+)

### 1. Jalankan Unit Test
```bash
./gradlew testDebugUnitTest
```

### 2. Build Release APK & App Bundle (AAB)
```bash
./gradlew assembleRelease bundleRelease
```
Output:
- APK (`2.1 MB`): `app/build/outputs/apk/release/app-release.apk`
- AAB (`4.4 MB`): `app/build/outputs/bundle/release/app-release.aab`

> **Release Signing (Play Store)**: Jika file `keystore.properties` tersedia di root proyek (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), build `release` otomatis memakai upload keystore tersebut; jika belum ada, fallback ke `debug` keystore. File `*.jks`, `*.keystore`, dan `/keystore.properties` sudah di-ignore di `.gitignore`.

### 3. Build Debug APK (untuk pengembangan)
```bash
./gradlew assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### 4. Install & Jalankan via ADB
```bash
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell am start -n com.gustirafi.dentiq/.MainActivity
```

---

## Panduan Konfigurasi Awal

1. **Aktifkan Akses Notifikasi**: Ketuk banner peringatan atau ikon lonceng di kanan atas Beranda → izinkan **dentinq** di *Notification Access* (wajib untuk mode `1 HP` dan `Listener`).
2. **Izinkan Notifikasi & Kecualikan Optimasi Baterai**: Disarankan agar *Foreground Service* (mode `Speaker`) dan deteksi notifikasi berjalan stabil saat layar mati.
3. **Pilih Aplikasi yang Didengarkan**: Buka tab **Aplikasi**, aktifkan merchant yang digunakan (atau ketuk **+ Kustom** untuk menambahkan aplikasi lain).
4. **Setup Mode 2 HP (Opsional)**:
   - Di HP Kasir, pilih mode **Listener** → salin/tunjukkan QR `ROOM:PIN`.
   - Di HP Penerima, pilih mode **Speaker** → masukkan `ROOM:PIN` lalu ketuk **Hubungkan**.
   - HP Listener akan otomatis menampilkan jumlah & nama perangkat Speaker yang terhubung.
5. **Atur Tema, Bahasa & Audio**: Buka tab **Pengaturan** untuk mengubah **Mode Gelap/Terang**, **Bahasa Aplikasi**, nada bel, suara TTS, dan opsi **Jeda Musik & Video Otomatis**.

---

## Troubleshooting

- **Suara TTS tidak keluar**:
  1. Pastikan volume media HP tidak 0 dan paket suara **Bahasa Indonesia** sudah terpasang di *Pengaturan Android → Text-to-Speech* (bisa dicek via ikon lonceng → **Cek TTS**).
  2. Gunakan tombol **Test Suara** di Beranda/Pengaturan untuk memverifikasi audio bel & TTS.
- **Notifikasi tidak terbaca**:
  1. Pastikan izin **Akses Notifikasi** aktif dan aplikasi target sudah diaktifkan di tab **Aplikasi**.
  2. Sesuaikan kata kunci atau mode filter lewat editor aturan merchant di tab **Aplikasi**, lalu cek dengan tombol **Uji Parser**.
- **Mode 2 HP (Relay) gagal terhubung**:
  1. Pastikan kedua HP memiliki koneksi internet aktif dan memakai build **dentinq v2** yang sama.
  2. Pastikan kode `ROOM:PIN` yang dimasukkan di HP Speaker identik dengan HP Listener, dan optimasi baterai dikecualikan di HP Speaker.

---

## Lisensi

Proyek ini menggunakan **Source-Available Non-Resale License** ([LICENSE](LICENSE)):
- **Gratis dipakai & dimodifikasi**: Bebas digunakan secara gratis (termasuk untuk operasional toko/UMKM) maupun dipelajari dan dimodifikasi.
- **Dilarang dijual ulang**: Tidak boleh dijual kembali, disewakan, di-rebrand untuk dijual, atau dijadikan produk/layanan berbayar tanpa izin tertulis dari pemilik hak cipta (`GustiRafi`).
