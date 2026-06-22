# Aethelguard Premium Roadmap Draft

Bu dosya Aethelguard Premium icin taslak yol haritasidir. Free surume uygulanmaz.

## Milestone Rule

- `v0.X.X.X` cizgisi Web Panel oncesi 10 buyuk Aegis kategori update'ini kapsar.
- `v1.0.0.0`, Web Panel'in kendisi degil Web Panel donemine baslama esigidir.
- Web Panel, `v1.0.0.0` sonrasi kullanici ile ayrica detayli konusulup yeni bir
  roadmap donemi olarak eklenecektir.
- Staff performance, ayin yetkilisi, web raporlari ve panel ekranlari Web Panel
  doneminde detaylandirilacak; `v0` cizgisinde yalnizca gerekli veri temeli hazirlanir.

## Proposed v0 Category Updates

### v0.1.0.0-aegis - Identity UX Update

Oyuncunun auth ve hesap guvenligi ayarlarini komut ezberlemeden yonetebilmesi.

- `v0.1.1.0` Advanced PIN core: tamamlandi; mevcut PIN sistemi secilebilir auth yontemi olarak guclendirildi.
- `v0.1.2.0` Player auth preference: Runic kapsaminda tamamlandi; oyuncunun password/PIN tercihi YAML ve MySQL tarafinda kalici saklaniyor.
- `v0.1.3.0` Admin default auth mode: Runic kapsaminda tamamlandi; sunucu varsayilan auth yontemi ve oyuncu mod degistirme izni config ile yonetiliyor.
- `v0.1.4.0` Player settings GUI shell: tamamlandi; ana oyuncu guvenlik menusu,
  auth mode secim ekrani ve salt-okunur hesap bilgileri ekrani eklendi.
- `v0.1.5.0` Password management GUI: tamamlandi; oyuncu sifre yonetim GUI'si,
  guvenli chat input modu ve GUI'ye geri donen sifre degistirme akisi eklendi.
- `v0.1.6.0` PIN management GUI: tamamlandi; PIN durum ekrani, PIN olusturma,
  PIN degistirme, auth mode gecisi ve recovery reset uyumluluk girisi eklendi.
- `v0.1.7.0` 2FA GUI controls: tamamlandi; 3x3 Dropper yonetim ekrani,
  durum goruntuleme ve korumali chat input ile 2FA acma/kapatma akislari eklendi.
- `v0.1.8.0` Recovery GUI controls: tamamlandi; 27 slot Recovery Management GUI,
  guvenli security question input, recovery method secimi ve backup code yenileme
  akislari eklendi.
- `v0.1.8.1` Config sync log controls: config layout duzeltme bildirimini ve
  tasinan key detaylarini ayri ayri acip kapatan console ayarlari eklendi.
- `v0.1.8.2` Refresh feedback and PIN layout polish: yenileme tusu bulunan
  account GUI'lerine gecici filler animasyonu ve PIN yonetim ekranina simetrik
  alt kontrol sirasi eklendi.
- `v0.1.9.0` Session/autologin controls: kodlama tamamlandi; 27 slot Session / Auto Login
  GUI'si, oyuncu tercihi, aktif session goruntuleme/iptal ve tum Account Security
  GUI'lerinde crash-safe inventory gizleme eklendi ve Runic release akisi tamamlandi.
  Oyun ici GUI ve restart-recovery senaryolarinin canli sunucuda manuel testi onerilir.
- `v0.1.9.1` PIN-verified password creation: PIN-only hesaplarda Password Management
  butonu Şifre Oluştur olarak değişir; PIN GUI açıksa mevcut keypad, kapalıysa
  korumalı chat doğrulaması kullanılarak ilk şifre oluşturulur, mod PASSWORD yapılır
  ve Runic fix release akışı tamamlanır.
- `v0.2.0.0-aegis` Identity UX release gate: bug-check, config, messages, console language ve build release.

### v0.2.0.0-aegis - Command Center Update

Yetkililerin auth yonetimini oyun icinden panel ile yapabilmesi.

- `v0.2.1.0` Admin GUI shell: Aethelguard admin kontrol paneli.
- `v0.2.2.0` Player search flow: oyuncu arama ve hedef oyuncu secimi.
- `v0.2.3.0` Player auth status view: login, PIN, 2FA, recovery ve session durumlari.
- `v0.2.4.0` Session admin actions: session silme ve oyuncuyu unlogin yapma.
- `v0.2.5.0` Credential reset actions: sifre ve PIN resetleme.
- `v0.2.6.0` Security reset actions: 2FA ve security question resetleme.
- `v0.2.7.0` Account unregister action: hesap unregister akisi ve onay guvenligi.
- `v0.2.8.0` IP and linked accounts view: IP bilgisi, bagli hesaplar ve account linking temeli.
- `v0.2.9.0` Diagnostics from GUI: admin panelden diagnostics ve bildirim merkezi girisi.
- `v0.3.0.0-aegis` Command Center release gate: bug-check, config, messages, console language ve build release.

### v0.3.0.0-aegis - Moderation Core Update

Premium'un auth disindaki profesyonel moderasyon temelini kurmasi.

- `v0.3.1.0` Punishment data model: ban, mute, warn ve kick kayit yapisi.
- `v0.3.2.0` Case system core: her ceza islemi icin case numarasi ve temel dosya.
- `v0.3.3.0` `/ban` and `/kick`: temel ban ve kick komutlari.
- `v0.3.4.0` `/mute` and chat enforcement: mute komutu ve chat engeli.
- `v0.3.5.0` `/tempban` and `/tempmute`: sureli ban ve mute sistemi.
- `v0.3.6.0` `/warn`: uyari sistemi ve oyuncu gecmisi.
- `v0.3.7.0` Evidence notes: yetkilinin isleme kanit linki/not ekleyebilmesi.
- `v0.3.8.0` Punishment expiry worker: sureli cezalarin otomatik acilmasi.
- `v0.3.9.0` Punishment permissions and audit: yetki kontrolleri, standart sebep/sure presetleri ve audit.
- `v0.4.0.0-aegis` Moderation Core release gate: bug-check, config, messages, console language ve build release.

### v0.4.0.0-aegis - Moderation GUI Update

Yetkilinin hedef oyuncu uzerinden tek panelle islem yapabilmesi.

- `v0.4.1.0` Player moderation profile command: `/aethelguard player <player>` akisi.
- `v0.4.2.0` Player moderation GUI shell: hedef oyuncu paneli.
- `v0.4.3.0` Quick ban/kick actions: tek tikla ban ve kick.
- `v0.4.4.0` Quick mute/warn actions: tek tikla mute ve warn.
- `v0.4.5.0` Duration selection GUI: sureli ceza secim paneli.
- `v0.4.6.0` Chat duration and evidence input: sure/kanit/notu chatten girme akisi.
- `v0.4.7.0` Player history view: ceza, case ve auth gecmisi goruntuleme.
- `v0.4.8.0` Action confirmation layer: riskli islemler icin onay katmani.
- `v0.4.9.0` Moderator UX polish: panel gezinme, geri donus ve yetki mesajlari.
- `v0.5.0.0-aegis` Moderation GUI release gate: bug-check, config, messages, console language ve build release.

### v0.5.0.0-aegis - Integrations Update

Premium'un buyuk sunucu ekosistemleriyle temiz calismasi.

- `v0.5.1.0` Integration detector core: soft-dependency algilama ve durum raporu.
- `v0.5.2.0` ItemsAdder detection: ItemsAdder hook ve item cozumu.
- `v0.5.3.0` Nexo detection: Nexo hook ve item cozumu.
- `v0.5.4.0` Oraxen detection: Oraxen hook ve item cozumu.
- `v0.5.5.0` Custom GUI item resolver: GUI itemlerini entegrasyonlara gore secme.
- `v0.5.6.0` Custom model data fallback: native custom model data destegi.
- `v0.5.7.0` Resource-pack GUI profiles: admin icin gorunum profilleri.
- `v0.5.8.0` 2FA visual extension: QR/gorsel fikirleri icin altyapi.
- `v0.5.9.0` LuckPerms presets: helper, moderator, senior moderator, admin ve owner permission presetleri.
- `v0.6.0.0-aegis` Integrations release gate: bug-check, config, messages, console language ve build release.

### v0.6.0.0-aegis - Discord Trust Update

Discord ticket/sikayet akisini ve yetkili sikayet kayitlarini kurmasi.

- `v0.6.1.0` Discord integration core: bot/webhook modu icin temel altyapi.
- `v0.6.2.0` Ticket config switch: ticket sistemini configden acma/kapatma.
- `v0.6.3.0` In-game complaint command: oyuncunun oyun icinden sikayet olusturmasi.
- `v0.6.4.0` Complaint target staff flow: sikayet edilen yetkiliyi secme/dogrulama.
- `v0.6.5.0` Discord delivery: sikayeti Discord kanalina iletme.
- `v0.6.6.0` Complaint storage: sikayetleri kalici kayit altina alma.
- `v0.6.7.0` Staff complaint history base: web panel icin ham sikayet gecmisi verisi.
- `v0.6.8.0` Complaint status workflow: acik, inceleniyor, kapandi durumlari.
- `v0.6.9.0` Privacy and abuse controls: cooldown, rate-limit ve yetki denetimi.
- `v0.7.0.0-aegis` Discord Trust release gate: bug-check, config, messages, console language ve build release.

### v0.7.0.0-aegis - Intelligence Logs Update

Web panelden once gerekli detayli veri ve raporlama temelini hazirlamasi.

- `v0.7.1.0` Event log foundation: auth, session ve moderation event kayit standardi.
- `v0.7.2.0` Player activity tracking: giris, cikis, gun/saat aktiflikleri.
- `v0.7.3.0` Login attempt analytics: login denemeleri, timeout ve risk kayitlari.
- `v0.7.4.0` Punishment and case analytics: ban, mute, kick, warn ve case gecmisi.
- `v0.7.5.0` Staff action tracking base: yetkilinin yaptigi islemler icin ham veri.
- `v0.7.6.0` Staff active time tracking base: online sure ve aktif saatler icin ham veri.
- `v0.7.7.0` Player monthly summary data: son 1 ay aktivite ozeti verisi.
- `v0.7.8.0` Export/report commands: dosyaya veya mesaja rapor cikarma.
- `v0.7.9.0` Database cleanup and retention: log saklama, temizleme ve performans ayarlari.
- `v0.8.0.0-aegis` Intelligence Logs release gate: bug-check, config, messages, console language ve build release.

### v0.8.0.0-aegis - Risk Engine Update

Adaptive security'nin Premium evrimi olarak hesap ve giris risklerini akilli sekilde yonetmesi.

- `v0.8.1.0` Risk score foundation: oyuncu bazli risk puani ve neden listesi.
- `v0.8.2.0` New IP and account relation checks: yeni IP, ortak IP ve bagli hesap sinyalleri.
- `v0.8.3.0` Failed login and timeout signals: hatali giris, timeout ve brute-force riskleri.
- `v0.8.4.0` Location/device anomaly hooks: ulke/sehir/cihaz degisimi icin genisletilebilir altyapi.
- `v0.8.5.0` VPN/proxy suspicion hooks: harici servis gerektirmeyen temel suphe altyapisi.
- `v0.8.6.0` Risk actions: ekstra captcha, 2FA zorunlulugu, gecici kilit ve admin uyarisi.
- `v0.8.7.0` Linked account alerts: banli/supheli hesapla iliskili yeni hesap uyarilari.
- `v0.8.8.0` Risk history view: admin GUI ve log sistemi icin risk gecmisi.
- `v0.8.9.0` Risk tuning and false-positive controls: esik degerler, whitelist ve guvenli IP davranisi.
- `v0.9.0.0-aegis` Risk Engine release gate: bug-check, config, messages, console language ve build release.

### v0.9.0.0-aegis - Operations Update

Kurulum, tasima ve buyuk sunucu yonetimini kolaylastiran operasyon araclari.

- `v0.9.1.0` Setup wizard shell: `/aethelguard setup` akisi.
- `v0.9.2.0` Auth setup wizard: auth modu, PIN, 2FA ve recovery secimleri.
- `v0.9.3.0` Database setup wizard: storage tipi ve baglanti kontrolu.
- `v0.9.4.0` Language setup wizard: messages dili ve eksik dil kontrolu.
- `v0.9.5.0` LuckPerms setup assistant: permission presetlerini kurma/onizleme.
- `v0.9.6.0` Discord setup assistant: webhook/bot baglantisi ve test mesaji.
- `v0.9.7.0` Free to Premium migration scan: eski config ve veri yapisini algilama.
- `v0.9.8.0` Migration preview and apply: tasima onizlemesi, yedekleme ve uygulama.
- `v0.9.9.0` Backup and restore helper: build/distribution disinda veri yedekleme yardimcisi.
- `v0.10.0.0-aegis` Operations release gate: bug-check, config, messages, console language ve build release.

### v0.10.0.0-aegis - Integrity Readiness Update

Web panel donemine gecmeden once Premium cekirdegin guvenilir, tutarli ve temiz kalmasi.

- `v0.10.1.0` Tamper watch: config, messages ve database tarafinda beklenmeyen degisiklik uyarilari.
- `v0.10.2.0` Database schema hardening: migration, index ve geriye uyumluluk kontrolu.
- `v0.10.3.0` Permission matrix review: tum Premium yetkilerini denetleme.
- `v0.10.4.0` GUI consistency pass: oyuncu/admin/moderasyon GUI dil ve akisini esitleme.
- `v0.10.5.0` Language and console audit: TR/EN mesaj butunlugu, messages sync, security questions sync, console language ve console renk kurallarini birlikte denetleme.
- `v0.10.6.0` Final GUI polish: oyuncu/admin/moderasyon GUI davranislarini, materyal fallbacklerini ve kullanici akisini son kez temizleme.
- `v0.10.7.0` Admin Customization Framework: oyun ici onemli davranislari adminlere acan, riskli template/marka alanlarini koruyan config katmani.
- `v0.10.8.0` Notification center: supheli giris, ticket, ceza acilimi, database/config uyarilari.
- `v0.10.9.0` Performance and final bug-check: buyuk sunucu testi, kritik hata ve regresyon taramasi.
- `v1.0.0.0-aegis` First milestone release: 10 buyuk Aegis kategori update'i tamamlanir, Web Panel donemi bundan sonra planlanir.

## Post-v1 Web Panel Placeholder

Web Panel `v1.0.0.0` sonrasi baslayacak ayri bir donemdir. Oyuncu profilleri,
yetkili profilleri, web raporlari, staff performance, ayin yetkilisi, sikayet ekranlari
ve panel mimarisi kullanici ile ayrica detayli konusulduktan sonra planlanacaktir.
