package fun.celestix.shop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShopGUI {

    public static class MainHolder implements InventoryHolder {
        private final Map<Integer, String> slotToCategory = new HashMap<>();
        private int spawnerSlot = -1;

        public void setCategory(int slot, String id) {
            slotToCategory.put(slot, id);
        }

        public String getCategory(int slot) {
            return slotToCategory.get(slot);
        }

        public void setSpawnerSlot(int slot) {
            this.spawnerSlot = slot;
        }

        public boolean isSpawnerSlot(int slot) {
            return slot == spawnerSlot;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    public static class CategoryHolder implements InventoryHolder {
        private final String categoryId;
        private final Map<Integer, ShopManager.ShopItem> slotToItem = new HashMap<>();

        public CategoryHolder(String categoryId) {
            this.categoryId = categoryId;
        }

        public String getCategoryId() {
            return categoryId;
        }

        public void setItem(int slot, ShopManager.ShopItem item) {
            slotToItem.put(slot, item);
        }

        public ShopManager.ShopItem getItem(int slot) {
            return slotToItem.get(slot);
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    public static class SpawnerHolder implements InventoryHolder {
        private final Map<Integer, ShopManager.SpawnerItem> slotToSpawner = new HashMap<>();

        public void setSpawner(int slot, ShopManager.SpawnerItem spawner) {
            slotToSpawner.put(slot, spawner);
        }

        public ShopManager.SpawnerItem getSpawner(int slot) {
            return slotToSpawner.get(slot);
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    public static class SellHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    public static void openMainGUI(Player player, CelesShop plugin) {
        ShopManager manager = plugin.getShopManager();
        MainHolder holder = new MainHolder();
        Inventory inv = Bukkit.createInventory(holder, 36, ShopManager.color("&8&lCelesShop &7- Categories"));

        ItemStack glass = makeItem(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, glass);
        }

        for (ShopManager.ShopCategory cat : manager.getCategories()) {
            int slot = Math.min(35, Math.max(0, cat.slot()));
            ItemStack icon = makeItem(
                    cat.icon(),
                    cat.name(),
                    Arrays.asList(
                            ShopManager.color("&7Click to browse &f" + cat.items().size() + " &7items"),
                            ShopManager.color("&eSellable items supported in /sellgui")
                    )
            );
            inv.setItem(slot, icon);
            holder.setCategory(slot, cat.id());
        }

        int spawnerSlot = Math.min(35, Math.max(0, manager.getSpawnersCategorySlot()));
        ItemStack spawnerIcon = makeItem(
                manager.getSpawnersCategoryIcon(),
                manager.getSpawnersCategoryName(),
                Arrays.asList(
                        ShopManager.color("&7High-cost basic mob spawners"),
                        ShopManager.color("&cNo boss mobs or spawn eggs")
                )
        );
        inv.setItem(spawnerSlot, spawnerIcon);
        holder.setSpawnerSlot(spawnerSlot);

        inv.setItem(31, makeItem(
                Material.EMERALD,
                "&a&lOpen Sell GUI",
                List.of(ShopManager.color("&7Click to sell items from your inventory"))
        ));

        player.openInventory(inv);
    }

    public static void openCategoryGUI(Player player, CelesShop plugin, ShopManager.ShopCategory category) {
        ShopManager manager = plugin.getShopManager();
        CategoryHolder holder = new CategoryHolder(category.id());
        Inventory inv = Bukkit.createInventory(holder, 54, ShopManager.color(category.name()));

        int slot = 0;
        for (ShopManager.ShopItem item : category.items()) {
            if (slot >= 45) break;
            List<String> lore = Arrays.asList(
                    ShopManager.color(item.buyPrice() > 0 ? "&7Buy 1: &c$" + manager.formatMoney(item.buyPrice()) : "&7Buy: &8Disabled"),
                    ShopManager.color(item.buyPrice() > 0 ? "&7Buy 64: &c$" + manager.formatMoney(item.buyPrice() * 64) : ""),
                    ShopManager.color(item.sellPrice() > 0 ? "&7Sell 1: &a$" + manager.formatMoney(item.sellPrice()) : "&7Sell: &8Not sellable"),
                    ShopManager.color("&eLeft-Click: &fBuy x1"),
                    ShopManager.color("&6Right-Click: &fBuy x64")
            );
            inv.setItem(slot, makeItem(item.material(), "&f" + manager.formatMaterialName(item.material()), lore));
            holder.setItem(slot, item);
            slot++;
        }

        inv.setItem(49, makeItem(Material.ARROW, "&c&lBack to Categories", List.of()));
        player.openInventory(inv);
    }

    public static void openSpawnersGUI(Player player, CelesShop plugin) {
        ShopManager manager = plugin.getShopManager();
        SpawnerHolder holder = new SpawnerHolder();
        Inventory inv = Bukkit.createInventory(holder, 36, ShopManager.color(manager.getSpawnersCategoryName()));

        int[] slots = {10, 11, 12, 14, 15, 16};
        List<ShopManager.SpawnerItem> list = manager.getSpawners();
        for (int i = 0; i < list.size() && i < slots.length; i++) {
            ShopManager.SpawnerItem spawner = list.get(i);
            ItemStack display = manager.createSpawnerItem(spawner);
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                meta.setLore(Arrays.asList(
                        ShopManager.color("&7Mob: &f" + spawner.type().name()),
                        ShopManager.color("&7Price: &c$" + manager.formatMoney(spawner.price())),
                        ShopManager.color("&eClick to purchase spawner")
                ));
                display.setItemMeta(meta);
            }
            inv.setItem(slots[i], display);
            holder.setSpawner(slots[i], spawner);
        }

        inv.setItem(31, makeItem(Material.ARROW, "&c&lBack to Categories", List.of()));
        player.openInventory(inv);
    }

    public static void openSellGUI(Player player) {
        SellHolder holder = new SellHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, ShopManager.color("&2&lSell GUI &7- Drop Items"));

        ItemStack bar = makeItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, bar);
        }

        inv.setItem(49, makeItem(
                Material.LIME_WOOL,
                "&a&lConfirm & Sell All",
                List.of(ShopManager.color("&7Click to sell all sellable items above"))
        ));

        player.openInventory(inv);
    }

    private static ItemStack makeItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ShopManager.color(name));
            if (!lore.isEmpty()) {
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
