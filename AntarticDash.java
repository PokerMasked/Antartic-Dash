package me.poker.antarticDash;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class AntarticDash extends JavaPlugin implements Listener, CommandExecutor {

    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Set<UUID> fallImmunity = new HashSet<>();

    private final String CUSTOM_SWORD_NAME = "§9§lAntartic Dashing Blade";
    private final long COOLDOWN_TIME_MILLIS = 40 * 1000L;

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        if (this.getCommand("antarticdash") != null) {
            this.getCommand("antarticdash").setExecutor(this);
        }
        getLogger().info("AntarticDash Plugin Enabled!");
    }

    @Override
    public void onDisable() {
        cooldowns.clear();
        fallImmunity.clear();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Fix: Explicitly check indices args[0], args[1], and args[2]
        if (args.length >= 3 && args[0].equalsIgnoreCase("give")) {
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage("§cPlayer not found.");
                return true;
            }

            int amount;
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                sender.sendMessage("§cAmount must be a valid number.");
                return true;
            }

            ItemStack dashSword = new ItemStack(Material.NETHERITE_SWORD, amount);
            ItemMeta meta = dashSword.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(CUSTOM_SWORD_NAME);
                meta.setLore(List.of(
                        "§7Hold SHIFT and Right-Click to launch",
                        "§7yourself in the air !",
                        "§7Cooldown: 40 Seconds"
                ));
                dashSword.setItemMeta(meta);
            }

            target.getInventory().addItem(dashSword);
            sender.sendMessage("§aGave " + amount + "x " + CUSTOM_SWORD_NAME + " to " + target.getName());
            return true;
        }

        sender.sendMessage("§cUsage: /antarticdash give <player> <amount>");
        return true;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if ((event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)
                && item != null && item.getType() == Material.NETHERITE_SWORD && item.hasItemMeta() && player.isSneaking()) {

            ItemMeta meta = item.getItemMeta();
            if (meta != null && CUSTOM_SWORD_NAME.equals(meta.getDisplayName())) {

                event.setCancelled(true);

                long currentTime = System.currentTimeMillis();
                if (cooldowns.containsKey(player.getUniqueId())) {
                    long timeLeft = cooldowns.get(player.getUniqueId()) - currentTime;
                    if (timeLeft > 0) {
                        long secondsLeft = (timeLeft / 1000) + 1;
                        player.sendMessage("§cAntartic Dash is on cooldown for another " + secondsLeft + "s!");
                        return;
                    }
                }

                cooldowns.put(player.getUniqueId(), currentTime + COOLDOWN_TIME_MILLIS);
                fallImmunity.add(player.getUniqueId());

                Vector direction = player.getLocation().getDirection();
                direction.multiply(3.25);
                player.setVelocity(direction);

                player.sendMessage("§b§lDASHING!");
                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1.0f, 0.8f);
            }
        }
    }

    @EventHandler
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
                if (fallImmunity.contains(player.getUniqueId())) {
                    event.setCancelled(true);
                    fallImmunity.remove(player.getUniqueId());
                }
            }
        }
    }
}
