# SocialDL — Android Video İndirici

Instagram, X (Twitter) ve TikTok videolarını kişisel kullanım için doğrudan Android telefonuna indirmeni sağlayan açık kaynaklı, sade bir Kotlin + Jetpack Compose uygulaması.

## Özellikler
- **Kalite ve format seçimi:** En İyi Kalite, 1080p Full HD, 720p HD veya Sadece Ses (MP3)
- **Paylaş (Share) menüsü entegrasyonu:** Instagram, X veya TikTok içinden **Paylaş → SocialDL** seçerek linki tek dokunuşla aktarabilme
- **Otomatik Galeriye Kaydetme:** Videolar `Movies/SocialDownloader`, ses dosyaları `Music/SocialDownloader` klasörüne kaydedilir ve doğrudan Galeri/Müzik uygulamalarında görünür
- **İndirme Geçmişi:** İndirilen medyaları listeler ve dokunduğunda oynatıcıda açar
- **Uygulama içi motor güncelleme:** Sağ üstteki güncelleme ikonuyla `yt-dlp` motoru telefon içinden güncel tutulabilir

## Android Studio Olmadan APK Nasıl Oluşturulur? (GitHub Actions)
Bu projede hazır GitHub Actions derleme akışı (`.github/workflows/build-apk.yml`) bulunur. Bilgisayarına Android Studio kurmadan APK alabilirsin:

1. GitHub'da yeni bir (istersen **Private**) depo oluştur.
2. Proje klasöründe terminal açıp şu komutları çalıştır:
   ```bash
   git init
   git add .
   git commit -m "Initial commit: SocialDL Android app"
   git branch -M main
   git remote add origin https://github.com/KULLANICI_ADIN/REPO_ADIN.git
   git push -u origin main
   ```
3. GitHub deponda üst menüden **Actions** sekmesine gir.
4. **Build Android APK** iş akışı tamamlandığında (~2-3 dakika) sayfanın altındaki **Artifacts** bölümünden `SocialVideoDownloader-debug-apk` dosyasını indir.
5. İndirdiğin ZIP içindeki `app-debug.apk` dosyasını telefonuna atıp kur.

> **Not:** Uygulamayı yalnızca indirme iznin olan ve telif haklarına/platform kurallarına uygun içerikler için kullan.
