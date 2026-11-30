BU SEFERKİ DÜZELTME

Önceki hata, android-actions/setup-android@v3 adımının artık bulunmayan "tools" SDK paketini aramasından kaynaklanıyordu.

Bu sürüm setup-android eylemini kullanmaz. GitHub Ubuntu runner üzerinde bulunan Android SDK komut satırı aracını bulur; Android 36 platformu ve Build Tools 36.0.0 paketlerini kurar; sonra orijinal Guardian build.sh dosyasını çalıştırır.

UYGULAMA:
1. ZIP'i aç.
2. GitHub deponda .github/workflows/android.yml dosyasını aç.
3. İçeriğinin tamamını sil ve ZIP'teki android.yml içeriğini yapıştır.
4. Commit changes yap.
5. Actions sekmesinden Build Guardian APK çalışmasını aç.
6. İşlem başarılı olursa Artifacts bölümünden Guardian-APK dosyasını indir.

Bu workflow orijinal kaynak kodu https://github.com/Lokside/vivo-guardian adresinden indirip derler.
APK çıktısı Guardian.apk dosyasıdır.

Not: Projenin geliştiricisi Global ROM'u test etmemiştir. X300 Pro Global üzerinde çalışması garanti değildir.
