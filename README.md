# 🇬🇧 LexiCard — B2 & C1 İngilizce Ana Ekran Widget'ı (Android)

[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)](https://github.com/ygoksu/lexicard-english-widget/raw/main/releases/LexiCard-B2-C1-Widget.apk)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Seviye](https://img.shields.io/badge/Seviye-B2%20%26%20C1%20(200%2B%20Kart%20%2B%20Haftalık)-6366F1)](https://github.com/ygoksu/lexicard-english-widget)
[![APK İndir](https://img.shields.io/badge/APK%20İndir-v1.4.0-10B981?logo=android)](https://github.com/ygoksu/lexicard-english-widget/raw/main/releases/LexiCard-B2-C1-Widget.apk)

**LexiCard**, Android telefonunun ana ekranına yerleştirebileceğin, **200+ seçkin B2 & C1** başlangıç kelimesine ek olarak **her hafta otomatik güncellenen yeni kelimelerle** sürekli zenginleşen yerel (native) bir Android uygulaması ve **Responsive Ana Ekran Flashcard Widget'ıdır**.

---

## 📲 Doğrudan İndir ve Kur (APK)

**[LexiCard 1.4.0 APK’sını indir](https://github.com/ygoksu/lexicard-english-widget/raw/main/releases/LexiCard-B2-C1-Widget.apk)**

**LexiCard 1.4** ayrı bir uygulama olarak kurulur. 1.3.2 ve daha eski sürümlerdeki ilerleme ve özel kartlar otomatik aktarılmaz. Eski verilerini korumak için eski uygulamayı silme. Ana ekrana eklerken widget listesinden **LexiCard 1.4** seç.

Kart kendisine ayrılan yüksekliği kullanır. Seviye filtresini değiştirmek için sol üstteki B2 veya C1 rozetine dokun.

[Geliştirme ve test notları](AGENTS.md) · [Yapay zekâ ile çalışma ve hook kurulumu](docs/ai/README.md)

### 1.4.0 · Hızlı kelime ekleme

Widget’ın ön yüzünde **+ Kelime ekle** düğmesine dokun, İngilizce bir kelime yaz ve klavyeden onayla. Uygulamadaki ekleme düğmesi de aynı pencereyi açar. Elle ekleme seçeneği korunur.

- Kelime kayıtlıysa aynı kart tekrar kullanılır. “Biliyorum” olarak işaretlenmiş kartlar da “Öğreniyorum” listesine döner. Widget yeni kartı hemen gösterir. Etkin filtre kartı dışlıyorsa iki seviye birlikte açılır.
- Örnek olarak `shed` için çevrimdışı bir kart var. “Most trees **shed** their leaves in autumn.” cümlesinde “dökmek” anlamını kullanır.
- Diğer yeni kelimeler [Free Dictionary API](https://dictionaryapi.dev/) ile aranır. Uygun örnek bulunmazsa [Tatoeba](https://tatoeba.org/) üzerinden doğrudan eşleştirilmiş İngilizce ve Türkçe cümleler aranır. Uygulama kaynak bilgisini kartın altında gösterir.
- Arama sırasında kelime ilgili servislere, çeviri için gerekirse tanım ve örnek cümle mevcut Google çeviri uç noktasına gönderilir. API anahtarı gerekmez. Bu gayriresmî çeviri uç noktasının erişimi değişebilir. Çeviriler hatalı olabilir. Tam bir kart üretilemezse kayıt yapılmaz.
- Başlangıç listesi `app/src/main/assets/words.json` içinde 100 B2 ve 100 C1 kartı içerir. Otomatik eklenenlerde 8 veya daha fazla harf C1, daha kısa kelimeler B2 kabul edilir. Bu yaklaşık sınıflandırma CEFR değerlendirmesi değildir.

### Kurulum ve Boyutlandırma Adımları
1. Yukarıdaki bağlantıdan `.apk` dosyasını Android telefonuna indir ve dosyaya dokunarak yükle.
2. **LexiCard 1.4** uygulamasını aç ve üstteki **"📌 Widget'ı Ana Ekrana Ekle"** butonuna dokun *(varsayılan olarak kompakt **2x4** boyutunda yerleşir)*.
3. Widget'ın üzerine basılı tutarak kenar tutamaçlarından **2x4 (kompakt)**, **3x4 (orta)** veya **4x4 (geniş)** boyutlarına serbestçe büyütüp küçültebilirsin; tasarım her boyuta anında otomatik uyum sağlar.

---

## ✨ Öne Çıkan Özellikler

- 🌐 **Haftalık Otomatik Yeni Kelime Akışı (200+ Başlangıç + Sürekli Güncelleme):**
  - Kutudan çıktığı anda **100 adet B2 + 100 adet C1 (toplam 200)** çevrimdışı kelime kartı içerir.
  - Hem Android `WorkManager` arka plan servisi (haftada 1 kez otomatik) hem de bu repodaki **GitHub Actions** haftalık zamanlayıcısı (`.github/workflows/weekly-words.yml`) üzerinden **Collins English Learners & Günün Kelimeleri (Word of the Day)** beslemelerinden her hafta yeni kelimeler, IPA okunuşları, örnek cümleleri ve Türkçe çevirileriyle otomatik çekilip havuza eklenir. İstersen uygulama içindeki **"Şimdi Çek"** butonuyla istediğin an manuel de tetikleyebilirsin.
- 📐 **Tam Responsive Tasarım & iOS (SF Symbols) İkonografi:**
  - **2x4** kompakt boyuttan **3x4** ve **4x4** geniş boyutlara kadar her ölçüde kırpılmayan belirgin **"Türkçe Anlamı Göster"** alanı, zarif kompakt üst rozetler ve iPhone (SF Symbols) tarzı ince çizgili vektör ikonlar.
- 🃏 **Flashcard Mantığıyla Ana Ekran Widget'ı:**
  - Kartın ön yüzünde İngilizce kelime, **IPA fonetik okunuşu** (`/rɪˈzɪliənt/`), kelime türü (`Sıfat`, `Fiil`, `İsim`) ve kelimenin **altın sarısıyla vurgulandığı** doğal bir örnek cümle yer alır.
  - **"Türkçe Anlamı Göster"** butonuna (veya kelimeye/cümleye) dokunduğunda kelimenin **Türkçe anlamı** ve örnek cümlenin **Türkçe çevirisi** anında açılır.
- 🧠 **Akıllı Aralıklı Tekrar (`Öğreniyorum` & `Biliyorum`):**
  - **Öğreniyorum:** Kelimeyi yüksek öncelikli tekrar havuzuna alır. Algoritma yeni kelimelerle birlikte *Öğreniyorum* havuzundaki kelimeleri **%65 ağırlıkla** sık sık tekrar karşına çıkarır.
  - **Biliyorum:** Kelimeyi öğrenilenler listesine ayırır ve ana ekran widget döngüsünden çıkarır (istediğin zaman uygulama içinden tekrar havuza alabilirsin).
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
├── .github/workflows/weekly-words.yml      # Her Pazartesi otomatik çalışan haftalık kelime güncelleyici
├── feed/weekly_words.json                  # Bulut üzerinden senkronize edilen haftalık yeni kelimeler
├── scripts/update_weekly_words.py          # Collins & Günün Kelimeleri RSS çekici ve Türkçe çeviri betiği
├── app/
│   ├── src/main/
│   │   ├── assets/
│   │   │   └── words.json                  # 200 adet seçkin B2 (100) & C1 (100) çevrimdışı kelime kartı
│   │   ├── java/com/lexicard/vocabwidget/
│   │   │   ├── model/VocabModels.kt        # Veri modelleri ve HTML cümle vurgulama motoru
│   │   │   ├── data/SpacedRepetitionEngine.kt # Ağırlıklı akıllı tekrar algoritması
│   │   │   ├── data/VocabRepository.kt     # Durum, seri (streak), özel ve haftalık kelime havuzu yönetimi
│   │   │   ├── sync/WeeklyWordSyncManager.kt # Android WorkManager (7 günde 1) arka plan kelime senkronizasyonu
│   │   │   ├── tts/TtsController.kt        # Ana ekrandan arka planda çalışan sesli okuma kontrolcüsü
│   │   │   ├── widget/VocabWidgetProvider.kt # Responsive Android AppWidgetProvider (RemoteViews)
│   │   │   └── ui/                         # MainActivity & RecyclerView kelime listesi arayüzü
│   │   └── res/
│   │       ├── drawable/ic_sf_*.xml        # iPhone (SF Symbols) tarzı ince çizgili vektör ikonlar
│   │       ├── layout/widget_vocab_compact.xml  # 2x4 kompakt responsive ana ekran widget yerleşimi
│   │       ├── layout/widget_vocab_card.xml     # 3x4 orta boy responsive ana ekran widget yerleşimi
│   │       ├── layout/widget_vocab_expanded.xml # 4x4+ geniş boy responsive ana ekran widget yerleşimi
│   │       ├── layout/activity_main.xml    # Uygulama kontrol paneli tasarımı
│   │       └── xml/vocab_widget_info.xml   # 2x4 varsayılan boyut ve serbest yatay/dikey boyutlandırma ayarları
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
