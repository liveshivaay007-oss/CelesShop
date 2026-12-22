package fun.celestix.shop;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class ShopListener implements Listener {

    private final CelesShop plugin;

    public ShopListener(CelesShop plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Inventory top = event.getView().getTopInventory();

        if (top.getHolder() instanceof ShopGUI.MainHolder mainHolder) {
            event.setCancelled(true);
            if (event.getClickedInventory() != top) return;

            int slot = event.getSlot();
            if (slot == 31) {
                ShopGUI.openSellGUI(player);
                return;
            }
            if (mainHolder.isSpawnerSlot(slot)) {
                ShopGUI.openSpawnersGUI(player, plugin);
                return;
            }
            String catId = mainHolder.getCategory(slot);
            if (catId != null) {
                plugin.getShopManager().getCategoryById(catId)
                        .ifPresent(cat -> ShopGUI.openCategoryGUI(player, plugin, cat, 0));
            }
            return;
        }

        if (top.getHolder() instanceof ShopGUI.CategoryHolder catHolder) {
            event.setCancelled(true);
            if (event.getClickedInventory() != top) return;

            int slot = event.getSlot();
            if (slot == 49) {
                ShopGUI.openMainGUI(player, plugin);
                return;
            }
            if (slot == 45) {
                plugin.getShopManager().getCategoryById(catHolder.getCategoryId())
                        .ifPresent(cat -> ShopGUI.openCategoryGUI(player, plugin, cat, catHolder.getPage() - 1));
                return;
            }
            if (slot == 53) {
                plugin.getShopManager().getCategoryById(catHolder.getCategoryId())
                        .ifPresent(cat -> ShopGUI.openCategoryGUI(player, plugin, cat, catHolder.getPage() + 1));
                return;
            }

            ShopManager.ShopItem item = catHolder.getItem(slot);
            if (item == null || item.buyPrice() <= 0) return;

            int amount = event.isRightClick() ? 64 : 1;
            double totalPrice = item.buyPrice() * amount;
            plugin.getShopManager().buyItem(player, item.material(), amount, totalPrice);
            return;
        }

        if (top.getHolder() instanceof ShopGUI.SpawnerHolder spawnerHolder) {
            event.setCancelled(true);
            if (event.getClickedInventory() != top) return;

            int slot = event.getSlot();
            if (slot == 31) {
                ShopGUI.openMainGUI(player, plugin);
                return;
            }

            ShopManager.SpawnerItem spawner = spawnerHolder.getSpawner(slot);
            if (spawner != null) {
                plugin.getShopManager().buySpawner(player, spawner);
            }
            return;
        }

        if (top.getHolder() instanceof ShopGUI.SellHolder) {
            if (event.getClickedInventory() == top && event.getSlot() >= 45) {
                event.setCancelled(true);
                if (event.getSlot() == 49) {
                    Inventory sellInv = Bukkit.createInventory(null, 45);
                    for (int i = 0; i < 45; i++) {
                        sellInv.setItem(i, top.getItem(i));
                        top.setItem(i, null);
                    }
                    int sold = plugin.getShopManager().sellInventoryContents(player, sellInv, true);
                    if (sold == 0) {
                        player.sendMessage(ShopManager.color(plugin.getShopManager().getPrefix() + "&cNo sellable items found."));
                    }
                    player.closeInventory();
                }
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        Inventory top = event.getInventory();
        if (!(top.getHolder() instanceof ShopGUI.SellHolder)) return;

        for (int i = 0; i < 45; i++) {
            ItemStack item = top.getItem(i);
            if (item != null && !item.getType().isAir()) {
                var left = player.getInventory().addItem(item);
                for (ItemStack drop : left.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);
                }
                top.setItem(i, null);
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (!player.isSneaking()) return;

        ItemStack hand = event.getItem();
        ShopManager manager = plugin.getShopManager();
        if (!manager.isSellWand(hand)) return;

        Block clicked = event.getClickedBlock();
        if (clicked == null || !(clicked.getState() instanceof Chest chest)) return;

        event.setCancelled(true);
        int sold = manager.sellInventoryContents(player, chest.getInventory(), false);
        if (sold <= 0) {
            player.sendMessage(ShopManager.color(manager.getPrefix() + "&eNo sellable items in this chest."));
            return;
        }
        manager.decrementWandUse(player, hand);
    }
}
