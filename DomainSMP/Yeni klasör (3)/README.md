# Domain SMP (Paper 1.21.11)

## Derleme
Gereksinim: Java 21 + Maven.
    mvn clean package
Çıktı: target/DomainSMP.jar -> sunucunun plugins/ klasörüne at.

## Kullanım
- /domain set <oyuncu> <execution|ragnarok|rift|void|inferno|oblivion|phantom|blood_moon>
- /domain give | charge <oyuncu> full | info | list | end   (admin: domainsmp.admin)
- Tek eşya: sağ tık = 1. yetenek, eğilerek sağ tık = 2. yetenek, Q (yere at) = Domain (bar dolunca)
- Pasif: eşya envanterde olduğu sürece aktif
- 3 sn içinde (aynı bölgede) birden fazla Domain açılırsa çakışır:
  2'li (6), 3'lü (4), 4'lü = DOMAIN ZERO
- Tüm ayarlar config.yml içinde (süreler, yarıçaplar, bar dolum hızı)
- Hiçbir yetenek blok kırmaz / yerleştirmez (grief yok).

## Maven kurmadan derleme (GitHub)
1. github.com'da yeni bir repo aç, bu klasörün içeriğini (.github klasörü dahil) yükle.
2. Repo'da Actions sekmesi -> Build -> en son çalışma -> Artifacts -> DomainSMP-jar.
3. İnen zip'in içindeki DomainSMP.jar dosyasını sunucunun plugins/ klasörüne at.

## v2 - Domain boyutu
- Domain açılınca alandaki herkes (sahipler + yakındakiler) ayrı bir "domain boyutuna" (domain_dimension dünyası) taşınır.
  Her domain kendine özgü bir yapı kurar (mezarlık, kolezyum, yüzen adalar, sonsuz boşluk + 11 birleşik arena).
  Domain bitince herkes eski yerine döner, yapı silinir. Gerçek harita hiç değişmez.
- Domain içinde Domain açılamaz. 3 sn içinde açılanlar ÇAKIŞIR (sinematik + birleşik arena).
- Sahip etkileşimi: Sol tık = bakılan platforma ışınlan, Shift+Sol tık = Domain komutu (6 sn).
  Zıplatıcılar (slime), taht (sahip buff), boşluğa düşünce geri alma, bazı arenalarda daralan zemin.
- Dünya otomatik kaydedilmez (autosave kapalı), yapılar kalıcı değildir.

## v3
- /domain preview <anahtar|all|stop|list>  (admin): domainleri tek başına gez, uçabilirsin. all = hepsi sırayla (40 sn).
- Domain'siz yetenekler (Inferno, Oblivion, Phantom, Blood Moon): bar dolunca eşyayı yere at (Q) -> UYANIŞ (20 sn, tüm yetenekler değişir).
- Domain oynanışı: İnfaz = ruh toplama, Yıkım = sarsıntı halkaları (zıpla), Rift = portallar (sahip komutu portalları karıştırır),
  Hiçlik = yükselme akımları (sahip komutu geçici köprü). Birleşik domainler hepsini taşır.
- config.yml: combat.damage-multiplier, combat.cooldown-multiplier, particles.density, particles.max-size
  (eski config otomatik yenilenir; config-version 2).

## v5
- Domain dünyası artık `domain_void` (FLAT + the_void ile gerçek boşluk). Konsolda "void doğrulandı" yazmalı. Eski `domain_dimension` klasörünü silebilirsin.
- Üst barlar: tek ince bar (şarj / domain süresi / uyanış süresi) + yetenek bekleme barları (sadece bekleme sırasında görünür, azalır).
- Domain'siz sınıflar: yeni yetenekler, %25 kısa bekleme, %15 fazla hasar, %60 hızlı bar dolumu; Uyanışta domain debufflarına bağışıklık ve domain sahiplerine +%50 hasar.
- Eşya aurası kaldırıldı (sadece domain açılış girişinde ve uyanışta).

## v6 - Texture paketi + Rift Nexus + rehber
1. DomainSMP-Pack.zip dosyasını GitHub deposuna yükle, "Raw" linkini kopyala (ör. https://github.com/KULLANICI/REPO/raw/main/DomainSMP-Pack.zip).
2. plugins/DomainSMP/config.yml içinde `resource-pack.url` alanına linki yaz (sha1 hazır). Sunucuyu yeniden başlat.
3. Oyuncular girince paketi indirir. Paket yoksa/url boşsa eski parçacık efektleri çalışır.
- Oyun içi rehber: /domain help, /domain help <sınıf>, /domain help domain, /domain help uyanis
- Eşya açıklamalarında (lore) her yeteneğin ne yaptığı yazar.
- Paketi yeniden üretmek için: python3 tools/make_pack.py
