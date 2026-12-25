package ru.aethel.veilpotion;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

import java.util.Arrays;
import java.util.List;

public class VeilPotion extends JavaPlugin implements Listener {

    private final Component anonMask = Component.text("???", NamedTextColor.DARK_GRAY, TextDecoration.OBFUSCATED);
    private final Component anonLabel = Component.text("[???]", NamedTextColor.DARK_GRAY);

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("VeilPotion успешно запущен! Логи CoreProtect работают штатно.");
    }

    private boolean isHidden(Player player) {
        return player != null && player.hasPotionEffect(PotionEffectType.INVISIBILITY);
    }

    private void updateTab(Player player, boolean hide) {
        if (hide) {
            player.playerListName(anonMask);
        } else {
            player.playerListName(null);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(this, () -> updateTab(player, isHidden(player)), 2L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPotionChange(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!PotionEffectType.INVISIBILITY.equals(event.getModifiedType())) return;

        boolean willBeHidden = event.getNewEffect() != null;
        Bukkit.getScheduler().runTask(this, () -> updateTab(player, willBeHidden));
    }

    @EventHandler
    public void onServerListPing(PaperServerListPingEvent event) {
        event.getListedPlayers().removeIf(info -> {
            Player p = Bukkit.getPlayer(info.id());
            return isHidden(p);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player sender = event.getPlayer();
        if (!isHidden(sender)) return;

        event.renderer((source, sourceDisplayName, message, viewer) ->
                anonLabel.append(Component.text(": ", NamedTextColor.GRAY)).append(message.color(NamedTextColor.GRAY))
        );
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Component deathMsg = event.deathMessage();
        if (deathMsg == null) return;

        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        if (isHidden(victim)) {
            deathMsg = deathMsg.replaceText(TextReplacementConfig.builder()
                    .matchLiteral(victim.getName())
                    .replacement(anonMask)
                    .build());
        }

        if (isHidden(killer)) {
            deathMsg = deathMsg.replaceText(TextReplacementConfig.builder()
                    .matchLiteral(killer.getName())
                    .replacement(anonMask)
                    .build());
        }

        event.deathMessage(deathMsg);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPrivateMessage(PlayerCommandPreprocessEvent event) {
        Player sender = event.getPlayer();
        if (!isHidden(sender)) return;

        String raw = event.getMessage();
        String[] parts = raw.split(" ", 3);
        if (parts.length < 3) return;

        String cmd = parts[0].toLowerCase();
        List<String> msgCommands = Arrays.asList("/msg", "/tell", "/w", "/minecraft:msg", "/minecraft:tell", "/minecraft:w");

        if (msgCommands.contains(cmd)) {
            Player target = Bukkit.getPlayerExact(parts[1]);
            if (target != null && target.isOnline()) {
                event.setCancelled(true);
                String text = parts[2];

                target.sendMessage(Component.text("[??? -> Тебе]: ", NamedTextColor.DARK_PURPLE)
                        .append(Component.text(text, NamedTextColor.LIGHT_PURPLE)));
                sender.sendMessage(Component.text("[Ты (скрыт) -> " + target.getName() + "]: ", NamedTextColor.DARK_PURPLE)
                        .append(Component.text(text, NamedTextColor.LIGHT_PURPLE)));

                getLogger().info("[Скрытое ЛС] " + sender.getName() + " -> " + target.getName() + ": " + text);
            }
        }
    }
}
