package fun.celestix.shop;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ShopCommand implements CommandExecutor, TabCompleter {

    private final CelesShop plugin;

    public ShopCommand(CelesShop plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        String prefix = plugin.getShopManager().getPrefix();

        if (cmd.equals("shop")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ShopManager.color(prefix + "&cPlayers only."));
                return true;
            }
            ShopGUI.openMainGUI(player, plugin);
            return true;
        }

        if (cmd.equals("sellgui")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ShopManager.color(prefix + "&cPlayers only."));
                return true;
            }
            ShopGUI.openSellGUI(player);
            return true;
        }

        if (cmd.equals("sellwand")) {
            if (!sender.hasPermission("celesshop.admin")) {
                sender.sendMessage(ShopManager.color(prefix + "&cNo permission."));
                return true;
            }
            if (args.length < 1) {
                sender.sendMessage(ShopManager.color(prefix + "&cUsage: /sellwand <player> [uses]"));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(ShopManager.color(prefix + "&cPlayer not found or offline."));
                return true;
            }
            int uses = 25;
            if (args.length >= 2) {
                try {
                    uses = Math.max(1, Integer.parseInt(args[1]));
                } catch (NumberFormatException ignored) {
                }
            }
            ItemStack wand = plugin.getShopManager().createSellWand(uses);
            Map<Integer, ItemStack> left = target.getInventory().addItem(wand);
            for (ItemStack drop : left.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), drop);
            }
            sender.sendMessage(ShopManager.color(prefix + "&aGave a Sell Wand (&e" + uses + " uses&a) to &f" + target.getName()));
            target.sendMessage(ShopManager.color(prefix + "&aYou received a &6Sell Wand &7(&e" + uses + " uses&7)!"));
            return true;
        }

        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("sellwand")) {
            return List.of();
        }
        if (args.length == 1) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            return names;
        }
        if (args.length == 2) {
            return Arrays.asList("10", "25", "50", "100");
        }
        return List.of();
    }
}
