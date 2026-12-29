package dev.chromwarfare.weapon;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Registro de armas. Carga todos los weapons/*.yml del data folder.
 * Escalable: anadir un arma = anadir un YAML (y el resource pack correspondiente).
 */
public final class WeaponRegistry {

    private final Map<String, WeaponDefinition> weapons = new HashMap<>();
    private final Plugin plugin;

    public WeaponRegistry(Plugin plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        weapons.clear();
        File dir = new File(plugin.getDataFolder(), "weapons");
        if (!dir.exists()) {
            plugin.saveResource("weapons/ak47.yml", false);
        }
        File[] files = dir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files == null) return;
        for (File f : files) {
            try {
                WeaponDefinition def = parse(YamlConfiguration.loadConfiguration(f));
                weapons.put(def.getId(), def);
                Bukkit.getConsoleMessageConsumer(); // no-op guard
                plugin.getLogger().info("[ChromWarfare] Arma cargada: " + def.getId()
                        + " (model=" + def.getItemModel() + ", base=" + def.getBaseMaterial() + ")");
            } catch (Exception ex) {
                plugin.getLogger().warning("[ChromWarfare] Error cargando " + f.getName() + ": " + ex.getMessage());
            }
        }
    }

    public WeaponDefinition get(String id) { return weapons.get(id.toLowerCase(Locale.ROOT)); }
    public Map<String, WeaponDefinition> all() { return Map.copyOf(weapons); }

    private static WeaponDefinition.AnimBand band(ConfigurationSection c, String key) {
        ConfigurationSection s = c.getConfigurationSection(key);
        if (s == null) return new WeaponDefinition.AnimBand(0, 1);
        return new WeaponDefinition.AnimBand(s.getDouble("from", 0), s.getDouble("to", 1));
    }

    private static NamespacedKey key(String raw, String fallbackNs) {
        String[] parts = raw.split(":", 2);
        return parts.length == 2 ? new NamespacedKey(parts[0], parts[1])
                                 : new NamespacedKey(fallbackNs, raw);
    }

    private static Material mat(String name, Material def) {
        Material m = Material.matchMaterial(name == null ? "" : name);
        return m == null ? def : m;
    }

    private static int rgb(String hex, int def) {
        if (hex == null || !hex.startsWith("#") || hex.length() != 7) return def;
        try { return Integer.parseInt(hex.substring(1), 16); } catch (NumberFormatException e) { return def; }
    }

    @SuppressWarnings("unchecked")
    public static WeaponDefinition parse(ConfigurationSection c) {
        String id = c.getString("id").toLowerCase(Locale.ROOT);
        ConfigurationSection ammo = c.getConfigurationSection("ammo");
        ConfigurationSection dmg = c.getConfigurationSection("damage");
        ConfigurationSection fr = c.getConfigurationSection("fire-rate");
        ConfigurationSection anim = c.getConfigurationSection("animation");
        ConfigurationSection reload = c.getConfigurationSection("reload");
        ConfigurationSection snd = c.getConfigurationSection("sounds");
        ConfigurationSection rec = c.getConfigurationSection("recoil");
        ConfigurationSection rv = rec != null ? rec.getConfigurationSection("visual") : null;
        ConfigurationSection rm = rec != null ? rec.getConfigurationSection("mechanical") : null;
        ConfigurationSection tr = c.getConfigurationSection("tracer");

        double[] pattern = new double[]{0};
        if (rv != null && rv.isList("pattern")) {
            List<Double> l = (List<Double>) (List<?>) rv.getDoubleList("pattern");
            pattern = new double[l.size()];
            for (int i = 0; i < l.size(); i++) pattern[i] = l.get(i);
        }

        return new WeaponDefinition(
                id,
                c.getString("display-name", id),
                key(c.getString("item-model", "tacz:" + id), "tacz"),
                mat(c.getString("base-material", "CROSSBOW"), Material.CROSSBOW),
                c.getString("slot-id", "primary"),
                ammo != null ? ammo.getString("name", "bullet") : "bullet",
                ammo != null ? ammo.getInt("magazine-size", 30) : 30,
                ammo != null ? ammo.getInt("reserve-default", 90) : 90,
                mat(ammo != null ? ammo.getString("charged-projectile", "ARROW") : "ARROW", Material.ARROW),
                dmg != null ? dmg.getDouble("base", 7.0) : 7.0,
                dmg != null ? dmg.getDouble("headshot-multiplier", 2.0) : 2.0,
                dmg != null ? dmg.getDouble("falloff-start", 25.0) : 25.0,
                dmg != null ? dmg.getDouble("falloff-end", 80.0) : 80.0,
                dmg != null ? dmg.getDouble("falloff-min", 0.4) : 0.4,
                !"semi".equalsIgnoreCase(fr != null ? fr.getString("mode", "auto") : "auto"),
                fr != null ? fr.getDouble("shots-per-second", 8.0) : 8.0,
                fr != null ? fr.getLong("burst-cooldown-ms", 180L) : 180L,
                anim != null ? band(anim, "rest") : new WeaponDefinition.AnimBand(0.0, 0.0417),
                anim != null ? band(anim, "mag-out") : new WeaponDefinition.AnimBand(0.0833, 0.3333),
                anim != null ? band(anim, "mag-in") : new WeaponDefinition.AnimBand(0.3750, 0.5833),
                anim != null ? band(anim, "bolt") : new WeaponDefinition.AnimBand(0.6250, 0.8333),
                anim != null ? band(anim, "ready") : new WeaponDefinition.AnimBand(0.8750, 0.9583),
                anim != null ? band(anim, "fire-kick") : new WeaponDefinition.AnimBand(0.9583, 1.0),
                reload != null ? reload.getLong("total-ms", 2400L) : 2400L,
                reload != null ? reload.getLong("mag-out-ms", 700L) : 700L,
                reload != null ? reload.getLong("mag-in-ms", 700L) : 700L,
                reload != null ? reload.getLong("bolt-ms", 700L) : 700L,
                reload == null || reload.getBoolean("cancel-on-release", true),
                snd != null ? snd.getString("shoot-event", "ITEM_CROSSBOW_SHOOT") : "ITEM_CROSSBOW_SHOOT",
                snd != null ? snd.getString("mag-out-event", "ITEM_CROSSBOW_LOADING_START") : "ITEM_CROSSBOW_LOADING_START",
                snd != null ? snd.getString("mag-in-event", "ITEM_CROSSBOW_LOADING_MIDDLE") : "ITEM_CROSSBOW_LOADING_MIDDLE",
                snd != null ? snd.getString("bolt-event", "ITEM_CROSSBOW_LOADING_END") : "ITEM_CROSSBOW_LOADING_END",
                snd != null ? snd.getString("shoot-custom", "tacz:shoot") : "tacz:shoot",
                snd != null ? snd.getString("mag-out-custom", "tacz:magout") : "tacz:magout",
                snd != null ? snd.getString("mag-in-custom", "tacz:magin") : "tacz:magin",
                snd != null ? snd.getString("bolt-custom", "tacz:bolt") : "tacz:bolt",
                snd != null ? (float) snd.getDouble("volume", 1.0) : 1.0f,
                snd != null ? (float) snd.getDouble("pitch", 1.0) : 1.0f,
                rv == null || rv.getBoolean("enabled", true),
                rv != null ? rv.getDouble("kick-back", 0.06) : 0.06,
                rv != null ? rv.getDouble("kick-up", 0.9) : 0.9,
                rv != null ? rv.getDouble("recovery-speed", 4.5) : 4.5,
                pattern,
                rm == null || rm.getBoolean("enabled", true),
                rm != null ? rm.getDouble("base-spread-deg", 0.6) : 0.6,
                rm != null ? rm.getDouble("per-shot-spread-deg", 0.55) : 0.55,
                rm != null ? rm.getDouble("max-spread-deg", 4.5) : 4.5,
                rm != null ? rm.getDouble("spread-recovery-deg-per-tick", 0.18) : 0.18,
                rm != null ? rm.getDouble("moving-spread-multiplier", 2.2) : 2.2,
                rm != null ? rm.getInt("accuracy-penalty-duration-ticks", 20) : 20,
                tr == null || tr.getBoolean("enabled", true),
                rgb(tr != null ? tr.getString("color", "#FFAA33") : "#FFAA33", 0xFFAA33),
                tr != null ? (float) tr.getDouble("size", 0.9) : 0.9f,
                tr != null ? tr.getInt("duration-ticks", 3) : 3,
                tr != null ? tr.getDouble("step-blocks", 0.6) : 0.6,
                tr != null ? tr.getDouble("muzzle-offset", 0.55) : 0.55,
                tr != null ? tr.getDouble("right-offset", 0.18) : 0.18,
                tr != null ? tr.getDouble("down-offset", 0.12) : 0.12
        );
    }
}
