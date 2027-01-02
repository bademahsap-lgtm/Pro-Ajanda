# PRO AJANDA — çalışan ilk sürüm

Dosyaları GitHub deposunun ana dizinine yükleyin: `index.html`, `manifest.json`, `sw.js`, `README.md`.

GitHub > Settings > Pages > Deploy from a branch > `main` > `/(root)` > Save.

Pages HTTPS adresini Android Chrome'da açın. Chrome menüsünden “Ana ekrana ekle” ile uygulama gibi kullanabilirsiniz.

Bu sürümde görev ekleme/tamamlama/silme, proje kayıtları, personel kayıtları, gelir-gider, takvim, özet raporlar ve JSON yedekleme/geri yükleme çalışır.

Web sürümündeki veriler yalnızca aynı cihaz ve tarayıcıdaki localStorage alanında tutulur. Bulut veritabanı, kullanıcı hesabı ve cihazlar arası eşitleme yoktur. Kayıtları düzenli yedekleyin.

## Android APK

Kotlin/Jetpack Compose Android uygulamasının kaynakları `app/` dizinindedir. `main` dalına gönderilen her değişiklikte GitHub Actions bir debug APK derler. APK'yı indirmek için GitHub deposunda **Actions** sekmesini açın, başarılı `Build PRO AJANDA APK` çalıştırmasını seçin ve **Artifacts** bölümündeki `pro-ajanda-debug-apk` dosyasını indirin. ZIP dosyası içindeki Android kaynak kodu tek başına APK değildir.

Derlemeyi elle başlatmak için **Actions > Build PRO AJANDA APK > Run workflow** yolunu kullanın.
