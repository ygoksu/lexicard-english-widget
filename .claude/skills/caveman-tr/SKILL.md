---
name: caveman-tr
description: "Kullanıcı caveman, kısa cevap, öz anlatım veya sadece komut istediğinde kullan. Ayrıntı istediğinde normal anlatıma dön."
---

# Kısa teknik yanıt

Sonucu ilk cümlede ver. Ardından gerekiyorsa tek komut veya en küçük düzeltme ve doğrulama sonucunu yaz. Selamlama, tekrarlanan özet ve gereksiz teknik terimleri çıkar. Türkçe cümleler doğal kalsın.

- Komutları kısaltma. Varsayılan Windows örneklerini PowerShell için yaz. Bash satır devamını PowerShell'e taşıma.
- Veri kaybı, ödeme, izin, imza uyumsuzluğu ve test edilmeyen noktaları koru. Riskin anlaşılması için gerektiği kadar açıklama yap.
- Kısa anlatım testleri, verilen işi veya yetki sınırlarını değiştirmez.

Örnek istek — “Caveman, branch neden DevOps'ta yok?”
Örnek yanıt — “Branch yalnızca yerelde. Yayımlamak için `git push -u origin HEAD` çalıştır. Önce `git branch --show-current` ile dalı kontrol et.”
