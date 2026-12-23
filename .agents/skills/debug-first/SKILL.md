---
name: debug-first
description: "Hata mesajı, ekran görüntüsü, bozuk akış veya regresyon bildirildiğinde kullan. Nedeni doğrula ve düzeltmeyi test et."
---

# Kanıta dayalı hata ayıklama

1. Beklenen ve gözlenen davranışı ayır. Sürümü, girdiyi ve hata satırını kaynaktan kontrol et. Görsel hatada pencere sınırı, içerik ve dış boşluğu ayrı değerlendir.
2. Hatayı tetikleyen en küçük örneği çalıştır. Yeniden üretemiyorsan hangi kanıtın eksik olduğunu söyle. Olası nedenleri bulgu gibi sunma.
3. İlk bozulan koşulu test et. Örneğin boş çeviride sözlük yanıtını, ayrıştırmayı ve kalıcı kaydı ayrı kontrol et. Loglarda sırları ve kişisel girdileri gizle.
4. En dar düzeltmeyi uygula. Aynı örneğin önce başarısız, sonra başarılı olduğunu kontrol et. Bir ters örnek ve komşu davranış ekle.
5. Kök nedeni, değişen dosyayı, testi ve kalan belirsizliği bildir. Kullanıcı yalnızca açıklama istediyse değişiklik yapma.
