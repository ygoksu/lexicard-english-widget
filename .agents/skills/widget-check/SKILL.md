---
name: widget-check
description: "RemoteViews, widget boyutu, boşluk, düğme, çeviri veya kelime kartı etkileşimi değiştiğinde kullan."
---

# Android widget kontrolü

- AGENTS.md içindeki güncel boyutları oku. VocabWidgetProvider ile compact, card ve expanded XML dosyalarını yan yana kontrol et. Android 12+ boyut haritasını ve eski sürüm koşullarını birlikte incele.
- Kartın ayrılan yüksekliği doldurmasını ve örnek alanının kalan yüksekliği almasını koru. Başlatıcının dış payını ayrı değerlendir. B2+C1 rozeti ekleme.
- Ön yüzde anlamı açma ile kelime ekleme yan yana olmalı. Çeviride ekleme düğmesi gizlenmeli. Her PendingIntent doğru eyleme gitmeli. Tamamlanan desteyi de dene.
- `python scripts/check_project.py` çalıştır. Davranış değişikliklerinde Gradle testlerini ekle. Cihaz varsa dar, orta ve geniş görünümde uzun kelime, büyük yazı ve çeviri aç/kapat durumlarını dene.
- “Önce önizleme” talebinde inceleme için dur. Görsel maket, XML kontrolü ve cihaz testini ayrı bildir.
