# PRO AJANDA 4.3 — Android kaynak projesi

Profesyonel görünümlü Türkçe Android ajanda ve iş yönetim uygulaması. Kotlin + Jetpack Compose.

## Önceki sürümden gelen 10 modül
1. Proje yönetimi
2. Saha ve iş takibi
3. Evrak ve PDF arşiv defteri
4. Raporlama
5. Finans ve bütçe
6. Personel ve toplantı yönetimi
7. Araç ve bakım takibi
8. Stok ve malzeme takibi
9. Harita ve konum kayıtları
10. Kişisel hedef ve alışkanlık takibi

## 4.0 kaynak kodunda eklenenler
- İlk çalıştırmada 4–6 haneli PIN oluşturma ve sonraki açılışta PIN doğrulama penceresi (uygulama açılışında etkinleştirme akışı).
- Dakika cinsinden ileri zamana Android alarmı kurma ve bildirim alıcısı.
- Android dosya seçiciyle JSON yedeği dışa aktarma.
- JSON yedeğini seçerek kayıtları geri yükleme (mevcut kayıtların üzerine yazar).
- Android bildirim izni isteme.

## Önemli kapsam notları
- PIN bu sürümde uygulama içi erişim kontrolüdür; biyometrik, cihaz destekli şifreleme veya sertleştirilmiş kimlik doğrulama değildir. Üretim kullanımı öncesinde Android Keystore tabanlı koruma önerilir.
- Alarm Android AlarmManager kullanır. Kesin alarm izni verilmezse sistemin izin verdiği gecikmeli alarm kullanılır; pil tasarrufu ve üretici yazılımı bildirimleri etkileyebilir.
- PDF modülü hâlen evrak kayıt defteridir. Gerçek PDF seçme, görüntüleme ve evrak kaydıyla ilişkilendirme sonraki modüldür.
- Google Calendar bağlantısı bu bağımsız Android APK'nın içine otomatik gömülmez. Uygulama içi OAuth ve Google Calendar API entegrasyonu ayrıca yapılmalıdır. ChatGPT'de bağlı Google Calendar, yalnızca bu sohbet içinden takvim işlemlerine yardımcı olur.
- Proje kaynak kodudur; derlenmiş ve cihazda test edilmiş APK değildir.

## APK oluşturma
1. ZIP'i bilgisayara çıkarın.
2. Android Studio ile `ProAjandaAndroid_v3` klasörünü açın.
3. Gradle senkronizasyonunu yapın.
4. Build > Build Bundle(s) / APK(s) > Build APK(s).

GitHub Actions iş akışı `.github/workflows/android-apk.yml` dosyasındadır.


## 4.1 geliştirmeleri

- Evrak arşivine Android belge seçici ile PDF, Excel, metin ve görsel dosyası ekleme.
- Arşivdeki belgeyi cihazdaki uygun uygulama ile açma. Belge erişim izni mümkün olduğunda kalıcı tutulur.
- Takvim ve ajanda modülü eklendi; kayıtlar Android takvim uygulamasına yeni etkinlik olarak aktarılabilir (tarih/saat kullanıcı tarafından takvim ekranında düzenlenebilir).
- Uygulama açılışında PIN doğrulaması istenir; PIN yerel ayarlarda düz metin yerine SHA-256 özeti olarak saklanır; eski düz metin PIN ilk başarılı girişte özete dönüştürülür.

### Sınırlamalar

- Google Calendar hesabı ile arka planda çift yönlü senkronizasyon bu sürümde yoktur; etkinlik aktarımı Android'in takvim ekleme ekranı üzerinden yapılır.
- Dosya arşivi URI izinlerine bağlıdır. Uygulama verileri temizlenirse veya dosya sağlayıcısı erişimi kaldırırsa bazı ekler tekrar seçilmelidir.
- Android APK derlemesi ve gerçek cihaz testi bu çalışma ortamında yapılmamıştır.


## 4.2 — Günlük ve haftalık yönetici raporları

- Günlük, haftalık, aylık ve tüm kayıtlar rapor filtreleri.
- Görevlerin tamamlandı/açık durumunu modül kayıt ekranından işaretleme.
- Kayıtlara sorumlu personel, harcanan saat, son tarih ve ilerleme yüzdesi ekleme.
- Finans kayıtlarında planlanan maliyet ile gerçekleşen gideri karşılaştırma ve maliyet farkı gösterimi.
- Gecikmiş açık görevleri otomatik sayma.
- İş ilerlemesi ve proje yönetimi modülüne ait ortalama proje ilerlemesi.
- Personel bazında kayıtlı çalışma saati özeti.
- Seçili dönem raporunu PDF veya Excel'de açılabilen CSV biçiminde dışa aktarma.
- Eski 4.1 kayıtları için geriye dönük okuma; yeni alanlar boş varsayılanlarla açılır.

### Raporlama notları

Rapor tarih filtresi mevcut kaydın oluşturulma tarihine göre çalışır. Gecikme, girilen son tarihin bugünden önce olması ve görevin açık kalmasıyla hesaplanır. Personel saati ve ilerleme yüzdesi kullanıcı tarafından kaydedilmelidir; geçmiş kayıtlarda bu bilgiler bulunmuyorsa raporda sıfır/boş görünür. CSV dosyası Excel ile açılabilir; bu sürüm doğrudan XLSX biçimi üretmez. PDF ve APK gerçek Android cihazda ayrıca test edilmelidir.


## 4.3 — Güvenlik akışı düzeltmesi

- İlk PIN oluşturma penceresi artık PIN belirlenmeden kapatılarak atlanamaz.
- Android uygulama sürümü 4.3 / versionCode 7 olarak güncellendi.

## Telefon üzerinden APK derleme

Bu depo GitHub Actions ile bulutta derleme yapacak şekilde hazırlanmıştır. ZIP'i GitHub deposuna yüklemek tek başına yeterli değildir; ZIP içindeki proje klasörünün dosyaları depo köküne çıkarılmalıdır. Codespaces terminalinde proje klasörüne geçtikten sonra `gradle --no-daemon assembleDebug` komutu ile derleme denenebilir. GitHub Actions iş akışı da `main` dalına kaynak dosyaları gönderildiğinde veya Actions sekmesinden elle başlatıldığında çalışır. Başarılı derlemenin APK dosyası Actions > ilgili çalıştırma > Artifacts bölümünden indirilir.

**Test durumu:** Bu kaynak paketi bu ortamda Android SDK/Gradle bulunmadığı için derlenip cihazda doğrulanmamıştır. İlk APK GitHub Actions üzerinde derlenmeli; ardından gerçek Samsung cihazında kurulum, PIN, kayıt, bildirim, belge seçimi, yedekleme ve rapor dışa aktarma testleri yapılmalıdır.
