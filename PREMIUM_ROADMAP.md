# AethelGuard Premium Roadmap Draft

Bu dosya AethelGuard Premium için taslak yol haritasıdır. Free sürüme uygulanmaz.

## Milestone Rule

- `v0.X.X.X` çizgisi Web Panel öncesi 10 büyük Aegis kategori update'ini kapsar.
- `v1.0.0.0`, Web Panel'in kendisi değil Web Panel dönemine başlama eşiğidir.
- Web Panel, `v1.0.0.0` sonrası kullanıcı ile ayrıca detaylı konuşulup yeni bir
  roadmap dönemi olarak eklenecektir.
- Staff performance, ayın yetkilisi, web raporları ve panel ekranları Web Panel
  döneminde detaylandırılacak; `v0` çizgisinde yalnızca gerekli veri temeli hazırlanır.

## Proposed v0 Category Updates

### v0.1.0.0-aegis - Identity UX Update

Oyuncunun auth ve hesap güvenliği ayarlarını komut ezberlemeden yönetebilmesi.

- `v0.1.1.0` Advanced PIN core: tamamlandı; mevcut PIN sistemi seçilebilir auth yöntemi olarak güçlendirildi.
- `v0.1.2.0` Player auth preference: Runic kapsamında tamamlandı; oyuncunun password/PIN tercihi YAML ve MySQL tarafında kalıcı saklanıyor.
- `v0.1.3.0` Admin default auth mode: Runic kapsamında tamamlandı; sunucu varsayılan auth yöntemi ve oyuncu mod değiştirme izni config ile yönetiliyor.
- `v0.1.4.0` Player settings GUI shell: tamamlandı; ana oyuncu güvenlik menüsü,
  auth mode seçim ekranı ve salt-okunur hesap bilgileri ekranı eklendi.
- `v0.1.5.0` Password management GUI: tamamlandı; oyuncu şifre yönetim GUI'si,
  güvenli chat input modu ve GUI'ye geri dönen şifre değiştirme akışı eklendi.
- `v0.1.6.0` PIN management GUI: tamamlandı; PIN durum ekranı, PIN oluşturma,
  PIN değiştirme, auth mode geçişi ve recovery reset uyumluluk girişi eklendi.
- `v0.1.7.0` 2FA GUI controls: tamamlandı; 3x3 Dropper yönetim ekranı,
  durum görüntüleme ve korumalı chat input ile 2FA açma/kapatma akışları eklendi.
- `v0.1.8.0` Recovery GUI controls: tamamlandı; 27 slot Recovery Management GUI,
  güvenli security question input, recovery method seçimi ve backup code yenileme
  akışları eklendi.
- `v0.1.8.1` Config sync log controls: config layout düzeltme bildirimini ve
  taşınan key detaylarını ayrı ayrı açıp kapatan console ayarları eklendi.
- `v0.1.8.2` Refresh feedback and PIN layout polish: yenileme tuşu bulunan
  account GUI'lerine geçici filler animasyonu ve PIN yönetim ekranına simetrik
  alt kontrol sırası eklendi.
- `v0.1.9.0` Session/autologin controls: kodlama tamamlandı; 27 slot Session / Auto Login
  GUI'si, oyuncu tercihi, aktif session görüntüleme/iptal ve tüm Account Security
  GUI'lerinde crash-safe inventory gizleme eklendi ve Runic release akışı tamamlandı.
  Oyun içi GUI ve restart-recovery senaryolarının canlı sunucuda manuel testi önerilir.
- `v0.1.9.1` PIN-verified password creation: PIN-only hesaplarda Password Management
  butonu Şifre Oluştur olarak değişir; PIN GUI açıksa mevcut keypad, kapalıysa
  korumalı chat doğrulaması kullanılarak ilk şifre oluşturulur, mod PASSWORD yapılır
  ve Runic fix release akışı tamamlanır.
- `v0.2.0.0-aegis` Identity UX release gate: tamamlandı; bug-check, config,
  messages, console language, manuel oyun içi doğrulama ve Aegis release akışı kapatıldı.

### v0.2.0.0-aegis - Command Center Update

Yetkililerin auth yönetimini oyun içinden panel ile yapabilmesi.

- `v0.2.1.0` Admin GUI shell: kodlama tamamlandı; 5x9 Admin Control Center,
  güvenli inventory gizleme, yenileme geri bildirimi ve gelecek sürüm göstergeleri
  eklendi ve Runic release akışı tamamlandı. Manuel oyun içi test önerilir.
- `v0.2.1.1` GUI feedback bugfix: Admin Control Center kök panelindeki fazla geri tuşu
  kaldırıldı; GUI click uyarılarının arka plan filler itemlerinde görünmesi ve isteğe
  bağlı chat bastırma ayarları eklendi.
- `v0.2.1.2` GUI layout bugfix: Premium GUI layout standardı kurallara eklendi;
  Admin Control Center 6x9 nefes satırına taşındı, Account Security alt GUI'leri
  5x9 alt kontrol satırı düzenine oturtuldu ve şifre yönetimi simetrik hale getirildi.
- `v0.2.2.0` Player search flow: kodlama tamamlandı; Admin Control Center içinden
  GUI keyboard tabanlı oyuncu arama, 3 karakterden sonra canlı kafa sonuçları,
  tam sonuç listesi, hedef oyuncu seçimi ve gelecek admin aksiyonları için Selected
  Player giriş ekranı eklendi. Manuel oyun içi GUI testi önerilir.
- `v0.2.2.1` GUI font system bugfix: PIN GUI head fontları `fonts.yml` dosyasına
  taşındı; Player Search keyboard fontları eklendi; `font-template.yml` ve
  `custom-fonts/` akışıyla `/ag reload fonts` üzerinden custom font import sistemi
  hazırlandı.
- `v0.2.2.2` Font config cleanup bugfix: built-in font base64 verileri public
  `fonts.yml` dosyasından kaldırıldı, jar içindeki read-only `builtin-fonts.yml`
  kaynağına taşındı ve custom font template'i tek yönetim dosyası olan `fonts.yml`
  içine alındı.
- `v0.2.3.0` Player auth status view: kodlama tamamlandı; Player Search üzerinden
  seçilen oyuncu için login, password/auth mode, PIN, 2FA, recovery, session ve
  aktivite durumlarını gösteren salt okunur GUI eklendi. Manuel oyun içi GUI testi önerilir.
- `v0.2.4.0` Session admin actions: kodlama tamamlandı; Player Search üzerinden
  seçilen oyuncu için session yönetim GUI'si, session silme, online oyuncuyu unlogin
  yapma ve iki işlem için güvenli onay ekranı eklendi. Manuel oyun içi GUI testi önerilir.
- `v0.2.5.0` Credential reset actions: kodlama tamamlandı; Player Search üzerinden
  seçilen oyuncu için password oluşturma/değiştirme, PIN ayarlama, PIN sıfırlama,
  korumalı chat input ve güvenli onay ekranı eklendi. Manuel oyun içi GUI testi önerilir.
- `v0.2.6.0` Security reset actions: kodlama tamamlandı; Player Search üzerinden
  seçilen oyuncu için 2FA ve security question durum ekranı, güvenli onaylı 2FA
  resetleme ve security question resetleme eklendi. Backup code aksiyonları daha güvenli
  teslim akışı için sonraya bırakıldı. Manuel oyun içi GUI testi önerilir.
- `v0.2.7.0` Account unregister action: kodlama tamamlandı; Player Search üzerinden
  seçilen oyuncu için hesap silme paneli, ikinci onay ekranı ve protected chat içinde
  birebir oyuncu adı doğrulaması eklendi. Silme işleminde local/MySQL hesap kaydı
  kaldırılır, runtime auth durumları temizlenir ve hedef online ise kicklenir.
  Manuel oyun içi GUI testi önerilir.
- `v0.2.8.0` IP and linked accounts view: kodlama tamamlandı; Player Search üzerinden
  seçilen oyuncu için IP özeti, aynı son IP ile ilişkili hesap sayısı, limit/risk
  sinyalleri ve bağlı hesap listesi eklendi. Liste itemlerinden diğer hesapların
  Selected Player ekranına geçiş yapılabilir. Bu sürüm salt-okunur analiz ekranıdır;
  cezai/hesap aksiyonu çalıştırmaz. Manuel oyun içi GUI testi önerilir.
- `v0.2.8.1` Missing setting log controls bugfix: config.yml, gui.yml ve sounds.yml
  eksik ayar ekleme logları için genel aç/kapa ve detay aç/kapa console logging
  keyleri eklendi; detay listesi default olarak kapalı bırakıldı.
- `v0.2.8.2` Wrong password message/log cleanup bugfix: yanlış şifre mesajında
  MiniMessage ile legacy prefix karışması yüzünden oluşan task hatası düzeltildi;
  eksik config keyleri için eski tek-tek warning logu kaldırılıp yeni özet/detay
  logging sistemine bırakıldı.
- `v0.2.9.0` Diagnostics from GUI: admin panelden diagnostics ve bildirim merkezi girişi.
- `v0.3.0.0-aegis` Command Center release gate: bug-check, config, messages, console language ve build release.

### v0.3.0.0-aegis - Moderation Core Update

Premium'un auth dışındaki profesyonel moderasyon temelini kurması.

- `v0.3.1.0` Punishment data model: ban, mute, warn ve kick kayıt yapısı.
- `v0.3.2.0` Case system core: her ceza işlemi için case numarası ve temel dosya.
- `v0.3.3.0` `/ban` and `/kick`: temel ban ve kick komutları.
- `v0.3.4.0` `/mute` and chat enforcement: mute komutu ve chat engeli.
- `v0.3.5.0` `/tempban` and `/tempmute`: süreli ban ve mute sistemi.
- `v0.3.6.0` `/warn`: uyarı sistemi ve oyuncu geçmişi.
- `v0.3.7.0` Evidence notes: yetkilinin işleme kanıt linki/not ekleyebilmesi.
- `v0.3.8.0` Punishment expiry worker: süreli cezaların otomatik açılması.
- `v0.3.9.0` Punishment permissions and audit: yetki kontrolleri, standart sebep/süre presetleri ve audit.
- `v0.4.0.0-aegis` Moderation Core release gate: bug-check, config, messages, console language ve build release.

### v0.4.0.0-aegis - Moderation GUI Update

Yetkilinin hedef oyuncu üzerinden tek panelle işlem yapabilmesi.

- `v0.4.1.0` Player moderation profile command: `/aethelguard player <player>` akışı.
- `v0.4.2.0` Player moderation GUI shell: hedef oyuncu paneli.
- `v0.4.3.0` Quick ban/kick actions: tek tıkla ban ve kick.
- `v0.4.4.0` Quick mute/warn actions: tek tıkla mute ve warn.
- `v0.4.5.0` Duration selection GUI: süreli ceza seçim paneli.
- `v0.4.6.0` Chat duration and evidence input: süre/kanıt/notu chatten girme akışı.
- `v0.4.7.0` Player history view: ceza, case ve auth geçmişi görüntüleme.
- `v0.4.8.0` Action confirmation layer: riskli işlemler için onay katmanı.
- `v0.4.9.0` Moderator UX polish: panel gezinme, geri dönüş ve yetki mesajları.
- `v0.5.0.0-aegis` Moderation GUI release gate: bug-check, config, messages, console language ve build release.

### v0.5.0.0-aegis - Integrations Update

Premium'un büyük sunucu ekosistemleriyle temiz çalışması.

- `v0.5.1.0` Integration detector core: soft-dependency algılama ve durum raporu.
- `v0.5.2.0` ItemsAdder detection: ItemsAdder hook ve item çözümü.
- `v0.5.3.0` Nexo detection: Nexo hook ve item çözümü.
- `v0.5.4.0` Oraxen detection: Oraxen hook ve item çözümü.
- `v0.5.5.0` Custom GUI item resolver: GUI itemlerini entegrasyonlara göre seçme.
- `v0.5.6.0` Custom model data fallback: native custom model data desteği.
- `v0.5.7.0` Resource-pack GUI profiles: admin için görünüm profilleri.
- `v0.5.8.0` 2FA visual extension: QR/görsel fikirleri için altyapı.
- `v0.5.9.0` LuckPerms presets: helper, moderator, senior moderator, admin ve owner permission presetleri.
- `v0.6.0.0-aegis` Integrations release gate: bug-check, config, messages, console language ve build release.

### v0.6.0.0-aegis - Discord Trust Update

Discord ticket/şikayet akışını ve yetkili şikayet kayıtlarını kurması.

- `v0.6.1.0` Discord integration core: bot/webhook modu için temel altyapı.
- `v0.6.2.0` Ticket config switch: ticket sistemini configden açma/kapatma.
- `v0.6.3.0` In-game complaint command: oyuncunun oyun içinden şikayet oluşturması.
- `v0.6.4.0` Complaint target staff flow: şikayet edilen yetkiliyi seçme/doğrulama.
- `v0.6.5.0` Discord delivery: şikayeti Discord kanalına iletme.
- `v0.6.6.0` Complaint storage: şikayetleri kalıcı kayıt altına alma.
- `v0.6.7.0` Staff complaint history base: web panel için ham şikayet geçmişi verisi.
- `v0.6.8.0` Complaint status workflow: açık, inceleniyor, kapandı durumları.
- `v0.6.9.0` Privacy and abuse controls: cooldown, rate-limit ve yetki denetimi.
- `v0.7.0.0-aegis` Discord Trust release gate: bug-check, config, messages, console language ve build release.

### v0.7.0.0-aegis - Intelligence Logs Update

Web panelden önce gerekli detaylı veri ve raporlama temelini hazırlaması.

- `v0.7.1.0` Event log foundation: auth, session ve moderation event kayıt standardı.
- `v0.7.2.0` Player activity tracking: giriş, çıkış, gün/saat aktiflikleri.
- `v0.7.3.0` Login attempt analytics: login denemeleri, timeout ve risk kayıtları.
- `v0.7.4.0` Punishment and case analytics: ban, mute, kick, warn ve case geçmişi.
- `v0.7.5.0` Staff action tracking base: yetkilinin yaptığı işlemler için ham veri.
- `v0.7.6.0` Staff active time tracking base: online süre ve aktif saatler için ham veri.
- `v0.7.7.0` Player monthly summary data: son 1 ay aktivite özeti verisi.
- `v0.7.8.0` Export/report commands: dosyaya veya mesaja rapor çıkarma.
- `v0.7.9.0` Database cleanup and retention: log saklama, temizleme ve performans ayarları.
- `v0.8.0.0-aegis` Intelligence Logs release gate: bug-check, config, messages, console language ve build release.

### v0.8.0.0-aegis - Risk Engine Update

Adaptive security'nin Premium evrimi olarak hesap ve giriş risklerini akıllı şekilde yönetmesi.

- `v0.8.1.0` Risk score foundation: oyuncu bazlı risk puanı ve neden listesi.
- `v0.8.2.0` New IP and account relation checks: yeni IP, ortak IP ve bağlı hesap sinyalleri.
- `v0.8.3.0` Failed login and timeout signals: hatalı giriş, timeout ve brute-force riskleri.
- `v0.8.4.0` Location/device anomaly hooks: ülke/şehir/cihaz değişimi için genişletilebilir altyapı.
- `v0.8.5.0` VPN/proxy suspicion hooks: harici servis gerektirmeyen temel şüphe altyapısı.
- `v0.8.6.0` Risk actions: ekstra captcha, 2FA zorunluluğu, geçici kilit ve admin uyarısı.
- `v0.8.7.0` Linked account alerts: banlı/şüpheli hesapla ilişkili yeni hesap uyarıları.
- `v0.8.8.0` Risk history view: admin GUI ve log sistemi için risk geçmişi.
- `v0.8.9.0` Risk tuning and false-positive controls: eşik değerler, whitelist ve güvenli IP davranışı.
- `v0.9.0.0-aegis` Risk Engine release gate: bug-check, config, messages, console language ve build release.

### v0.9.0.0-aegis - Operations Update

Kurulum, taşıma ve büyük sunucu yönetimini kolaylaştıran operasyon araçları.

- `v0.9.1.0` Setup wizard shell: `/aethelguard setup` akışı.
- `v0.9.2.0` Auth setup wizard: auth modu, PIN, 2FA ve recovery seçimleri.
- `v0.9.3.0` Database setup wizard: storage tipi ve bağlantı kontrolü.
- `v0.9.4.0` Language setup wizard: messages dili ve eksik dil kontrolü.
- `v0.9.5.0` LuckPerms setup assistant: permission presetlerini kurma/önizleme.
- `v0.9.6.0` Discord setup assistant: webhook/bot bağlantısı ve test mesajı.
- `v0.9.7.0` Free to Premium migration scan: eski config ve veri yapısını algılama.
- `v0.9.8.0` Migration preview and apply: taşıma önizlemesi, yedekleme ve uygulama.
- `v0.9.9.0` Backup and restore helper: build/distribution dışında veri yedekleme yardımcısı.
- `v0.10.0.0-aegis` Operations release gate: bug-check, config, messages, console language ve build release.

### v0.10.0.0-aegis - Integrity Readiness Update

Web panel dönemine geçmeden önce Premium çekirdeğin güvenilir, tutarlı ve temiz kalması.

- `v0.10.1.0` Tamper watch: config, messages ve database tarafında beklenmeyen değişiklik uyarıları.
- `v0.10.2.0` Database schema hardening: migration, index ve geriye uyumluluk kontrolü.
- `v0.10.3.0` Permission matrix review: tüm Premium yetkilerini denetleme.
- `v0.10.4.0` GUI consistency pass: oyuncu/admin/moderasyon GUI dil ve akışını eşitleme.
- `v0.10.5.0` Language and console audit: TR/EN mesaj bütünlüğü, messages sync, security questions sync, console language ve console renk kurallarını birlikte denetleme.
- `v0.10.6.0` Final GUI polish: oyuncu/admin/moderasyon GUI davranışlarını, materyal fallbacklerini ve kullanıcı akışını son kez temizleme.
- `v0.10.7.0` Admin Customization Framework: oyun içi önemli davranışları adminlere açan, riskli template/marka alanlarını koruyan config katmanı.
- `v0.10.8.0` Notification center: şüpheli giriş, ticket, ceza açılımı, database/config uyarıları.
- `v0.10.9.0` Performance and final bug-check: büyük sunucu testi, kritik hata ve regresyon taraması.
- `v1.0.0.0-aegis` First milestone release: 10 büyük Aegis kategori update'i tamamlanır, Web Panel dönemi bundan sonra planlanır.

## Post-v1 Web Panel Placeholder

Web Panel `v1.0.0.0` sonrası başlayacak ayrı bir dönemdir. Oyuncu profilleri,
yetkili profilleri, web raporları, staff performance, ayın yetkilisi, şikayet ekranları
ve panel mimarisi kullanıcı ile ayrıca detaylı konuşulduktan sonra planlanacaktır.
