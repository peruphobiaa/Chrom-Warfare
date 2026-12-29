package dev.chromwarfare.commands;

import dev.chromwarfare.ChromWarfarePlugin;
import dev.chromwarfare.animation.AnimationManager;
import dev.chromwarfare.weapon.WeaponDefinition;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * /cw give <arma> [jugador] | reload | info | animtest
 */
public final class ChromCommand implements CommandExecutor, TabCompleter {

    private final ChromWarfarePlugin plugin;

    public ChromCommand(ChromWarfarePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            s.sendMessage(ChatColor.GOLD + "=== Chrom Warfare ===");
            s.sendMessage(ChatColor.YELLOW + "/cw give <arma> [jugador]" + ChatColor.GRAY + " dar arma con modelo tacz:*");
            s.sendMessage(ChatColor.YELLOW + "/cw reload" + ChatColor.GRAY + " recargar config y weapons/*.yml");
            s.sendMessage(ChatColor.YELLOW + "/cw info [arma]" + ChatColor.GRAY + " definiciones de armas");
            s.sendMessage(ChatColor.YELLOW + "/cw animtest" + ChatColor.GRAY + " loggear progreso r0..r23 estimado (validacion)");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "give" -> {
                if (!(s instanceof Player p)) { s.sendMessage("Solo jugadores."); return true; }
                if (args.length < 2) { s.sendMessage("Uso: /cw give <arma>"); return true; }
                WeaponDefinition def = plugin.registry().get(args[1]);
                if (def == null) { s.sendMessage("Arma desconocida: " + args[1]); return true; }
                var target = p;
                if (args.length >= 3) {
                    Player t = plugin.getServer().getPlayerExact(args[2]);
                    if (t == null) { s.sendMessage("Jugador no encontrado."); return true; }
                    target = t;
                }
                target.getInventory().setItemInMainHand(plugin.factory().create(def));
                target.updateInventory();
                s.sendMessage(ChatColor.GREEN + "Dado " + def.getId() + " (item_model=" + def.getItemModel() + ")");
            }
            case "reload" -> {
                if (!s.hasPermission("chromwarfare.admin")) { s.sendMessage("Sin permiso."); return true; }
                plugin.reloadEverything();
                s.sendMessage(ChatColor.GREEN + "Chrom Warfare recargado. Armas: " + plugin.registry().all().keySet());
            }
            case "info" -> {
                if (args.length >= 2) {
                    WeaponDefinition d = plugin.registry().get(args[1]);
                    if (d == null) { s.sendMessage("No existe."); return true; }
                    printWeapon(s, d);
                } else {
                    for (WeaponDefinition d : plugin.registry().all().values()) printWeapon(s, d);
                }
            }
            case "animtest" -> {
                if (!(s instanceof Player p)) { s.sendMessage("Solo jugadores."); return true; }
                AnimationManager.Session sess = plugin.animations().session(p);
                if (sess == null) {
                    s.sendMessage(ChatColor.RED + "Sin sesion de uso activa. Mantén RMB con el arma y vuelve a ejecutar.");
                    return true;
                }
                double pr = sess.progress();
                int frame = Math.min(23, (int) Math.floor(pr * 24)); // umbral n/24 del pack
                s.sendMessage(ChatColor.AQUA + "progreso≈" + String.format("%.4f", pr)
                        + " → estado r" + frame + " esperado en cliente (" + sess.state + ")"
                        + " | spread=" + String.format("%.2f", plugin.recoil().currentSpread(p)) + "°"
                        + " | kick=" + String.format("%.2f", plugin.recoil().pendingKick(p)) + "°");
                plugin.getLogger().info("[animtest] " + p.getName() + " progress=" + pr + " state=" + sess.state);
            }
            default -> s.sendMessage("Subcomando desconocido. /cw help");
        }
        return true;
    }

    private void printWeapon(CommandSender s, WeaponDefinition d) {
        s.sendMessage(ChatColor.GOLD + "- " + d.getId() + ChatColor.GRAY
                + " model=" + d.getItemModel() + " base=" + d.getBaseMaterial()
                + " dmg=" + d.getDamageBase() + " rpm=" + (d.getShotsPerSecond() * 60)
                + " mag=" + d.getMagazineSize()
                + " bandas[magout " + d.getMagOut().from() + "-" + d.getMagOut().to()
                + ", magin " + d.getMagIn().from() + "-" + d.getMagIn().to()
                + ", bolt " + d.getBolt().from() + "-" + d.getBolt().to()
                + ", ready " + d.getReady().from() + "-" + d.getReady().to() + "]");
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        if (a.length == 1) return List.of("give", "reload", "info", "animtest", "help").stream()
                .filter(x -> x.startsWith(a[0].toLowerCase())).toList();
        if (a.length == 2 && a[0].equalsIgnoreCase("give") || a[0].equalsIgnoreCase("info")) {
            return plugin.registry().all().keySet().stream()
                    .filter(x -> x.startsWith(a[1].toLowerCase())).toList();
        }
        return List.of();
    }
}
