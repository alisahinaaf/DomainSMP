package me.domainsmp;

import org.bukkit.entity.Player;

/** Oyun içi açıklamalar: /domain help */
public final class Guide {
    private Guide() {}

    /** Eşya açıklaması için kısa tek cümle. */
    public static String skill(AbilityType t, int slot) {
        return switch (t) {
            case EXECUTION -> slot == 1 ? "Hedefe zincirleme atılıp 4 kesik atar, hedef kanar." : "Yakındaki 4 düşmanı işaretler, dev bıçak iner; verdiğin hasarın %20'si kadar yenilenirsin.";
            case RAGNAROK -> slot == 1 ? "Havaya sıçrayıp yere çakılır: çatlaklar, artçı dalgalar, fışkıran taşlar." : "Bakılan yere dev göktaşı + 4 küçük göktaşı düşürür, zemin yanar.";
            case RIFT -> slot == 1 ? "Hedefi çekim alanına hapseder, 4 boyut kesiği vurur, çöküşle biter." : "Düşmanın ARKASINA ışınlanıp vurur (2 şarj). Geride kalan yarık kısa süre sonra çeker.";
            case VOID -> slot == 1 ? "Yavaş ilerleyen kara delik: çeker, hasar verir, sonunda patlar." : "Alandaki düşmanların buff'larını siler ve 4 sn yetenek kullanmalarını ENGELLER.";
            case INFERNO -> slot == 1 ? "İleri atılır, yolundaki herkesi yakar ve ateş duvarı bırakır." : "1 sn toplanır, patlar; 6 yanan sütun bırakır.";
            case OBLIVION -> slot == 1 ? "3 lanetli zincir fırlatır; yakalanan düşmanı sana çeker, yavaşlatır." : "Yere lanet mührü kurar: içindekilere sürekli hasar, sonunda patlar.";
            case PHANTOM -> slot == 1 ? "Görünmez olup ileri atılır; yoldaki herkese vurur." : "Hedefin canını 2.5 sn emer ve kendini iyileştirir.";
            case BLOOD_MOON -> slot == 1 ? "İleri uçan kavisli bıçak; vurduğun her düşmandan can çalar." : "8 sn can çalma + hız + güç. Bedeli: aldığın hasar %25 artar.";
        };
    }

    private static String passive(AbilityType t) {
        return switch (t) {
            case EXECUTION -> "Kill Instinct: vuruşlar enerji biriktirir; 5 birikimde sonraki yeteneğin %50 güçlenir.";
            case RAGNAROK -> "Overpower: 10 sn içinde 3 yetenek kullanırsan sonraki yetenek güçlenir + direnç alırsın.";
            case RIFT -> "Spatial Distortion: yakın düşmanlar yavaşlar, düşme hasarın yarıya iner.";
            case VOID -> "Void Presence: yakındaki düşmanlar sürekli yavaşlar.";
            case INFERNO -> "Hellborn: ateş direnci; art arda 3 yetenekte yeteneklerin güçlenir.";
            case OBLIVION -> "Cursed Resonance: 3 yetenekte bir sonraki yetenek güçlenir.";
            case PHANTOM -> "Ethereal: yavaşlatmaya direnç, düşme hasarı azalır.";
            case BLOOD_MOON -> "Lunar Fury: canın azaldıkça verdiğin hasar artar (en çok +%50).";
        };
    }

    private static String domainInfo(AbilityType t) {
        return switch (t) {
            case EXECUTION -> "<red>Red Funeral<gray>: giyotinli idam çukuru. Mezarlardan RUH çıkar: sahip toplarsa sonraki yeteneği güçlenir, düşman toplarsa iyileşir ama işaretlenir. Sahip komutu: X kesikleri.";
            case RAGNAROK -> "<gold>End of Everything<gray>: yanan dünya ağacı. SARSINTI HALKALARI yayılır: ZIPLA ya da yüksek dala çık. Göktaşları ve altın sütunlar düşer. Sahip komutu: göktaşı yağmuru.";
            case RIFT -> "<light_purple>Fractured Reality<gray>: Rift Nexus. Devasa kapı seni rastgele bir kuleye atar; kulelerdeki kapılar geri getirir. Sahip komutu: tüm portalları karıştırır.";
            case VOID -> "<dark_purple>The Last Nothing<gray>: kozmik takımada. YÜKSELME AKIMLARI (mor sütun) seni havaya kaldırır. Sahip komutu: bakılan yöne geçici köprü kurar.";
            default -> "";
        };
    }

    private static String awakening(AbilityType t) {
        return switch (t) {
            case INFERNO -> "Dragon Breath (ateş koni) / Fire Tornado (alev kasırgası)";
            case OBLIVION -> "Cursed Rift Dash (içinden geçerek kes) / Cursed Nova (devasa patlama)";
            case PHANTOM -> "Spectral Lances (5 güdümlü mızrak) / Soul Swap (hedefle yer değiştir, geride bomba)";
            case BLOOD_MOON -> "Blood Rain (kan yağmuru) / Moon Chains (zincirle çek ve ez)";
            default -> "";
        };
    }

    private static void line(Player p, String s) { Util.msg(p, s); }

    public static void overview(Player p) {
        line(p, "<dark_gray>━━━━ <red><bold>DOMAIN SMP REHBERİ</bold> <dark_gray>━━━━");
        line(p, "<gray>Eşyanı elinde tut: <white>Sağ tık<gray> = 1. yetenek, <white>Eğilerek sağ tık<gray> = 2. yetenek.");
        line(p, "<gray>Pasif, eşya <white>envanterinde<gray> olduğu sürece çalışır.");
        line(p, "<gray>Üstteki bar dolunca eşyayı <white>yere at (Q)<gray>: Domain sahipleri <red>Domain Expansion<gray>, diğerleri <yellow>UYANIŞ<gray> açar.");
        line(p, "<gray>Yetenek barları sadece bekleme sırasında görünür ve azalır.");
        line(p, "<yellow>/domain help <sınıf><gray> → yetenekleri anlatır. Sınıflar: <white>execution, ragnarok, rift, void, inferno, oblivion, phantom, blood_moon");
        line(p, "<yellow>/domain help domain<gray> → Domain kuralları   <yellow>/domain help uyanis<gray> → Uyanış");
    }

    public static void domain(Player p) {
        line(p, "<dark_gray>━━━━ <red><bold>DOMAIN KURALLARI</bold> <dark_gray>━━━━");
        line(p, "<gray>• Domain açılınca yakındaki <white>herkes<gray> ayrı bir boyuta çekilir. Süre bitince veya sahip ölünce <white>herkes eski yerine döner<gray>.");
        line(p, "<gray>• <white>3 sn içinde<gray> birden fazla Domain açılırsa <red>ÇAKIŞIR<gray> ve tek birleşik arena olur (11 farklı birleşim, 4'lüsü DOMAIN ZERO).");
        line(p, "<gray>• Domain'in içinde yeni Domain açılamaz.");
        line(p, "<gray>• İçeride: <yellow>güç küreleri<gray> (yüksek noktada altın sütun) rastgele güç verir; arenaya özel olaylar vardır.");
        line(p, "<gray>• Sahibin kontrolleri: <white>Sol tık<gray> = bakılan platforma ışınlan, <white>Shift + Sol tık<gray> = Domain komutu (6 sn bekleme).");
        line(p, "<gray>• Boşluğa düşersen geri atılırsın (hasar alırsın). Domain içinde düşme hasarı yoktur.");
        line(p, "<gray>• Sahip, taht/yüksek noktalarda güçlenir. Düşmanlar yavaşlar ve yetenek gücü düşer.");
    }

    public static void awakeningHelp(Player p) {
        line(p, "<dark_gray>━━━━ <yellow><bold>UYANIŞ</bold> <dark_gray>━━━━");
        line(p, "<gray>Domain'i olmayan sınıflar (Inferno, Oblivion, Phantom, Blood Moon) için. Bar dolunca eşyayı <white>yere at (Q)<gray>.");
        line(p, "<gray>• " + "20 sn boyunca <white>tüm yeteneklerin değişir<gray>, bekleme 6/11 sn olur.");
        line(p, "<gray>• Güç + hız + direnç kazanırsın.");
        line(p, "<gray>• <white>Domain debufflarına bağışıklık<gray>, domain olaylarından yarı hasar alırsın.");
        line(p, "<gray>• Domain sahiplerine <white>+%50 hasar<gray> vurursun (domain avcısı).");
        line(p, "<gray>• Normalde de: <white>%25 kısa bekleme, %15 fazla hasar, %60 hızlı bar dolumu<gray>.");
    }

    public static void cls(Player p, AbilityType t) {
        line(p, "<dark_gray>━━━━ " + t.tag() + "<bold>" + t.tr + "</bold> <dark_gray>━━━━");
        line(p, "<gray>Sağ tık: " + t.tag() + "<bold>" + t.a1 + "</bold> <dark_gray>(" + t.cd1 + "sn)");
        line(p, "<white>  " + skill(t, 1));
        line(p, "<gray>Eğilerek sağ tık: " + t.tag() + "<bold>" + t.a2 + "</bold> <dark_gray>(" + t.cd2 + "sn)");
        line(p, "<white>  " + skill(t, 2));
        line(p, "<gray>Pasif: <white>" + passive(t));
        if (t.hasDomain) {
            line(p, "<gray>Q (yere at): " + t.tag() + "Domain Expansion");
            line(p, "<white>  " + domainInfo(t));
        } else {
            line(p, "<gray>Q (yere at): <yellow>UYANIŞ<gray> → <white>" + awakening(t));
        }
    }

    public static boolean show(Player p, String topic) {
        if (topic == null || topic.isEmpty()) { overview(p); return true; }
        String k = topic.toLowerCase();
        if (k.equals("domain")) { domain(p); return true; }
        if (k.equals("uyanis") || k.equals("uyanış") || k.equals("awakening")) { awakeningHelp(p); return true; }
        AbilityType t = AbilityType.parse(k);
        if (t == null) return false;
        cls(p, t);
        return true;
    }
}
