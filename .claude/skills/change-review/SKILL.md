---
name: change-review
description: "Diff, PR, kod kalitesi, dağıtım öncesi risk veya regresyon incelemesinde kullan. Bulguları önem ve kanıta göre sırala."
---

# Değişikliği kanıtla incele

Önce karşılaştırma tabanını belirle. Yerel, staged ve henüz izlenmeyen dosyaları ayır. Kullanıcı yalnızca inceleme istiyorsa kodu değiştirme.

1. Yeni davranışı çağıran yeri ve hatanın kullanıcıya etkisini izle. Null, boş girdi, yinelenen işlem, eşzamanlılık, zaman aşımı, yetki ve geri uyumluluk arasından ilgili olanları dene.
2. Veri işlerinde join sonrası satır çoğalmasını, anahtar benzersizliğini, tekrar çalıştırmayı ve kısmi başarısızlığı kontrol et. Mobil uygulamada güncelleme ve veri kalıcılığına, API'de sözleşmeye ve hata yanıtına bak.
3. Önce veri kaybı, güvenlik ve yanlış sonuç, sonra bakım riski. Her bulguya dosya ve satır, tetikleyen örnek, etki ve en küçük düzeltmeyi ekle. Tahminleri bulgudan ayır.
4. Testleri çalıştırabiliyorsan çalıştır. Sorun bulamadıysan bunu açıkça söyle ve kalan test boşluğunu yaz. Çalışmayan veya hiç koşmayan testi geçti sayma.
