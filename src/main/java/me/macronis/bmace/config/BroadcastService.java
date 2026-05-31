package me.macronis.bmace.config;

import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;

public final class BroadcastService {
    private final BMaceSettings settings;
    private final MessageService messages;

    public BroadcastService(BMaceSettings settings, MessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    public void announceMaceCraft(Map<String, String> placeholders) {
        if (!settings.broadcastEnabled()) {
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            messages.send(player, "mace-craft-broadcast", placeholders);
            playSound(player);
            giveEffect(player);
        }
    }

    private void playSound(Player player) {
        if (!settings.broadcastSoundEnabled()) {
            return;
        }

        player.playSound(
                player.getLocation(),
                settings.broadcastSound(),
                settings.broadcastSoundVolume(),
                settings.broadcastSoundPitch());
    }

    private void giveEffect(Player player) {
        if (!settings.broadcastEffectEnabled()) {
            return;
        }

        player.addPotionEffect(new PotionEffect(
                settings.broadcastEffectType(),
                settings.broadcastEffectSeconds() * 20,
                settings.broadcastEffectAmplifier(),
                false,
                false,
                true));
    }
}
