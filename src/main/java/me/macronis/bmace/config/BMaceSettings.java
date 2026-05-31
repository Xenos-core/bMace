package me.macronis.bmace.config;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.java.JavaPlugin;

public final class BMaceSettings {
    private final JavaPlugin plugin;

    public BMaceSettings(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public int maceLimit() {
        return config().getInt("mace.limit", 7);
    }

    public long craftSeconds() {
        if (config().contains("mace.craft-time-minutes")) {
            return config().getLong("mace.craft-time-minutes", 10L) * 60L;
        }

        return config().getLong("mace.craft-seconds", 600L);
    }

    public Material maceMaterial() {
        return material("mace.material", Material.MACE);
    }

    public boolean disableCrafter() {
        return config().getBoolean("crafter.disabled", true);
    }

    public String databaseFileName() {
        return config().getString("database.file", "mace-database.yml");
    }

    public long taskPeriodTicks() {
        return config().getLong("tasks.countdown-period-ticks", 20L);
    }

    public double itemDisplayOffsetY() {
        return config().getDouble("display.item-offset-y", 1.0D);
    }

    public double hologramOffsetY() {
        return config().getDouble("display.hologram-offset-y", 1.75D);
    }

    public boolean hologramSeeThrough() {
        return config().getBoolean("display.hologram-see-through", true);
    }

    public String message(String key) {
        return config().getString("messages." + key, "");
    }

    public List<String> hologramLines() {
        return config().getStringList("display.hologram-lines");
    }

    public boolean broadcastEnabled() {
        return config().getBoolean("broadcast.enabled", true);
    }

    public boolean broadcastSoundEnabled() {
        return config().getBoolean("broadcast.sound.enabled", true);
    }

    public Sound broadcastSound() {
        return sound("broadcast.sound.name", Sound.ENTITY_WITHER_SPAWN);
    }

    public float broadcastSoundVolume() {
        return (float) config().getDouble("broadcast.sound.volume", 1.0D);
    }

    public float broadcastSoundPitch() {
        return (float) config().getDouble("broadcast.sound.pitch", 1.0D);
    }

    public boolean broadcastEffectEnabled() {
        return config().getBoolean("broadcast.effect.enabled", true);
    }

    public PotionEffectType broadcastEffectType() {
        PotionEffectType effectType = Registry.POTION_EFFECT_TYPE.get(parseKey(config().getString("broadcast.effect.type", "minecraft:blindness")));
        return effectType == null ? PotionEffectType.BLINDNESS : effectType;
    }

    public int broadcastEffectSeconds() {
        return config().getInt("broadcast.effect.seconds", 3);
    }

    public int broadcastEffectAmplifier() {
        return config().getInt("broadcast.effect.amplifier", 0);
    }

    private Material material(String path, Material fallback) {
        String value = config().getString(path, fallback.name());
        Material material = Material.matchMaterial(value == null ? "" : value);
        return material == null ? fallback : material;
    }

    @SuppressWarnings({"deprecation", "removal"})
    private Sound sound(String path, Sound fallback) {
        String value = config().getString(path, "minecraft:entity.wither.spawn");
        if (value == null) {
            return fallback;
        }

        Sound modernSound = Registry.SOUNDS.get(parseKey(value));
        if (modernSound != null) {
            return modernSound;
        }

        try {
            return Sound.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException exception) {
            return fallback;
        }
    }

    private NamespacedKey parseKey(String value) {
        String normalized = value.toLowerCase().replace('_', '.');
        NamespacedKey key = NamespacedKey.fromString(normalized);
        return key == null ? NamespacedKey.minecraft(normalized) : key;
    }

    private FileConfiguration config() {
        return plugin.getConfig();
    }
}
