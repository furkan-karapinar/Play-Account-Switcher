![Play Account Switcher: deri cüzdandan çekilen bir kart](docs/banner-tr.jpg)

# Play Account Switcher

**Root'lu bir Android telefonda uygulama içi satın almaların hangi Google hesabından ödeneceğini seçin. Uygulama silmeden, hesaptan çıkmadan, veri temizlemeden.**

[English](README.md) | **Türkçe** | [Deutsch](README.de.md) | [Français](README.fr.md) | [Español](README.es.md) | [Italiano](README.it.md) | [Português](README.pt.md) | [Русский](README.ru.md)

> [!IMPORTANT]
> **Root** gerekir. Uygulama, Play Store'un kendi veritabanını değiştirir; bir Play Store güncellemesi onu
> bozabilir. Şimdiye kadar tek telefonda denendi: [Denendiği sürümler](#denendiği-sürümler). Google ile bağlantısı yoktur.

https://github.com/user-attachments/assets/4dab0df0-3059-41b1-b9f3-5d66b7a91da7

Tanıtım filmi: 1 dk 16 sn, sesli · [filmi indir](docs/tanitim-tr.mp4?raw=true) · [altyazı](docs/tanitim-tr.srt)  
*Filmdeki satın alma ekranları temsilî çizimdir, hesaplar örnektir. Ses yapay seslendirmedir.*

| Tanıtım | Hesaplar | Ayarlar | Renkler |
|---|---|---|---|
| ![Animasyonlu tanıtım: bir el kartı cepten yukarı çekiyor, sonra yana kaydırıyor](docs/guide-tr.gif) | ![Ana ekran: ödeme yapan hesap cüzdanın dışında, diğerleri cepte](docs/main-tr.jpg) | ![Ayarlar: dil, deri rengi, gizlilik, kutucuk, geri yükleme](docs/settings-tr.jpg) | ![Aynı ekran lacivert deriyle](docs/color-tr.jpg) |

*Görüntülerdeki hesaplar ve fotoğraflar örnektir; uygulamanın örnek verili bir kopyasında çekildi.*

## Neden yazdım

Telefonumda iki Google hesabı var, bakiyem ikincisinde. Yüklü uygulamalar ise hep birincisinden ödeme
istiyordu. Bilinen yollar uygulamayı öbür hesaptan yeniden kurmak, birinci hesaptan çıkmak ya da Play
Store'un verilerini silmek. Hiçbirini yapmak istemedim.

Play Store, yüklü her uygulama için bir hesap kaydı tutuyor. Play Account Switcher bu kaydı bütün uygulamalarda tek
seferde değiştiriyor.

## Ne yapar

- Telefondaki her Google hesabını bir kart olarak gösterir. Yukarı kaydırdığınız kart ödeme hesabı olur.
- **O hesabın Play kitaplığında bulunan** bütün uygulamaları değiştirir, kalanlara dokunmaz. Kaç uygulamanın
  değiştiği ekranda yazar: `64/64 uygulamaya uygulandı`.
- Her uygulamanın ilk hesabını saklar, isterseniz hepsini geri yükler.
- Hızlı Ayarlar kutucuğu: tek dokunuşla sıradaki hesaba geçer.
- Kartlardaki e-posta adresini ve adı maskeleyebilir.
- Türkçe, İngilizce, Almanca, Fransızca, İspanyolca, İtalyanca, Portekizce ve Rusça. Siz seçene kadar
  sistem dilini kullanır.
- Altı deri rengi.

### Ne yapmaz

- Satın alma yapmaz, fiyat değiştirmez, hesaplar arasında bakiye taşımaz, ödemeyi atlatmaz.
- Uygulamayı hiç almamış bir hesabı kullanamaz. O hesapla uygulamanın Play Store sayfasını açıp bir kez
  yükleyin; uygulama böylece hesabın kitaplığına girer.
- Oyunun ya da uygulamanın **içinde** oturum açtığınız hesabı değiştirmez, yalnızca Google Play'in ödeme aldığı
  hesabı değiştirir.
- Yalnızca telefonun ana kullanıcısında çalışır; iş profilini ve ikinci kullanıcıları kapsamaz.

## Gerekenler

- Android 12 (API 31) veya üstü
- `su` komutu veren bir root. KernelSU ile denendi; Magisk'te de çalışması beklenir ama denenmedi
- Google Play Store ve oturumu açık en az iki Google hesabı

### Denendiği sürümler

| | |
|---|---|
| Telefon | POCO F7 (25053PC47G) |
| Sistem | Android 16 (API 36), HyperOS OS3.0.11.0.WOLCNXM, güvenlik yaması 2026-01-01 |
| Root | KernelSU 3.0.1 (32967) |
| Google Play Store | 48.1.28-31 (84812830) |
| Google Play Hizmetleri | 26.49.34 (264934035) |
| Google Services Framework | 16-13928101 |

Başka bir telefonda ya da Play Store sürümünde denerseniz sonucu bu bilgilerle birlikte issue olarak yazın.

## Kurulum ve kullanım

1. APK'yı [Releases](https://github.com/furkan-karapinar/Play-Account-Switcher/releases) sayfasından indirip kurun.
2. Uygulamayı açıp root izni verin. KernelSU'da izni yönetici uygulamasından açmanız gerekir.
3. Sağa sola kaydırıp hesabı bulun, kartını yukarı kaydırın. İlk açılışta kısa bir animasyon bunu gösterir;
   sol alttaki soru işareti onu yeniden açar.
4. Açık bir oyun ya da uygulama varsa kapatıp yeniden açın.
5. Satın almayı onaylamadan önce Google Play'in ödeme penceresinde yazan hesaba bakın.

**Geri almak için:** Ayarlar → İlk haline döndür. Bunu Play Account Switcher'ı kaldırmadan önce yapın; uygulamayı
kaldırmak hesapları eski haline getirmez.

## Nasıl çalışıyor

```mermaid
flowchart TD
    A[Kart yukarı kaydırılır] --> B["su, ardından app_process Core'u root olarak çalıştırır"]
    B --> C[Play Store durdurulur]
    C --> D[Her uygulamanın ilk hesabı saklanır]
    D --> E["Yeni hesap localappstate.db'ye<br/>tek işlemde yazılır"]
    E --> F[Dosya sahipliği ve SELinux etiketi Play Store'a geri verilir]
    F --> G[Play Store sonraki açılışında yeni kaydı okur]
```

Burada Play Store'un iki veritabanı önemli:

- `localappstate.db` içinde her uygulama için bir satır ve `account` sütunu var.
- `library.db` hangi uygulamanın hangi hesaba ait olduğunu tutuyor.

Denemelerde görülen kural şu: Play Store, `localappstate.db`'deki hesap uygulamaya **sahipse** ödemeyi ondan
alıyor. Sahip değilse uygulamaya sahip ilk hesaba dönüyor. Play Account Switcher bu yüzden yalnızca seçilen hesabın sahip
olduğu uygulamalara dokunuyor; sayaç da aynı kuralı izliyor.

Play Store bu kayıtları bellekte de tuttuğu için değişiklikten önce durduruluyor. Verileri silinmiyor.

Arka planda çalışan bir servis ya da Xposed modülü yok. Root olarak çalışan tek parça
[`Core.java`](src/tr/playhesap/Core.java); açılıyor, tek iş yapıp kapanıyor.

## İzinler

| İzin | Neden |
|---|---|
| Root | Play Store kayıtlarını okuyup değiştirmek, hesap listesini okumak |
| `QUERY_ALL_PACKAGES` | Yalnızca hâlâ yüklü olan uygulamaları saymak |
| `INTERNET` | Profil fotoğrafının büyüğünü Google'ın görsel sunucusundan, her fotoğraf için bir kez indirmek |

Bu indirme dışında uygulama ağa bağlanmaz. Sunucusu, analitiği ve reklamı yoktur.

## Okuduğu ve değiştirdiği dosyalar

**Okuduğu**

| Dosya | Aldığı bilgi |
|---|---|
| `/data/system_de/0/accounts_de.db` | Google hesaplarının adları. Parolalar ve oturum anahtarları başka bir dosyadadır, o dosya hiç açılmaz |
| `…/com.android.vending/databases/library.db` | Hangi uygulamanın hangi hesaba ait olduğu |
| `…/com.android.vending/databases/localappstate.db` | Her uygulama için kayıtlı hesap |
| `…/com.android.vending/shared_prefs/finsky.xml` | Hesapların Play ülkesi (para birimi işareti için) |
| `…/com.google.android.gms/files/images/people/` | Küçük profil fotoğrafı |
| `…/com.google.android.gms/files/managed/mdisync/` | Ad ve profil fotoğrafının adresi |

**Değiştirdiği**

| Dosya | Değişen |
|---|---|
| `…/com.android.vending/databases/localappstate.db` | Yalnızca `appstate` tablosunun `account` sütunu |
| `/data/adb/playhesap/ilk-yedek.tsv` | Uygulamanın oluşturduğu yedek: her uygulamanın ilk hesabı. Geri yüklemeden sonra silinir |
| Play Account Switcher'ın kendi verileri | Dil, renk, maskeleme, son seçilen hesap, indirilen profil fotoğrafları |

`…` yerine `/data/data` gelir.

## Derleme

Bash (Windows'ta Git Bash), JDK 17 veya üstü ve platform 36 ile build-tools 36.0.0 kurulu bir Android SDK
yeterli. Gradle ve ek kitaplık yok.

```bash
git clone https://github.com/furkan-karapinar/Play-Account-Switcher.git
cd Play-Account-Switcher
./build.sh
```

Çıkan `PlayAccountSwitcher.apk`, Android hata ayıklama anahtarınızla (`~/.android/debug.keystore`) imzalanır. SDK
varsayılan klasöründe değilse `ANDROID_HOME` değişkenini ayarlayın. Kendi derlediğiniz APK, Releases'tekinin
üstüne kurulamaz; imzaları farklıdır.

| Dosya | Görevi |
|---|---|
| `Core.java` | Root tarafı: veritabanlarını okur ve yazar, yedekler, geri yükler |
| `Wallet.java` | `Core`'u çalıştırır, çıktısını hesaplara çevirir |
| `MainActivity.java` | Cüzdan ekranı ve kaydırma |
| `GuideActivity.java` | Animasyonlu tanıtım |
| `CardView.java`, `PocketView.java`, `Skin.java` | Çizim: kartlar, cep, deri |
| `SettingsActivity.java`, `Prefs.java` | Ayarlar ve diller |
| `SwitchTile.java` | Hızlı Ayarlar kutucuğu |

Yeni dil eklemek için `res/values/strings.xml` dosyasını `res/values-xx/` altına kopyalayıp çevirin, sonra
`Prefs.java` içindeki `LANGUAGES` listesine `xx` ekleyin.

## Durum

Kendi telefonum için yazdım, orada kullanıyorum. Issue ve pull request'lere açığım; her telefon ve Play Store
sürümü için destek sözü veremem. Kullanım sorumluluğu size aittir.

## Lisans

[MIT](LICENSE), © Furkan Karapınar. Telif satırını ve lisans metnini koruduğunuz sürece kodu kullanabilir,
değiştirebilir ve paylaşabilirsiniz. Rubik yazı tipi [SIL Open Font License](licenses/Rubik-OFL.txt) ile dağıtılır.

Google Play ve Android, Google LLC'nin markalarıdır. Bu proje Google tarafından yapılmamış ya da onaylanmamıştır.
