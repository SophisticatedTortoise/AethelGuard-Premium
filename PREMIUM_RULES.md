# AethelGuard Premium Rules

Bu dosya sadece **AethelGuard Premium** projesi içindir. Free sürümün metadata, release,
config, build veya GitHub akışı bu dosyadaki kurallardan etkilenmeyecek.

## Product And Release Naming

- `sentinel` release adı Premium tarafında emekliye ayrıldı.
- Proje/ürün adı **AethelGuard** olarak kalacak.
- **Aegis** proje adı değil, Premium tarafındaki ana/kategori update release adıdır.
- **Aegis** sadece kategori update release'lerinde kullanılır; ara update ve küçük
  fix release'leri Aegis adını almaz.
- Her checklenmiş ve yayınlanmaya hazır kategori release'i **Aegis** adı ile
  adlandırılır. Kategori release'lerinde son iki segment zaten `.0.0` olduğu için
  public tag/dosya adında yazılmaz. Örnek dosya/tag mantığı:
  `AethelGuard-v0.1-aegis.jar` ve `v0.1-aegis`.
- Her latest release bir kategori güncellemesi olacak ve o kategoriye özel update ismi
  taşıyacak. Örnek: `Security Update`, `Access Control Update`, `Identity Core Update`.
- Ara güncellemeler Free sürümdeki `-dev` tagiyle yayınlanmayacak.
- Premium tarafında tüm ara update ve küçük fix release'leri tek sabit codename
  kullanır: **Runic**.
- Yeni ara update'lerde ayrı ayrı codename üretilmeyecek; kullanıcı değiştirmedikçe
  önceki ve sonraki tüm ara release public adları `runic` ile hizalanacak.
- Ara update dosya/tag formatı `AethelGuard-vX.X.X-runic.jar` ve
  `vX.X.X-runic` şeklindedir. Dördüncü segment `0` ise public isimden düşürülür.
  Örnek: iç sürüm `v0.1.1.0` ise public isim `v0.1.1-runic` olur.
- Küçük fix release'lerinde dördüncü segment `0` olmadığı için public isimde kalır.
  Örnek: `AethelGuard-v0.1.1.1-runic.jar`.
- Ara güncelleme isimleri bir sonraki ara güncellemeden ödünç alınmayacak. Küçük fixler
  mevcut ara güncellemenin alt kırılımı olarak ilerleyecek.

## Versioning Rules

- Premium sürüm şeması `vX.X.X.X` şeklindedir.
- Birinci `X` milestone'u temsil eder.
- Premium için ilk milestone, Web Panel öncesindeki 10 büyük **Aegis** kategori
  update'inin tamamlanmasıdır. Bu temel sistemler bitene kadar `v0.X.X.X`
  ailesinde ilerlenir.
- `v1.0.0.0`, Web Panel'e başlama eşiğidir; Web Panel'in kendisi değildir.
- `v1.0.0.0` sonrası Web Panel kullanıcı ile ayrıca detaylı konuşulup roadmap'e
  yeni bir dönem olarak eklenecektir.
- İkinci `X` kategori update'ini temsil eder. Örnek: `v0.1.0.0`, `v0.2.0.0`.
- Üçüncü `X` kategori içindeki ara update'i temsil eder.
- Dördüncü `X` mevcut ara update sonrası gelen ekstra fikirleri, küçük düzeltmeleri
  veya bug fixleri temsil eder.
- Public release tag, changelog ve jar adında sondaki segment `0` ise yazılmaz.
- Kategori release public formatı: `v0.K-aegis` ve
  `AethelGuard-v0.K-aegis.jar`.
- Ara update public formatı: `v0.K.A-runic` ve
  `AethelGuard-v0.K.A-runic.jar`.
- Küçük fix public formatı: `v0.K.A.F-runic` ve
  `AethelGuard-v0.K.A.F-runic.jar`.
- Her büyük kategori güncellemesi 10 büyük gelişimden oluşacak.
- Bir kategori update'i içindeki 10 büyük gelişim `v0.K.1.0`, `v0.K.2.0`,
  `v0.K.3.0` ... `v0.K.9.0` ve sıradaki kategoriye geçiş olarak `v0.(K+1).0.0`
  mantığıyla planlanacak.
- Ara güncelleme sonrası gelen küçük düzeltmeler `v0.K.A.1`, `v0.K.A.2` benzeri
  alt kırılımlarla yayınlanacak ve asla sıradaki ara güncellemenin ismini kullanmayacak.
- Build alınacağı zaman sürüm mutlaka değişecek.
- Aynı sürüm adıyla ikinci build alınmayacak ve mevcut build dosyasının üzerine
  yazılmayacak.
- Her sürüm için build bir kere alınacak; build yeri, dosya adı ve changelog düzeni
  build öncesinde netleştirilecek.

## Release Gate

Bir ara veya latest release yayınlanmadan önce şu kontroller tamamlanacak:

- Bug-check.
- Config kontrolü.
- Messages kontrolü.
- Console languages kontrolü.
- Build changelog dosyasının oluşturulması veya güncellenmesi.

## Build Changelog Archive

- Ortak Free/Premium release ve changelog standardı için `RELEASE_CHANGELOG_RULES.md`
  kaynak kabul edilir.
- Yeni build changelog'ları Markdown formatında hazırlanır:
  `changelogs/<finalName>.md`.
- Package build sonrası arşiv kopyası `jars/changelogs/<finalName>-changelog.md`
  yolunda bulunur.
- Bu bölümdeki eski `.txt` örnekleri yalnızca legacy release geçmişi için geçerlidir;
  yeni buildlerde `.md` standardı uygulanır.
- Free sürümdeki yerel build changelog düzeni Premium için de zorunludur.
- Her sürümün kaynak changelog'u build öncesinde
  `changelogs/aethelguard-<public-version>.txt` yolunda hazırlanır.
- Changelog yalnızca bir önceki yayınlanan build'den mevcut build'e eklenen
  özellikleri, düzeltmeleri, yeni config/message key'lerini ve o build'in
  doğrulamalarını içerir; eski sürümlerin birikimli özellik listesi yazılmaz.
- Başarılı package build'i kaynak changelog'un birebir kopyasını JAR arşivindeki
  `jars/changelogs/aethelguard-<public-version>-changes.txt` yoluna koyar.
- Kaynak changelog yoksa package build'i tamamlanmış sayılmaz ve build akışı
  durdurulur; changelog sonradan hatırlanmak üzere atlanamaz.
- Backup alınırken aynı `-changes.txt` dosyası da ilgili version backup klasöründe
  JAR'in yanına kopyalanır.
- Eski JAR changelog'lari silinmez veya yeni build'in içeriğiyle ezilmez.
- Bu kural ilk kez `v0.1.9-runic` build'inde ve sonraki tüm Premium build'lerde
  uygulanır.

## Feature Workflow

- Her ana kategori güncellemesine kodlamadan önce şema çıkarılacak.
- Bu semada 10 büyük gelişimin hangi sırayla, hangi sürümde ve ne kapsamla ekleneceği
  yazılacak.
- GUI içeren her update'e kodlamadan önce, GUI'nin oyun içinde nasıl görüneceğini
  gösteren tam bir envanter şablonu hazırlanıp kullanıcıya sunulacak.
- GUI şablonunda envanter boyutu, satır ve sütunlar, kullanılacak slotlar, butonlar,
  durum göstergeleri, boşluklar ve oyuncunun göreceği temel yazı yerleşimleri açıkça
  gösterilecek.
- Kullanıcı GUI şablonunu onaylamadan ilgili GUI'nin kodlamasına başlanmayacak.
- Onaylanan GUI şablonunda daha sonra yapılacak belirgin yerleşim veya görünüm
  değişiklikleri de kodlanmadan önce kullanıcıya gösterilecek.
- Premium GUI layout standardı:
  - Ana GUI'ler mümkün olduğunda 6x9 tasarlanacak; en alt satır kontrol satırı olacak.
  - Ana GUI kontrol satırında yenileme ve çıkış tuşları bulunacak.
  - Alt GUI'ler mümkün olduğunda 5x9 tasarlanacak; en alt satır kontrol satırı olacak.
  - Alt GUI kontrol satırında geri ve çıkış tuşları zorunlu olacak; ekran verisi
    yenilenebiliyorsa yenileme tuşu da aynı satırda yer alacak.
  - İçerik satırları ile kontrol satırı arasında en az bir tam filler/boş nefes satırı
    bırakılacak.
  - Var olan veya yeni GUI'lerde ana navigasyon tuşları içerik slotlarının arasına
    sıkıştırılmayacak; simetri bozuluyorsa layout yeniden düzenlenecek.
- Yeni bir özellik eklendiği anda kod denetimi yapılacak.
- Kodda eklenebilecek config key tespit edilirse kullanıcıdan ayrıca onay beklenmeden
  ilgili config dosyasına eklenecek.
- Her ara release'in kodlaması tamamlandıktan sonra ve push/release öncesinde, o ara
  release boyunca eklenen tüm config key'leri açıklamalarıyla birlikte kullanıcıya
  raporlanacak.

## Customization Philosophy

- Temel motto: Her admin farklı düşünür; AethelGuard Premium, oyun içi önemli
  davranışları farklı sunucu tarzlarına uyacak kadar özelleştirilebilir yapacak.
- Oyun içi oyuncu deneyimini etkileyen mesajlar, GUI davranışları, captcha zorluğu,
  auth süreleri, recovery davranışları ve benzeri admin tercihleri config ile
  yönetilebilir olmalı.
- Çok detaylı, riskli veya belirli bir template'e göre hazırlanmış kısımlar
  varsayılan olarak admine açılmayacak. Bu kısımları özelleştirilebilir yapmak,
  yanlış config ile plugin akışını veya görünümünü bozabilecekse korunacak.
- GUI layout, slot şablonu, texture şablonu ve benzeri hassas alanlar ancak ayrı bir
  advanced customization mantığı ve güçlü validation ile düşünülecek.
- Console tarafı AethelGuard Premium'un marka ve geliştirici kimliğini taşır.
  Console prefix, marka hissi, teknik imza ve reklam niteliğindeki kimlik alanları
  admine tamamen özelleştirilebilir yapılmayacak.
- Oyun içinde bunun tersi bir hassasiyet vardır: Plugin AethelGuard olsa bile,
  sunucu admininin oyuncularına kendi sunucu deneyimini sunabilmesi için oyuncu
  tarafında plugin adının gereksiz görünmesi tercih edilmeyecek.
- Config'e yeni key eklenirken bu denge korunacak: adminin oyun içi kontrolü artacak,
  fakat AethelGuard Premium'un console/teknik marka kimliği ve kırılması kolay
  template yapıları korunacak.

## Console Style

- Console uyarıları yeşil renkte olacak.
- Console'daki diğer tüm yazılar mor renkte olacak.
- Prefix için ayrıca güzel ve ayırt edici bir renk seçilecek.

## GitHub Flow

- Free repository veya free sürüm akışı, kullanıcı özellikle free thread'inden yazmadıkça
  değiştirilmeyecek.
- Premium akışı sadece gizli Premium repository'ye gider:
  `Aethelster/AethelGuard-Premium`.
- Premium build, commit, push, tag veya release işlemlerinde Free repository'ye
  kesinlikle dokunulmayacak.
- GitHub işlemlerinde her zaman uygulama içindeki GitHub eklentisi/connector
  kullanılacak.
- Her yeni özellikten sonra sürüm artışı yapılacak.
- Sürüm artışı ve gerekli kontrollerden sonra gizli Premium GitHub repository'sine
  push atılacak.
- Her build alınınca aynı release akışı içinde ilgili sürüm GitHub Releases olarak
  eklenecek.
- Her build alınınca jar otomatik olarak backup klasörüne kopyalanacak.
- Build alınıp push/release atılmadan bırakılmayacak.

## Standing Notes

- Bir update'in kodlaması ve zorunlu kontrolleri tamamlandığında sürüm artışı,
  changelog, tek build, backup, Premium GitHub commit/push ve GitHub Release akışı
  ayrıca komut veya onay beklenmeden otomatik tamamlanacak.
- Yalnızca kullanıcı açıkça "build/push yapma", "lokalde bırak" veya benzeri bir
  durdurma talimatı verirse otomatik release akışı uygulanmayacak.
- Kullanıcı "build ve push" veya benzeri net bir release talebi verdiğinde, bu talep
  release gate kontrolleri, version/changelog hazırlığı, build, commit, push ve
  GitHub Release oluşturma akışını birlikte kapsar.
- Kullanıcı "build" derse de bu, Premium kurallarında tek başına jar üretmek değil;
  release gate kontrolleri, otomatik backup, Premium GitHub push ve GitHub Release
  akışını kapsayan tam build/release talebidir.
- Kullanıcı build talebi verdiğinde backup, commit, push ve GitHub Release için
  ayrıca onay sorulmayacak; kullanıcı bu konuda Premium repo için tam yetki vermiştir.
- Her build yalnızca bir kere alınacak. Sonraki build gerekirse mevcut versiyonun
  üstüne yazılmayacak; `vX.X.X.X` kurallarına göre yeni alt kırılım veya yeni ara
  sürüm adı kullanılacak.
- Build backup'i otomatik alınacak; kullanıcıdan backup onayı beklenmeyecek.
- Her build için changelog `.txt` otomatik oluşturulacak veya güncellenecek.
