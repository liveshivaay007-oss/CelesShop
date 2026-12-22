package fun.celestix.shop;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class CelesShop extends JavaPlugin {

    private static CelesShop instance;
    private Economy economy;
    private ShopManager shopManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        if (!setupEconomy()) {
            getLogger().severe("Vault economy not found! Disabling CelesShop.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.shopManager = new ShopManager(this);
        this.shopManager.loadConfigData();

        ShopCommand shopCommand = new ShopCommand(this);
        if (getCommand("shop") != null) {
            getCommand("shop").setExecutor(shopCommand);
        }
        if (getCommand("sellgui") != null) {
            getCommand("sellgui").setExecutor(shopCommand);
        }
        if (getCommand("sellwand") != null) {
            getCommand("sellwand").setExecutor(shopCommand);
            getCommand("sellwand").setTabCompleter(shopCommand);
        }

        getServer().getPluginManager().registerEvents(new ShopListener(this), this);
        getLogger().info("CelesShop enabled.");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }

    public static CelesShop getInstance() {
        return instance;
    }

    public Economy getEconomy() {
        return economy;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }
}
