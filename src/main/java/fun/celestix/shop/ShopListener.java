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
