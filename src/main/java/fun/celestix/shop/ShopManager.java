package fun.celestix.shop;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class ShopManager {

    public record ShopItem(Material material, double buyPrice, double sellPrice) {}

    public record ShopCategory(String id, String name, Material icon, int slot, List<ShopItem> items) {}

    public record SpawnerItem(EntityType type, String displayName, double price) {}

    private static final Set<EntityType> ALLOWED_SPAWNERS = EnumSet.of(
            EntityType.ZOMBIE,
            EntityType.SKELETON,
            EntityType.SPIDER,
            EntityType.CREEPER,
            EntityType.ENDERMAN,
            EntityType.IRON_GOLEM
    );

    private final CelesShop plugin;
    private final NamespacedKey wandUsesKey;
    private final List<ShopCategory> categories = new ArrayList<>();
    private final Map<Material, Double> sellPrices = new EnumMap<>(Material.class);
    private final List<SpawnerItem> spawners = new ArrayList<>();

    public ShopManager(CelesShop plugin) {
        this.plugin = plugin;
        this.wandUsesKey = new NamespacedKey(plugin, "sellwand_uses");
    }

    public void loadConfigData() {
        categories.clear();
        sellPrices.clear();
        spawners.clear();

        ConfigurationSection catsSection = plugin.getConfig().getConfigurationSection("categories");
        if (catsSection != null) {
            for (String id : catsSection.getKeys(false)) {
                ConfigurationSection sec = catsSection.getConfigurationSection(id);
                if (sec == null) continue;

                String name = sec.getString("name", id);
                Material icon = parseMaterial(sec.getString("icon", "CHEST"), Material.CHEST);
                int slot = sec.getInt("slot", 10);

                List<ShopItem> items = new ArrayList<>();
                ConfigurationSection itemsSec = sec.getConfigurationSection("items");
                if (itemsSec != null) {
                    for (String matName : itemsSec.getKeys(false)) {
                        Material mat = Material.matchMaterial(matName.toUpperCase(Locale.ROOT));
                        if (mat == null || mat.name().endsWith("_SPAWN_EGG") || mat == Material.SPAWNER) {
                            continue;
                        }
                        double buy = itemsSec.getDouble(matName + ".buy", -1.0);
                        double sell = itemsSec.getDouble(matName + ".sell", -1.0);
                        items.add(new ShopItem(mat, buy, sell));
                        if (sell > 0) {
                            sellPrices.put(mat, sell);
                        }
                    }
                }

                categories.add(new ShopCategory(id, name, icon, slot, items));
            }
        }

        ConfigurationSection spawnerSec = plugin.getConfig().getConfigurationSection("spawners.items");
        if (spawnerSec != null) {
            for (String key : spawnerSec.getKeys(false)) {
                EntityType type;
                try {
                    type = EntityType.valueOf(key.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    continue;
                }
                if (!ALLOWED_SPAWNERS.contains(type)) {
                    plugin.getLogger().warning("Skipped disallowed spawner type: " + key);
                    continue;
                }
                String name = spawnerSec.getString(key + ".name", type.name() + " Spawner");
                double price = spawnerSec.getDouble(key + ".price", 250000.0);
                spawners.add(new SpawnerItem(type, name, price));
            }
        }
    }

    private Material parseMaterial(String name, Material fallback) {
        Material mat = Material.matchMaterial(name.toUpperCase(Locale.ROOT));
        return mat != null ? mat : fallback;
    }

    public List<ShopCategory> getCategories() {
        return categories;
    }

    public Optional<ShopCategory> getCategoryById(String id) {
        return categories.stream().filter(c -> c.id().equalsIgnoreCase(id)).findFirst();
    }

    public List<SpawnerItem> getSpawners() {
        return spawners;
    }

    public String getSpawnersCategoryName() {
        return plugin.getConfig().getString("spawners.category-name", "&5&lSpawners");
    }

    public Material getSpawnersCategoryIcon() {
        return parseMaterial(plugin.getConfig().getString("spawners.category-icon", "SPAWNER"), Material.SPAWNER);
    }

    public int getSpawnersCategorySlot() {
        return plugin.getConfig().getInt("spawners.category-slot", 24);
    }

    public double getSellPrice(Material material) {
        return sellPrices.getOrDefault(material, -1.0);
    }

    public boolean buyItem(Player player, Material material, int amount, double price) {
        if (price <= 0) {
            player.sendMessage(color(getPrefix() + "&cThis item cannot be bought."));
            return false;
        }
        if (!plugin.getEconomy().has(player, price)) {
            player.sendMessage(color(getPrefix() + "&cNot enough money! Need &6$" + formatMoney(price)));
            return false;
        }

        plugin.getEconomy().withdrawPlayer(player, price);
        ItemStack stack = new ItemStack(material, amount);
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
        for (ItemStack drop : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }

        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
        sendBuyTitle(player, price, amount, formatMaterialName(material));
        return true;
    }

    public boolean buySpawner(Player player, SpawnerItem spawner) {
        if (!ALLOWED_SPAWNERS.contains(spawner.type())) {
            player.sendMessage(color(getPrefix() + "&cThis spawner is disabled."));
            return false;
        }
        if (!plugin.getEconomy().has(player, spawner.price())) {
            player.sendMessage(color(getPrefix() + "&cNot enough money! Need &6$" + formatMoney(spawner.price())));
            return false;
        }

        plugin.getEconomy().withdrawPlayer(player, spawner.price());
        ItemStack spawnerItem = createSpawnerItem(spawner);
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(spawnerItem);
        for (ItemStack drop : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }

        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.0f);
        sendBuyTitle(player, spawner.price(), 1, ChatColor.stripColor(color(spawner.displayName())));
        return true;
    }

    public ItemStack createSpawnerItem(SpawnerItem spawner) {
        ItemStack item = new ItemStack(Material.SPAWNER, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof BlockStateMeta blockMeta) {
            if (blockMeta.getBlockState() instanceof CreatureSpawner cs) {
                cs.setSpawnedType(spawner.type());
                blockMeta.setBlockState(cs);
            }
            blockMeta.setDisplayName(color(spawner.displayName()));
            blockMeta.setLore(Arrays.asList(
                    color("&7Place to spawn &f" + spawner.type().name()),
                    color("&cHigh-tier economy spawner")
            ));
            item.setItemMeta(blockMeta);
        }
        return item;
    }

    public int sellInventoryContents(Player player, Inventory inventory, boolean returnUnsoldToPlayer) {
        double totalEarned = 0.0;
        int totalSoldItems = 0;

        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item == null || item.getType().isAir()) continue;
            if (item.getType() == Material.SPAWNER || item.getType().name().endsWith("_SPAWN_EGG")) {
                if (returnUnsoldToPlayer) {
                    giveOrDrop(player, item);
                    inventory.setItem(i, null);
                }
                continue;
            }

            double unitPrice = getSellPrice(item.getType());
            if (unitPrice > 0) {
                int count = item.getAmount();
                totalEarned += unitPrice * count;
                totalSoldItems += count;
                inventory.setItem(i, null);
            } else if (returnUnsoldToPlayer) {
                giveOrDrop(player, item);
                inventory.setItem(i, null);
            }
        }

        if (totalSoldItems > 0 && totalEarned > 0) {
            plugin.getEconomy().depositPlayer(player, totalEarned);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
            sendSellTitle(player, totalEarned, totalSoldItems);
        }
        return totalSoldItems;
    }

    public ItemStack createSellWand(int uses) {
        ItemStack wand = new ItemStack(Material.STICK, 1);
        ItemMeta meta = wand.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(plugin.getConfig().getString("sell-wand.name", "&6&lSell Wand")));
            List<String> lore = new ArrayList<>();
            for (String line : plugin.getConfig().getStringList("sell-wand.lore")) {
                lore.add(color(line.replace("%uses%", String.valueOf(uses))));
            }
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(wandUsesKey, PersistentDataType.INTEGER, uses);
            wand.setItemMeta(meta);
        }
        return wand;
    }

    public boolean isSellWand(ItemStack item) {
        if (item == null || item.getType() != Material.STICK || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(wandUsesKey, PersistentDataType.INTEGER);
    }

    public int getWandUses(ItemStack item) {
        if (!isSellWand(item)) return 0;
        Integer uses = item.getItemMeta().getPersistentDataContainer().get(wandUsesKey, PersistentDataType.INTEGER);
        return uses != null ? uses : 0;
    }

    public void decrementWandUse(Player player, ItemStack item) {
        int uses = getWandUses(item);
        if (uses <= 1) {
            item.setAmount(0);
            player.sendMessage(color(getPrefix() + "&cYour Sell Wand broke after its final use."));
            return;
        }
        int nextUses = uses - 1;
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(wandUsesKey, PersistentDataType.INTEGER, nextUses);
            List<String> lore = new ArrayList<>();
            for (String line : plugin.getConfig().getStringList("sell-wand.lore")) {
                lore.add(color(line.replace("%uses%", String.valueOf(nextUses))));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
    }

    public void sendBuyTitle(Player player, double amount, int count, String itemName) {
        String title = color(plugin.getConfig().getString("titles.buy-title", "&c&l-$%amount%")
                .replace("%amount%", formatMoney(amount)));
        String subtitle = color(plugin.getConfig().getString("titles.buy-subtitle", "&7Purchased &f%amount_items%x %item%")
                .replace("%amount_items%", String.valueOf(count))
                .replace("%item%", itemName));
        player.sendTitle(title, subtitle, 8, 35, 12);
    }

    public void sendSellTitle(Player player, double amount, int count) {
        String title = color(plugin.getConfig().getString("titles.sell-title", "&a&l+$%amount%")
                .replace("%amount%", formatMoney(amount)));
        String subtitle = color(plugin.getConfig().getString("titles.sell-subtitle", "&7Sold &f%amount_items% &7items")
                .replace("%amount_items%", String.valueOf(count)));
        player.sendTitle(title, subtitle, 8, 35, 12);
    }

    private void giveOrDrop(Player player, ItemStack item) {
        Map<Integer, ItemStack> left = player.getInventory().addItem(item);
        for (ItemStack drop : left.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
    }

    public String formatMaterialName(Material mat) {
        String[] parts = mat.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }

    public String formatMoney(double amount) {
        if (amount == Math.floor(amount)) {
            return String.format(Locale.US, "%,.0f", amount);
        }
        return String.format(Locale.US, "%,.2f", amount);
    }

    public String getPrefix() {
        return plugin.getConfig().getString("prefix", "&8[&6Celes&eShop&8] ");
    }

    public static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
