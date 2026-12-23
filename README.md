# 🇬🇧 LexiCard — B2 & C1 İngilizce Ana Ekran Widget'ı (Android)

[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)](https://github.com/ygoksu/lexicard-english-widget/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Seviye](https://img.shields.io/badge/Seviye-B2%20%26%20C1%20(80%2B%20Kart)-6366F1)](https://github.com/ygoksu/lexicard-english-widget)
[![APK İndir](https://img.shields.io/badge/APK%20İndir-v1.0.0-10B981?logo=android)](https://github.com/ygoksu/lexicard-english-widget/raw/main/releases/LexiCard-B2-C1-Widget.apk)

**LexiCard**, Android telefonunun ana ekranına yerleştirebileceğin, **B2 ve C1 seviye** İngilizce kelimeleri gerçek örnek cümleler, sesli telaffuz (TTS) ve akıllı aralıklı tekrar (*Spaced Repetition*) mantığıyla öğreten yerel (native) bir Android uygulaması ve **Ana Ekran Flashcard Widget'ıdır**.

---

## 📲 Doğrudan İndir ve Kur (APK)

Android telefonundan aşağıdaki bağlantıya dokunarak kurulum dosyasını tek tıkla doğrudan indirebilirsin:

👉 **[📥 LexiCard-B2-C1-Widget.apk İndir (v1.0.0 — 4.5 MB)](https://github.com/ygoksu/lexicard-english-widget/raw/main/releases/LexiCard-B2-C1-Widget.apk)**  
*(Alternatif olarak [`releases/`](https://github.com/ygoksu/lexicard-english-widget/tree/main/releases) klasöründen veya [Releases](https://github.com/ygoksu/lexicard-english-widget/releases/tag/v1.0.0) sayfasından da indirebilirsin.)*

### Kurulum Adımları
1. Yukarıdaki bağlantıdan `.apk` dosyasını Android telefonuna indir ve dosyaya dokunarak yükle *(tarayıcın sorarsa "Bilinmeyen uygulamaları yüklemeye izin ver" seçeneğini onayla)*.
2. **LexiCard** uygulamasını aç ve üstteki **"📌 Widget'ı Ana Ekrana Ekle"** butonuna dokun.
3. Veya telefonunun ana ekranında boş bir alana basılı tut ➔ **Widget'lar** ➔ **LexiCard** widget'ını seçip ana ekranına sürükle *(boyutunu dilediğin gibi büyütebilirsin)*.

---

## ✨ Öne Çıkan Özellikler

- 🃏 **Flashcard Mantığıyla Ana Ekran Widget'ı:**
  - Kartın ön yüzünde İngilizce kelime, **IPA fonetik okunuşu** (`/rɪˈzɪliənt/`), kelime türü (`Sıfat`, `Fiil`, `İsim`) ve kelimenin **altın sarısıyla vurgulandığı** doğal bir örnek cümle yer alır.
  - Karta dokunduğunda kelimenin **Türkçe anlamı** ve örnek cümlenin **Türkçe çevirisi** anında açılır.
- 🧠 **Akıllı Aralıklı Tekrar (`🔄 Öğreniyorum` & `✓ Biliyorum`):**
  - **🔄 Öğreniyorum:** Kelimeyi yüksek öncelikli tekrar havuzuna alır. Algoritma yeni kelimelerle birlikte *Öğreniyorum* havuzundaki kelimeleri **%65 ağırlıkla** sık sık tekrar karşına çıkarır.
  - **✓ Biliyorum:** Kelimeyi öğrenilenler listesine ayırır ve ana ekran widget döngüsünden çıkarır (istediğin zaman uygulama içinden tekrar havuza alabilirsin).
- 🔊 **Uygulamayı Açmadan Sesli Telaffuz (TTS):**
  - Widget sağ üstündeki hoparlör butonuna bastığında, arka planda Android TTS motoru çalışır; uygulamayı açmaya gerek kalmadan önce kelimeyi, ardından örnek cümleyi seslendirir.
- 🎯 **Ana Ekranla Senkronize Seviye Filtresi:**
  - İster widget üzerindeki seviye etiketinden ister uygulama içinden **`B2 + C1`**, **`Sadece B2`** veya **`Sadece C1`** modları arasında tek dokunuşla geçiş yapabilirsin.
- ➕ **Kendi Kelime Kartını Ekle & Günlük Seri (Streak):**
  - Uygulama içinden kendi karşılaştığın kelimeleri ve örnek cümleleri ekleyebilir, günlük çalışma serini (`🔥 Streak`), B2/C1 ilerleme yüzdelerini takip edebilir ve tüm kelime listesinde arama yapabilirsin.

---

## 🔄 Akıllı Tekrar Akışı

```mermaid
flowchart LR
    A["🆕 Yeni Kelime Kartı\n(İngilizce + Örnek Cümle)"] -->|Karta Dokun| B["🇹🇷 Türkçe Anlam &\nCümle Çevirisi Açılır"]
    B -->|🔄 Öğreniyorum| C["Tekrar Havuzu\n(%65 Öncelikli Çıkış)"]
    B -->|✓ Biliyorum| D["✅ Öğrenilenler\n(Widget'tan Çıkarılır)"]
    C -->|Sık Tekrar| A
```

---

## 🗂️ Proje Mimarisi

```text
LexiCard/
├── app/
│   ├── src/main/
│   │   ├── assets/
│   │   │   └── words.json                  # 80 adet seçkin B2 (40) & C1 (40) kelime kartı
│   │   ├── java/com/lexicard/vocabwidget/
│   │   │   ├── model/VocabModels.kt        # Veri modelleri ve HTML cümle vurgulama motoru
│   │   │   ├── data/SpacedRepetitionEngine.kt # Ağırlıklı akıllı tekrar algoritması
│   │   │   ├── data/VocabRepository.kt     # SharedPreferences durum, seri (streak) ve özel kelime yönetimi
│   │   │   ├── tts/TtsController.kt        # Ana ekrandan arka planda çalışan sesli okuma kontrolcüsü
│   │   │   ├── widget/VocabWidgetProvider.kt # Android AppWidgetProvider (RemoteViews)
│   │   │   └── ui/                         # MainActivity & RecyclerView kelime listesi arayüzü
│   │   └── res/
│   │       ├── layout/widget_vocab_card.xml # Ana ekran widget tasarımı
│   │       ├── layout/activity_main.xml    # Uygulama kontrol paneli tasarımı
│   │       └── xml/vocab_widget_info.xml   # Widget boyutlandırma (4x3, esnek resize) ayarları
│   └── src/test/java/com/lexicard/vocabwidget/
│       └── VocabEngineTest.kt              # Veri seti ve akıllı tekrar algoritması birim testleri
└── build.gradle.kts
```

---

## 🛠️ Geliştirici Kurulumu (Android Studio / Gradle)

Projeyi kendi bilgisayarında derlemek veya geliştirmek için:

1. Repoyu klonla:
   ```bash
   git clone https://github.com/ygoksu/lexicard-english-widget.git
   cd lexicard-english-widget
   ```
2. **Android Studio** (JDK 17+) ile klasörü aç veya terminal üzerinden birim testlerini çalıştırıp Debug APK derle:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   Derlenen APK çıktısı `app/build/outputs/apk/debug/app-debug.apk` konumunda oluşur.

### Veri Setine Toplu Kelime Ekleme
`app/src/main/assets/words.json` dosyasına aşağıdaki şemayla yeni B2/C1 kelimeler ekleyebilirsin:

```json
{
  "id": "c1_41",
  "word": "Serendipity",
  "level": "C1",
  "pos": "İsim (n.)",
  "ipa": "/ˌserənˈdɪpəti/",
  "meaningTr": "Güzel ve beklenmedik tesadüf",
  "exampleEn": "Finding that rare book in a tiny village shop was pure serendipity.",
  "highlight": "serendipity",
  "exampleTr": "Küçücük bir köy dükkanında o nadir kitabı bulmak tam bir güzel tesadüftü."
}
```

---

## 📄 Lisans

Kişisel kullanım, eğitim ve geliştirme için açık kaynaklı olarak paylaşılmıştır.
