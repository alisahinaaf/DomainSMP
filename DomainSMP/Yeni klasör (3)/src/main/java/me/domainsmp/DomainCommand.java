package me.domainsmp;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public final class DomainCommand implements CommandExecutor, TabCompleter {
    private final DomainSMP pl;
    public DomainCommand(DomainSMP pl) { this.pl = pl; }

    private void m(CommandSender s, String t) { s.sendMessage(Util.mm("<dark_gray>[<red>Domain<dark_gray>] <gray>" + t)); }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        String sub = a.length == 0 ? "help" : a[0].toLowerCase();
        if (sub.equals("help") || sub.equals("yardim") || sub.equals("rehber")) {
            if (!(s instanceof Player hp)) { m(s, "Sadece oyuncular."); return true; }
            if (!Guide.show(hp, a.length > 1 ? a[1] : "")) m(s, "Bilinmeyen konu. /domain help");
            return true;
        }
        if (sub.equals("list")) {
            for (AbilityType t : AbilityType.values())
                m(s, t.tag() + t.name() + " <gray>- " + t.tr + (t.hasDomain ? " <dark_gray>(Domain: " + t.domain + ")" : ""));
            return true;
        }
        if (sub.equals("info")) {
            Player p = a.length > 1 ? Bukkit.getPlayer(a[1]) : (s instanceof Player pp ? pp : null);
            if (p == null) { m(s, "Oyuncu bulunamadı."); return true; }
            Profile pr = pl.profile(p);
            if (pr.type == null) { m(s, p.getName() + " için yetenek seçilmemiş."); return true; }
            m(s, p.getName() + ": " + pr.type.tag() + pr.type.tr + " <gray>| " + pr.type.a1 + " / " + pr.type.a2 + " / " + pr.type.pName
                    + " <gray>| Domain barı: <white>" + (int) pr.ult + "%");
            return true;
        }
        if (!s.hasPermission("domainsmp.admin")) { m(s, "<red>Yetkin yok."); return true; }
        switch (sub) {
            case "set" -> {
                if (a.length < 3) { m(s, "/domain set <oyuncu> <yetenek|none>"); return true; }
                Player p = Bukkit.getPlayer(a[1]);
                if (p == null) { m(s, "Oyuncu bulunamadı."); return true; }
                Profile pr = pl.profile(p);
                Items.stripKit(p);
                if (a[2].equalsIgnoreCase("none")) {
                    pr.type = null; pr.ult = 0;
                    pl.updateBar(p, pr);
                    m(s, p.getName() + " yeteneği kaldırıldı.");
                    return true;
                }
                AbilityType t = AbilityType.parse(a[2]);
                if (t == null) { m(s, "Geçersiz yetenek. /domain list"); return true; }
                pr.type = t; pr.ult = 0; pr.stacks = 0; pr.empowered = false;
                pr.cd.clear();
                Items.giveKit(p, t);
                pl.updateBar(p, pr);
                m(s, p.getName() + " → " + t.tag() + t.tr);
                Util.msg(p, "<gray>Yeteneğin: " + t.tag() + "<bold>" + t.tr);
            }
            case "give" -> {
                Player p = a.length > 1 ? Bukkit.getPlayer(a[1]) : (s instanceof Player pp ? pp : null);
                if (p == null) { m(s, "Oyuncu bulunamadı."); return true; }
                Profile pr = pl.profile(p);
                if (pr.type == null) { m(s, "Önce /domain set kullan."); return true; }
                Items.giveKit(p, pr.type);
                m(s, "Kit verildi.");
            }
            case "charge" -> {
                if (a.length < 3) { m(s, "/domain charge <oyuncu> <0-100|full>"); return true; }
                Player p = Bukkit.getPlayer(a[1]);
                if (p == null) { m(s, "Oyuncu bulunamadı."); return true; }
                double v;
                try { v = a[2].equalsIgnoreCase("full") ? 100 : Double.parseDouble(a[2]); }
                catch (NumberFormatException ex) { m(s, "Geçersiz sayı."); return true; }
                Profile pr = pl.profile(p);
                pr.ult = Math.max(0, Math.min(100, v));
                pl.updateBar(p, pr);
                m(s, p.getName() + " domain barı: " + (int) pr.ult + "%");
            }
            case "preview" -> {
                if (!(s instanceof Player pp)) { m(s, "Sadece oyuncu."); return true; }
                String k = a.length > 1 ? a[1].toLowerCase() : "list";
                if (k.equals("stop")) { pl.domains.stopPreview(pp); m(s, "Önizleme durduruldu."); }
                else if (k.equals("all")) { pl.domains.startTour(pp); m(s, "Tüm domainler sırayla gösterilecek (her biri 40 sn, uçabilirsin)."); }
                else if (k.equals("list")) { for (String key : DomainDefs.ALL) m(s, "/domain preview " + key.toLowerCase().replace('+', '_')); }
                else if (!pl.domains.startPreview(pp, k, 45)) m(s, "Geçersiz domain. /domain preview list");
                else m(s, "Önizleme başlıyor (45 sn, uçabilirsin). Durdurmak için /domain preview stop");
            }
            case "end" -> { pl.domains.forceEndAll(); m(s, "Tüm domainler kapatıldı."); }
            default -> m(s, "Bilinmeyen alt komut.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 2 && a[0].equalsIgnoreCase("help")) {
            out.add("domain"); out.add("uyanis");
            for (AbilityType t : AbilityType.values()) out.add(t.name().toLowerCase());
        } else if (a.length == 2 && a[0].equalsIgnoreCase("preview")) {
            out.add("all"); out.add("stop"); out.add("list");
            for (String k : DomainDefs.ALL) out.add(k.toLowerCase().replace('+', '_'));
        } else if (a.length == 1) out = List.of("help", "set", "give", "charge", "info", "list", "end", "preview");
        else if (a.length == 2 && !a[0].equalsIgnoreCase("list") && !a[0].equalsIgnoreCase("end"))
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        else if (a.length == 3 && a[0].equalsIgnoreCase("set")) {
            for (AbilityType t : AbilityType.values()) out.add(t.name().toLowerCase());
            out.add("none");
        } else if (a.length == 3 && a[0].equalsIgnoreCase("charge")) out = List.of("full", "50", "0");
        String cur = a[a.length - 1].toLowerCase();
        return out.stream().filter(x -> x.toLowerCase().startsWith(cur)).collect(Collectors.toList());
    }
}
