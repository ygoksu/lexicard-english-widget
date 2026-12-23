# Yapay zekâ ile geliştirme

## Başka bir projeye taşıma

[Taşınabilir Türkçe talimatı](Yazilim-Asistani.md) sohbetin başına veya projenin talimatlar bölümüne yapıştır. Son beş satırı göreve göre doldur. Bu metin bir asistana dosya erişimi veya komut çalıştırma yetkisi vermez.

Yerel Codex için ilgili klasörleri `.agents/skills/`, Claude Code için `.claude/skills/` altına kopyala. Her klasörde bir SKILL.md bulunur. İki aracı birden kullanıyorsan iki kopyayı birlikte güncelle. Dosyalar Windows uyumluluğu için sembolik bağlantı kullanmaz. Mevcut AGENTS.md veya CLAUDE.md dosyalarını ezmeden proje kurallarını ekle. Claude Code için bu repoda CLAUDE.md, AGENTS.md dosyasını içeri alır.

| Amaç | Codex | Claude Code |
|---|---|---|
| Kısa, doğal teknik cevap | `$caveman-tr` | `/caveman-tr` |
| Hedef ve kabul koşulları | `$scope-first` | `/scope-first` |
| Hatanın nedenini bulma | `$debug-first` | `/debug-first` |
| Risk odaklı inceleme | `$change-review` | `/change-review` |
| Oturumu başka asistana devretme | `$handoff` | `/handoff` |
| Android widget kontrolü | `$widget-check` | `/widget-check` |
| İmza ve yayın kontrolü | `$release-check` | `/release-check` |

İlk beşini herhangi bir yazılım projesinde kullanabilirsin. Son ikisi Android içindir. Kısa yanıt modu Caveman fikrinden esinlenen özgün Türkçe yönergedir. Harici eklenti çalıştırmaz.

## Örnek istekler

- **SQL** — “debug-first kullan. LEFT JOIN sonrası satış toplamı iki katına çıkıyor. Küçük bir T-SQL örneğinde nedenini göster. Düzeltmeden önce ve sonra satır sayısını ve toplam tutarı karşılaştır.”
- **Veri hattı** — “scope-first kullan. Aynı dosya iki kez gelince kayıtlar çoğalmasın. Kaynak şemasını değiştirme. Yeniden çalıştırma ve yarıda kesilme testlerini yaz. Prod’a çıkma.”
- **İnceleme** — “change-review kullan. Yalnızca main ile bu dal arasındaki farkı incele. Önce veri kaybı ve uyumluluk risklerini bildir. Dosya değiştirme.”
- **Android** — “widget-check kullan. Dar görünümde uzun kelimeyle çeviriyi açıp kapat. Ekran görüntüsü yoksa cihazda doğrulanmadığını yaz.”
- **Devir** — “handoff kullan. Başka bir asistanın bu sohbeti okumadan devam edebilmesi için altı satırlık not ver.”

## Hook hangi anda çalışır?

Bir hook belirli bir olay olduğunda aracın çağırdığı komuttur. Bir beceriyi model seçebilir. Hook ise ilgili programda yapılandırıldıysa o olayda tetiklenir. Webhook başka bir sisteme HTTP bildirimi gönderen farklı bir mekanizmadır. Bu örnekler ağ isteği yapmaz.

### Git pre-commit

`git commit` öncesinde [.githooks/pre-commit](../../.githooks/pre-commit), [Python kontrolünü](../../scripts/check_project.py) çalıştırır. Staged dosya adlarını ve seçilen sürümlerini okur. Çalışma kopyasında daha sonra yapılan düzenlemeler commit'e girmiyorsa sonucu değiştirmez. Hata varsa commit durur. Düzeltip ilgili dosyayı tekrar stage et. Otomatik düzeltme veya gönderim yapmaz.

- Taşınabilir bölüm Git’in whitespace kontrolünü, standart JSON/XML sözdizimini ve bazı hassas dosya adlarını kontrol eder. Dosya içindeki bütün sırları algılayan bir tarayıcı değildir. JSONC kullanan projelerde kuralı uyarlayın.
- LexiCard bölümü [lexicard_checks.py](../../scripts/lexicard_checks.py) ile üç widget düzenini, gerekli ID’leri, kart yüksekliğini ve kelime verisini kontrol eder. Başka bir projeye taşırken yalnızca `.githooks/pre-commit`, `scripts/check_project.py` ve .gitattributes içindeki LF kuralını al. Python 3.9+ gerekir.
- Yeni klonda önce dosyaları incele. PowerShell'de proje kökünden `git config --show-origin --get core.hooksPath` çalıştır. Mevcut bir hook yöneticisi veya etkin .git/hooks/pre-commit varsa onun akışına `python scripts/check_project.py --staged` komutunu ekle. Mevcut yolu ezme.

Etkin bir hook yoksa aşağıdaki komutlarla bu klonda dene.

```powershell
python scripts/check_project.py
python scripts/test_hooks.py -v
git config --local core.hooksPath .githooks
git hook run pre-commit
```

Yerel ayarı bu şekilde eklediysen kaldırmak için `git config --local --unset core.hooksPath` çalıştır. Git web arayüzü, GitHub API ve başka klonlar bu yerel ayarı devralmaz. Ortak zorunlu denetimler için ayrıca CI gerekir.

### Yapay zekâ aracında PostToolUse

[Örnek JSON](post-edit.example.json) yerel Codex ve Claude Code için düzenleme sonrası denetim tanımlar. Örneği etkinleştirmek isteğe bağlıdır. Proje kökünden çalışırken terminalde önce `python scripts/check_project.py --post-edit` komutunu dene. Sisteminde gerekiyorsa JSON içindeki python komutunu python3 veya py -3 olarak değiştir.

1. Claude Code için `.claude/settings.local.json`, yerel Codex için `.codex/hooks.json` kullan. Dosya yoksa örneği ilgili konuma kopyala. Varsa hooks.PostToolUse listesine yeni öğeyi ekle. Aynı komutu iki kez tanımlama.
2. Aracın `/hooks` ekranından yüklenen komutu incele. Codex'te proje ve hook güven onayını kontrol et. Komutun çalışma dizini değişiyorsa güvenilir betiğin mutlak yolunu kullan.
3. Geçici bir dalda asistana `deneme.json` içine tek bir açılış süslü parantezi yazdır. Edit, Write veya apply_patch sonrası hata görmelisin. Ardından içeriği `{}` yapıp tekrar dene ve deneme dosyasını kaldır.

Bu kontrol çalışma kopyasındaki değişen ve yeni dosyalara bakar. Başarısız olursa hata kodu 2 döner. Yapılmış değişikliği geri almaz. Shell üzerinden yapılan düzenlemeler bu eşleştiriciyi tetiklemeyebilir. Normal bir sohbet ekranına JSON yapıştırmak hook kurmaz.

## Okuma listesi

- [OpenAI • Codex best practices](https://developers.openai.com/codex/learn/best-practices/) — Görevi hedef, bağlam, sınır ve ölçülebilir bitiş koşuluyla tarif et.
- [Anthropic • Best practices for Claude Code](https://code.claude.com/docs/en/best-practices) — Düzeltmeden önce hatanın nasıl görüldüğünü ve sonucun nasıl sınanacağını göster.
- [Anthropic • Effective context engineering for AI agents](https://www.anthropic.com/engineering/effective-context-engineering-for-ai-agents) — Uzun çalışmalarda eski sohbetin tamamı yerine küçük ve güncel karar notları taşı.
- [Codex skills](https://developers.openai.com/codex/skills/) ve [Claude Code skills](https://code.claude.com/docs/en/skills) — Dosya yapısı ve kapsam.
- [Git hooks](https://git-scm.com/docs/githooks), [Claude Code hooks](https://code.claude.com/docs/en/hooks-guide) ve [Codex hooks](https://developers.openai.com/codex/hooks/) — Tetikleyiciler ve yerel ayarlar.
