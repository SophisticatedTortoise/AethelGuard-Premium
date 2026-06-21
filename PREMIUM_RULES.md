# Aethelguard Premium Rules

Bu dosya sadece **Aethelguard Premium** projesi icindir. Free surumun metadata, release,
config, build veya GitHub akisi bu dosyadaki kurallardan etkilenmeyecek.

## Product And Release Naming

- `sentinel` release adi Premium tarafinda emekliye ayrildi.
- Proje/urun adi **Aethelguard** olarak kalacak.
- **Aegis** proje adi degil, Premium tarafindaki ana/kategori update release adidir.
- **Aegis** sadece kategori update release'lerinde kullanilir; ara update ve kucuk
  fix release'leri Aegis adini almaz.
- Her checklenmis ve yayinlanmaya hazir kategori release'i **Aegis** adi ile
  adlandirilir. Kategori release'lerinde son iki segment zaten `.0.0` oldugu icin
  public tag/dosya adinda yazilmaz. Ornek dosya/tag mantigi:
  `aethelguard-v0.1-aegis.jar` ve `v0.1-aegis`.
- Her latest release bir kategori guncellemesi olacak ve o kategoriye ozel update ismi
  tasiyacak. Ornek: `Security Update`, `Access Control Update`, `Identity Core Update`.
- Ara guncellemeler Free surumdeki `-dev` tagiyle yayinlanmayacak.
- Premium tarafinda tum ara update ve kucuk fix release'leri tek sabit codename
  kullanir: **Runic**.
- Yeni ara update'lerde ayri ayri codename uretilmeyecek; kullanici degistirmedikce
  onceki ve sonraki tum ara release public adlari `runic` ile hizalanacak.
- Ara update dosya/tag formati `aethelguard-vX.X.X-runic.jar` ve
  `vX.X.X-runic` seklindedir. Dorduncu segment `0` ise public isimden dusurulur.
  Ornek: ic surum `v0.1.1.0` ise public isim `v0.1.1-runic` olur.
- Kucuk fix release'lerinde dorduncu segment `0` olmadigi icin public isimde kalir.
  Ornek: `aethelguard-v0.1.1.1-runic.jar`.
- Ara guncelleme isimleri bir sonraki ara guncellemeden odunc alinmayacak. Kucuk fixler
  mevcut ara guncellemenin alt kirilimi olarak ilerleyecek.

## Versioning Rules

- Premium surum semasi `vX.X.X.X` seklindedir.
- Birinci `X` milestone'u temsil eder.
- Premium icin ilk milestone, Web Panel oncesindeki 10 buyuk **Aegis** kategori
  update'inin tamamlanmasidir. Bu temel sistemler bitene kadar `v0.X.X.X`
  ailesinde ilerlenir.
- `v1.0.0.0`, Web Panel'e baslama esigidir; Web Panel'in kendisi degildir.
- `v1.0.0.0` sonrasi Web Panel kullanici ile ayrica detayli konusulup roadmap'e
  yeni bir donem olarak eklenecektir.
- Ikinci `X` kategori update'ini temsil eder. Ornek: `v0.1.0.0`, `v0.2.0.0`.
- Ucuncu `X` kategori icindeki ara update'i temsil eder.
- Dorduncu `X` mevcut ara update sonrasi gelen ekstra fikirleri, kucuk duzeltmeleri
  veya bug fixleri temsil eder.
- Public release tag, changelog ve jar adinda sondaki segment `0` ise yazilmaz.
- Kategori release public formati: `v0.K-aegis` ve
  `aethelguard-v0.K-aegis.jar`.
- Ara update public formati: `v0.K.A-runic` ve
  `aethelguard-v0.K.A-runic.jar`.
- Kucuk fix public formati: `v0.K.A.F-runic` ve
  `aethelguard-v0.K.A.F-runic.jar`.
- Her buyuk kategori guncellemesi 10 buyuk gelisimden olusacak.
- Bir kategori update'i icindeki 10 buyuk gelisim `v0.K.1.0`, `v0.K.2.0`,
  `v0.K.3.0` ... `v0.K.9.0` ve siradaki kategoriye gecis olarak `v0.(K+1).0.0`
  mantigiyla planlanacak.
- Ara guncelleme sonrasi gelen kucuk duzeltmeler `v0.K.A.1`, `v0.K.A.2` benzeri
  alt kirilimlarla yayinlanacak ve asla siradaki ara guncellemenin ismini kullanmayacak.
- Build alinacagi zaman surum mutlaka degisecek.
- Ayni surum adiyla ikinci build alinmayacak ve mevcut build dosyasinin uzerine
  yazilmayacak.
- Her surum icin build bir kere alinacak; build yeri, dosya adi ve changelog duzeni
  build oncesinde netlestirilecek.

## Release Gate

Bir ara veya latest release yayinlanmadan once su kontroller tamamlanacak:

- Bug-check.
- Config kontrolu.
- Messages kontrolu.
- Console languages kontrolu.
- Build changelog dosyasinin olusturulmasi veya guncellenmesi.

## Build Changelog Archive

- Free surumdeki yerel build changelog duzeni Premium icin de zorunludur.
- Her surumun kaynak changelog'u build oncesinde
  `changelogs/aethelguard-<public-version>.txt` yolunda hazirlanir.
- Changelog yalnizca bir onceki yayinlanan build'den mevcut build'e eklenen
  ozellikleri, duzeltmeleri, yeni config/message key'lerini ve o build'in
  dogrulamalarini icerir; eski surumlerin birikimli ozellik listesi yazilmaz.
- Basarili package build'i kaynak changelog'un birebir kopyasini JAR arsivindeki
  `jars/changelogs/aethelguard-<public-version>-changes.txt` yoluna koyar.
- Kaynak changelog yoksa package build'i tamamlanmis sayilmaz ve build akisi
  durdurulur; changelog sonradan hatirlanmak uzere atlanamaz.
- Backup alinirken ayni `-changes.txt` dosyasi da ilgili version backup klasorunde
  JAR'in yanina kopyalanir.
- Eski JAR changelog'lari silinmez veya yeni build'in icerigiyle ezilmez.
- Bu kural ilk kez `v0.1.9-runic` build'inde ve sonraki tum Premium build'lerde
  uygulanir.

## Feature Workflow

- Her ana kategori guncellemesine kodlamadan once sema cikarilacak.
- Bu semada 10 buyuk gelisimin hangi sirayla, hangi surumde ve ne kapsamla eklenecegi
  yazilacak.
- GUI iceren her update'e kodlamadan once, GUI'nin oyun icinde nasil gorunecegini
  gosteren tam bir envanter sablonu hazirlanip kullaniciya sunulacak.
- GUI sablonunda envanter boyutu, satir ve sutunlar, kullanilacak slotlar, butonlar,
  durum gostergeleri, bosluklar ve oyuncunun gorecegi temel yazi yerlesimleri acikca
  gosterilecek.
- Kullanici GUI sablonunu onaylamadan ilgili GUI'nin kodlamasina baslanmayacak.
- Onaylanan GUI sablonunda daha sonra yapilacak belirgin yerlesim veya gorunum
  degisiklikleri de kodlanmadan once kullaniciya gosterilecek.
- Yeni bir ozellik eklendigi anda kod denetimi yapilacak.
- Kodda eklenebilecek config key tespit edilirse kullanicidan ayrica onay beklenmeden
  ilgili config dosyasina eklenecek.
- Her ara release'in kodlamasi tamamlandiktan sonra ve push/release oncesinde, o ara
  release boyunca eklenen tum config key'leri aciklamalariyla birlikte kullaniciya
  raporlanacak.

## Customization Philosophy

- Temel motto: Her admin farkli dusunur; Aethelguard Premium, oyun ici onemli
  davranislari farkli sunucu tarzlarina uyacak kadar ozellestirilebilir yapacak.
- Oyun ici oyuncu deneyimini etkileyen mesajlar, GUI davranislari, captcha zorlugu,
  auth sureleri, recovery davranislari ve benzeri admin tercihleri config ile
  yonetilebilir olmali.
- Cok detayli, riskli veya belirli bir template'e gore hazirlanmis kisimlar
  varsayilan olarak admine acilmayacak. Bu kisimlari ozellestirilebilir yapmak,
  yanlis config ile plugin akisini veya gorunumunu bozabilecekse korunacak.
- GUI layout, slot sablonu, texture sablonu ve benzeri hassas alanlar ancak ayri bir
  advanced customization mantigi ve guclu validation ile dusunulecek.
- Console tarafi Aethelguard Premium'un marka ve gelistirici kimligini tasir.
  Console prefix, marka hissi, teknik imza ve reklam niteligindeki kimlik alanlari
  admine tamamen ozellestirilebilir yapilmayacak.
- Oyun icinde bunun tersi bir hassasiyet vardir: Plugin Aethelguard olsa bile,
  sunucu admininin oyuncularina kendi sunucu deneyimini sunabilmesi icin oyuncu
  tarafinda plugin adinin gereksiz gorunmesi tercih edilmeyecek.
- Config'e yeni key eklenirken bu denge korunacak: adminin oyun ici kontrolu artacak,
  fakat Aethelguard Premium'un console/teknik marka kimligi ve kirilmasi kolay
  template yapilari korunacak.

## Console Style

- Console uyarilari yesil renkte olacak.
- Console'daki diger tum yazilar mor renkte olacak.
- Prefix icin ayrica guzel ve ayirt edici bir renk secilecek.

## GitHub Flow

- Free repository veya free surum akisi, kullanici ozellikle free thread'inden yazmadikca
  degistirilmeyecek.
- Premium akisi sadece gizli Premium repository'ye gider:
  `Aethelster/Aethelguard-Premium`.
- Premium build, commit, push, tag veya release islemlerinde Free repository'ye
  kesinlikle dokunulmayacak.
- GitHub islemlerinde her zaman uygulama icindeki GitHub eklentisi/connector
  kullanilacak.
- Her yeni ozellikten sonra surum artisi yapilacak.
- Surum artisi ve gerekli kontrollerden sonra gizli Premium GitHub repository'sine
  push atilacak.
- Her build alininca ayni release akisi icinde ilgili surum GitHub Releases olarak
  eklenecek.
- Her build alininca jar otomatik olarak backup klasorune kopyalanacak.
- Build alinip push/release atilmadan birakilmayacak.

## Standing Notes

- Bir update'in kodlamasi ve zorunlu kontrolleri tamamlandiginda surum artisi,
  changelog, tek build, backup, Premium GitHub commit/push ve GitHub Release akisi
  ayrica komut veya onay beklenmeden otomatik tamamlanacak.
- Yalnizca kullanici acikca "build/push yapma", "lokalde birak" veya benzeri bir
  durdurma talimati verirse otomatik release akisi uygulanmayacak.
- Kullanici "build ve push" veya benzeri net bir release talebi verdiginde, bu talep
  release gate kontrolleri, version/changelog hazirligi, build, commit, push ve
  GitHub Release olusturma akisini birlikte kapsar.
- Kullanici "build" derse de bu, Premium kurallarinda tek basina jar uretmek degil;
  release gate kontrolleri, otomatik backup, Premium GitHub push ve GitHub Release
  akisini kapsayan tam build/release talebidir.
- Kullanici build talebi verdiginde backup, commit, push ve GitHub Release icin
  ayrica onay sorulmayacak; kullanici bu konuda Premium repo icin tam yetki vermistir.
- Her build yalnizca bir kere alinacak. Sonraki build gerekirse mevcut versiyonun
  ustune yazilmayacak; `vX.X.X.X` kurallarina gore yeni alt kirilim veya yeni ara
  surum adi kullanilacak.
- Build backup'i otomatik alinacak; kullanicidan backup onayi beklenmeyecek.
- Her build icin changelog `.txt` otomatik olusturulacak veya guncellenecek.
