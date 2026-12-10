# TransRead — Android

PDF'i telefonda çevirir ve çeviriyi **sayfanın üzerine** oturtur. Masaüstü ve
web sürümüyle aynı arayüz, aynı çeviri mantığı, aynı beş tema.

Kotlin + Jetpack Compose. Derleme adımı dışında bağımlılık yok, sunucu yok:
PDF cihazdan çıkmaz, yalnızca metin parçaları çeviri servisine gider.

[**⬇ APK indir**](https://github.com/Omer-Darici/TransRead-android/releases/latest) — Android 8.0
(API 26) ve üzeri. Kurulum için "bilinmeyen kaynaklardan yüklemeye izin ver"
gerekir.

## Android Studio

1. **File → Open** → bu klasörü (`android/`) seçin.
2. Gradle eşitlemesi biterken SDK 37 ve JDK 17+ kurulu olmalı
   (Android Studio kendi JDK'sını getirir).
3. **Run ▶** — cihaz veya emülatör.

Proje standart Gradle düzeninde: `settings.gradle.kts`, `gradle/wrapper/`,
`app/`. `local.properties` makineye özel olduğu için depoda yoktur; Android
Studio ilk açılışta kendisi üretir.

## Derleme

```bash
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease    # imzalı APK (keystore.properties varsa)
./gradlew test               # JVM birim testleri
```

`assembleRelease` için depoda **olmayan** `keystore.properties` gerekir:

```properties
storeFile=/yol/transread-release.jks
storePassword=…
keyAlias=transread
keyPassword=…
```

Dosya yoksa release derlemesi debug anahtarıyla imzalanır: proje yine açılır
ve çalışır, yalnızca yayına uygun imza olmaz.

## Nasıl çalışıyor

| Katman | Ne yapar |
|---|---|
| `pdf/PdfBelgesi` | `PdfRenderer` sayfayı **görüntü** olarak çizer; PDFBox metni **konumlu** çıkarır (`PdfRenderer` metin vermez) |
| `metin/MetinCikarici` | Parçacıkları satıra, satırları paragrafa çevirir — `web/js/blocks.js` ve `core/pdf_engine.py` ile **aynı eşikler** |
| `ceviri/Ceviri` | Google `gtx` URL'leri, yanıt ayrıştırma, sözlük (`dt=bd`) |
| `ceviri/CeviriServisi` | Toplu istek + tek tek yeniden deneme + önbellek |
| `ui/SayfaGorunumu` | Çeviriyi blok kutusuna sığdırıp çizer; dokunulan kelimeyi **çizilmiş çeviri** düzeni üzerinde bulur |

Metin çıkarma eşikleri üç sürümde de aynı olduğu için aynı PDF'te aynı
bloklar oluşur. Regresyon külliyatı kök dizinde: `tools/pdf_kontrol.mjs`.

### Dokunma

Seçim, sayfada **görünen** metin üzerinde kurulur: vurgu çerçevesi harflerle
birebir hizalanır ve seçilen kelime çeviridir. Kart, seçilen kelimeyi başlık
olarak, özgün dildeki karşılığını ise altında gösterir.

- **Tek dokunma** → kelimenin özgün dildeki karşılığı + diğer anlamları +
  karşılığın özgün cümle içindeki yeri
- **Uzun basma** → bloğun tamamı, özgün metniyle (ağ gerekmez)
- **Boş alana dokunma** → kart kapanır
- **İki parmak** → sayfayı yakınlaştır (alt çubuktaki −/%/+ da çalışır)
- **Ara** (büyüteç) → çevrilmiş metinde arama, sonuçlar sayfa sayfa

### Ekranlar

| Yer | Ne var |
|---|---|
| Üst çubuk | Belge adı + durum satırı, arama, taşma menüsü (belge aç/kapat, içindekiler, sayfaya git, paylaş, ayarlar) |
| Alt çubuk | Önceki/sonraki sayfa, sayfa numarası (dokununca sayfaya git), yakınlaştırma |
| Seçim kartı | Kelime, özgün karşılığı, diğer anlamları, cümledeki yeri; kopyala ve seslendir |
| Ayarlar | Hedef dil, beş tema, sayfa görünümü (normal / gece), çeviri punto ölçeği, önbellek |

### Tasarımı Android Studio'da görmek

Compose projesinde `res/layout/activity_main.xml` **yoktur**: ekranlar Kotlin
ile yazılır. Tasarımın Studio'daki karşılığı `ui/Onizleme.kt` dosyasıdır.

1. `app/src/main/java/app/transread/android/ui/Onizleme.kt` dosyasını açın.
2. Editörün sağ üstündeki **Split** veya **Design** sekmesine basın.
3. Sağ panelde önizlemeler listelenir: *Boş ekran · Koyu*, *Boş ekran · Açık ·
   EN*, *Seçim kartı*, *Sayfa · durumlar*.

Önizlemeler uygulama derlemesine girmez (`ui-tooling-preview` yalnızca tasarım
zamanı bağımlılığıdır). Yeni ekran eklerken aynı dosyaya bir `@Preview`
kopyası eklemek yeterli.

Projede kalan XML dosyaları: `AndroidManifest.xml`, `res/values/themes.xml`,
`res/values/strings.xml`, `res/drawable/ic_*.xml`,
`res/xml/paylasim_yollari.xml`.

### Arayüz dili

Arayüz dört dilde: **Türkçe, English, Deutsch, Español** (yalnızca mobil
sürümde; masaüstü ve web tek dilli kalır). Seçim `Ayarlar → Arayüz dili` ve
boş ekrandaki `Tema` satırının bulunduğu kutuda; ilk açılışta sistem dili
kullanılır, dört dilin dışındaysa Türkçe.

Metinler tek tabloda (`ui/UiDil.kt`, `METINLER`): anahtar başına dört sütun
`[TR, EN, DE, ES]`. Eksik çeviri Türkçe'ye düşer, arayüz boş metin göstermez.
Dil adları (`Almanca` / `German` / `Deutsch` / `alemán`) `Locale` üzerinden
üretilir, ayrı tablo yok. Hedef dilin ilk açılıştaki varsayılanı arayüz
diliyle aynıdır.

### Sürüm notları

**1.1.3**

- Üst çubukta belge açık değilken uygulamanın adı yazıyor: **TransRead**
  (dört arayüz dilinde de çevrilmez).

**1.1.2**

- Arayüz dili: Türkçe, English, Deutsch, Español. Seçim anında uygulanır
  (Activity yeniden oluşturulmaz), tema adları ve dil adları da çevrilir.
- Hedef dilin varsayılanı arayüz dili.

**1.1.1**

- Boş ekranda **çeviri dili** ve **tema** satırları: dil listesi ve tema seçimi
  artık menüde saklı değil. Üst çubukta her zaman görünen ayarlar düğmesi var.
- Üst çubuk alt bilgisi hedef dili gösterir (`PDF'i telefonda oku · Almanca`).
- Boş ekran küçük telefonlarda taşmıyor: kaydırılabilir, gezinme çubuğu payı
  eklendi.

**1.1.0**

- Sayfa kartı, durum etiketleri, boş ekran ve ayarlar paneli yenilendi.
- Gece sayfası: sayfa görüntüsü ters çevrilir, çeviri katmanı koyu kâğıda göre
  yazılır; kapak dikdörtgenleri görünmez.
- Yakınlaştırma (%75–%300), sayfaya git, içindekiler, çevrilmiş PDF paylaşımı.
- Seçim kartında kopyala ve seslendir; kart artık sayfaya dokununca kapanır.
- Açıkken gelen yeni PDF artık belgeyi değiştirir (önceden sessizce yok
  sayılıyordu).
- Arama açılınca klavye kendiliğinden açılır.

## Bilinen sınırlar

- Taranmış (görüntü) PDF'lerde metin katmanı yoktur; sayfa "metin katmanı yok"
  der ve çeviri yapılmaz.
- Google'ın ücretsiz uç noktası resmî API değildir; yoğun kullanımda
  sınırlandırılabilir. Yedek olarak MyMemory denenir (kaynak dil belliyse).
- Çok büyük dosyalarda ilk açılış yavaşlar: sayfalar tembel işlenir, görüntü
  önbelleği 4–6 sayfa ile sınırlıdır.

## Lisans

PolyForm Noncommercial 1.0.0 — bkz. `LICENSE.md`.
