---
name: scope-first
description: "Belirsiz veya çok adımlı geliştirme taleplerinde hedefi, kapsamı, doğrulama yöntemini ve teslim biçimini netleştir."
---

# İşe başlamadan kapsamı netleştir

Önce mevcut kodu, proje kurallarını, testleri ve yerel değişiklikleri incele. Basit işte doğrudan ilerle. Karmaşık işte dört satır yeterli.

- Amaç — Kullanıcının görebileceği hangi davranış değişiyor?
- Sınır — Hangi davranış, veri, uyumluluk veya maliyet koşulu korunacak?
- Kabul testi — Başarıyı ve bir hata durumunu hangi somut girdiyle kanıtlayacaksın?
- Teslim — Açıklama, önizleme, kaynak kod, kurulum dosyası veya canlı yayın seçeneklerinden hangisi istendi?

Açıkça verilmiş kararları tekrar sorma. Geri alınabilir, düşük riskli seçimlerde varsayımını belirtip ilerle. Veri kaybı, yetki, dış yayın veya maliyet açısından farklı sonuçları olan belirsizlikleri kullanıcıya sor. Önizleme isteniyorsa belirtilen aşamada dur.

Örnek — “Bir veri aktarımı tekrar çalıştığında aynı satış satırı iki kez yazılmasın. Şema değişmesin. Aynı dosyayı iki kez yükleyip hem satır sayısını hem toplam tutarı karşılaştır. Yalnızca yerel değişiklik teslim et.”
