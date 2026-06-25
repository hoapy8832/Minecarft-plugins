package hoapy.epicplugin.feature.soularmor;

import hoapy.epicplugin.EpicPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SoulArmorHandler implements Listener {

    private final Map<UUID, ItemStack[]> pendingArmor = new ConcurrentHashMap<>();

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (event.getKeepInventory()) {
            return;
        }

        Player player = event.getEntity();
        ItemStack[] armor = cloneArmor(player.getInventory().getArmorContents());
        if (isEmpty(armor)) {
            return;
        }

        pendingArmor.put(player.getUniqueId(), armor);
        removeArmorFromDrops(event.getDrops(), armor);
        player.getInventory().setArmorContents(new ItemStack[4]);
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        restoreArmor(event.getPlayer());
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!pendingArmor.containsKey(event.getPlayer().getUniqueId())) {
            return;
        }
        restoreArmor(event.getPlayer());
    }

    private void restoreArmor(Player player) {
        EpicPlugin plugin = EpicPlugin.getInstance();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            ItemStack[] armor = pendingArmor.remove(player.getUniqueId());
            if (armor == null) {
                return;
            }

            player.getInventory().setArmorContents(armor);
        });
    }

    private static ItemStack[] cloneArmor(ItemStack[] armor) {
        ItemStack[] cloned = new ItemStack[4];
        for (int i = 0; i < armor.length; i++) {
            ItemStack piece = armor[i];
            cloned[i] = piece == null || piece.getType().isAir() ? null : piece.clone();
        }
        return cloned;
    }

    private static boolean isEmpty(ItemStack[] armor) {
        for (ItemStack piece : armor) {
            if (piece != null && !piece.getType().isAir()) {
                return false;
            }
        }
        return true;
    }

    private static void removeArmorFromDrops(List<ItemStack> drops, ItemStack[] armor) {
        for (ItemStack piece : armor) {
            if (piece == null || piece.getType().isAir()) {
                continue;
            }

            Iterator<ItemStack> iterator = drops.iterator();
            while (iterator.hasNext()) {
                ItemStack drop = iterator.next();
                if (drop.isSimilar(piece) && drop.getAmount() == piece.getAmount()) {
                    iterator.remove();
                    break;
                }
            }
        }
    }
}
