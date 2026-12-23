---
name: release-check
description: "APK hazırlama, Android güncelleme, imza veya yayın taleplerinde kullan. Yayın öncesi kimlik ve teslimatı doğrula."
---

# Android sürüm kontrolü

1. Kapsamı belirle. Sadece kaynak istendiyse APK değiştirme. Sadece derleme istendiyse yayımlama. Yayın istendiyse hedef dalı ve dağıtılan APK’yı doğrula.
2. Mevcut APK ile adayın `aapt dump badging` ve `apksigner verify --print-certs` çıktılarını karşılaştır. Aynı uygulamayı güncellemek için paket kimliği ile imzayı koru ve versionCode değerini artır. Anahtar yoksa sorunu açıkla, sessizce başka imza veya paket oluşturma. Anahtar ve şifreleri Git'e koyma.
3. Windows'ta `.\gradlew.bat testReleaseUnitTest lintVitalRelease assembleRelease`, Unix'te `./gradlew testReleaseUnitTest lintVitalRelease assembleRelease` çalıştır. İmzasız çıktıyı kurulum paketi diye sunma.
4. Uygulama adı, sürüm ve hata ayıklama durumunu pakette kontrol et. README, AGENTS.md ve APK tutarlı olsun. İzin verilen yayında uzak dalın değişmediğini doğrula, zorla gönderme yapma.
5. Yayımlanan dosyayı indir. SHA-256 değerini yerel dosyayla karşılaştır. İndirme bağlantısını, güncelleme uyumluluğunu ve cihazda denenip denenmediğini yaz.
