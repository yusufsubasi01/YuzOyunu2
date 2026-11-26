# Yüz Oyunu (Android)

Kartlardan birini seç → ön kamera açılır → o yüz ifadesini yap → tutarsan doğrulanır ve puan kazanırsın.

- 10 ifade: Mutlu, Üzgün, Şaşkın, Sinirli, Korkmuş, İğrenmiş, Küçümseyen, Göz kırpan, Dil çıkaran, Öpücük
- 3 zorluk: Kolay (x1, 15 sn, 3 kart) • Orta (x2, 12 sn, 3 kart) • Zor (x3, 8 sn, 4 kart, 10 tur)
- Ses efektleri (kodla üretilir, dosya yok), menüden açılıp kapatılır
- Puan = (100 + kalan saniye × 10 + seri bonusu) × zorluk çarpanı

Teknoloji: Kotlin, CameraX, MediaPipe Face Landmarker (blendshape'ler). İnternet gerekmez
(model ilk derlemede indirilip APK'nın içine gömülür).

## APK'yı alma

### Yol 1 — GitHub Actions (bilgisayarda kurulum yok)
1. Bu klasörü yeni bir GitHub deposuna yükle (`main` dalına).
2. Depoda **Actions → APK Derle** çalışır (ya da "Run workflow" ile elle başlat).
3. Bittiğinde çalışmanın altındaki **Artifacts → yuz-oyunu-apk** dosyasını indir, zip'ten çıkan
   `app-debug.apk`'yı telefona kurup aç (bilinmeyen kaynaklara izin vermen gerekir).

### Yol 2 — Android Studio
1. Android Studio ile klasörü aç, Gradle senkronizasyonunu bekle.
2. **Build → Build APK(s)**. Çıktı: `app/build/outputs/apk/debug/app-debug.apk`.
   (Komut satırı: `./gradlew assembleDebug`)

## Ayarlar
- `Emotion.kt`: `Difficulty` (eşik, süre, tur sayısı...) ve her duygunun `ease` değeri
  (küçük = daha kolay; Üzgün 0.7). `EmotionScorer` içinde ağırlıklar ayarlanır.
- Bir ifade zor tanınıyorsa o duygunun `ease` değerini düşür.
