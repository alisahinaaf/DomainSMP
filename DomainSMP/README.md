# Domain SMP (Paper 1.21.11)

## Derleme
Gereksinim: Java 21 + Maven.
    mvn clean package
Çıktı: target/DomainSMP.jar -> sunucunun plugins/ klasörüne at.

## Kullanım
- /domain set <oyuncu> <execution|ragnarok|rift|void|inferno|oblivion|phantom|blood_moon>
- /domain give | charge <oyuncu> full | info | list | end   (admin: domainsmp.admin)
- Aktif eşya: sağ tık = 1. yetenek, eğilerek sağ tık = 2. yetenek
- Pasif eşya: envanterde olması yeterli
- Domain Çekirdeği (Nether Yıldızı): bar dolunca YERE AT (Q) -> geri envantere gelir, Domain açılır
- 3 sn içinde (aynı bölgede) birden fazla Domain açılırsa çakışır:
  2'li (6), 3'lü (4), 4'lü = DOMAIN ZERO
- Tüm ayarlar config.yml içinde (süreler, yarıçaplar, bar dolum hızı)
- Hiçbir yetenek blok kırmaz / yerleştirmez (grief yok).

## Maven kurmadan derleme (GitHub)
1. github.com'da yeni bir repo aç, bu klasörün içeriğini (.github klasörü dahil) yükle.
2. Repo'da Actions sekmesi -> Build -> en son çalışma -> Artifacts -> DomainSMP-jar.
3. İnen zip'in içindeki DomainSMP.jar dosyasını sunucunun plugins/ klasörüne at.
