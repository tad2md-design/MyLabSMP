
package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class AuctionHouse implements Listener {

    private final MyLabSMP plugin;
    private final Map<String, Listing> listings = new LinkedHashMap<>();
    private final Map<UUID, Boolean> myListingsView = new HashMap<>();
    private final Map<UUID, Boolean> waitingForPrice = new HashMap<>();

    private static final int PAGE_SIZE = 45;
    private static final String TITLE = ChatColor.DARK_GRAY + "Auction House";

    private static class Listing {
        String id;
        UUID seller;
        ItemStack item;
        double price;

        Listing(String id, UUID seller, ItemStack item, double price) {
            this.id = id;
            this.seller = seller;
            this.item = item.clone();
            this.price = price;
        }
    }

    private static class AuctionHolder implements InventoryHolder {
        Inventory inventory;
        int page;
        boolean own;
        Map<Integer, String> listingSlots = new HashMap<>();

        AuctionHolder(int page, boolean own) {
            this.page = page;
            this.own = own;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    public AuctionHouse(MyLabSMP plugin) {
        this.plugin = plugin;
        loadListings();
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player player) {
        openPage(player, 0, false);
    }

    private void openPage(Player player, int page, boolean own) {
        List<Listing> available = new ArrayList<>();

        for (Listing listing : listings.values()) {
            if (!own || listing.seller.equals(player.getUniqueId())) {
                available.add(listing);
            }
        }

        int maxPage = Math.max(0, (available.size() - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, maxPage));

        AuctionHolder holder = new AuctionHolder(page, own);
        Inventory inventory = Bukkit.createInventory(holder, 54, TITLE);
        holder.inventory = inventory;

        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, available.size());

        for (int i = start; i < end; i++) {
            Listing listing = available.get(i);
            int slot = i - start;

            ItemStack display = listing.item.clone();
            ItemMeta meta = display.getItemMeta();

            if (meta != null) {
                List<String> lore = meta.hasLore()
                        ? new ArrayList<>(meta.getLore())
                        : new ArrayList<>();

                lore.add("");
                lore.add(ChatColor.GOLD + "Price: $" + format(listing.price));

                OfflinePlayer seller = Bukkit.getOfflinePlayer(listing.seller);
                String sellerName = seller.getName() == null
                        ? "Unknown" : seller.getName();

                lore.add(ChatColor.GRAY + "Seller: " + sellerName);
                lore.add("");
                lore.add(ChatColor.YELLOW + "Click to purchase");

                meta.setLore(lore);
                display.setItemMeta(meta);
            }

            inventory.setItem(slot, display);
            holder.listingSlots.put(slot, listing.id);
        }

        inventory.setItem(45, button(
                Material.ARROW,
                ChatColor.YELLOW + "Previous Page"
        ));

        inventory.setItem(47, button(
                Material.BOOK,
                ChatColor.AQUA + (own ? "All Listings" : "My Listings")
        ));

        inventory.setItem(49, button(
                Material.GOLD_INGOT,
                ChatColor.GOLD + "Auction House",
                ChatColor.GRAY + "Page: " + (page + 1) + "/" + (maxPage + 1),
                ChatColor.GRAY + "Listings: " + available.size(),
                "",
                ChatColor.YELLOW + "Use /ah sell <price>",
                ChatColor.GRAY + "to list the item in your hand."
        ));

        inventory.setItem(51, button(
                Material.EMERALD,
                ChatColor.GREEN + "Sell Item",
                ChatColor.GRAY + "Hold an item and use:",
                ChatColor.YELLOW + "/ah sell <price>"
        ));

        inventory.setItem(53, button(
                Material.ARROW,
                ChatColor.YELLOW + "Next Page"
        ));

        player.openInventory(inventory);
    }

    private ItemStack button(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(Arrays.asList(lore));
            item.setItemMeta(meta);
        }

        return item;
    }

    public boolean listItem(Player player, double price) {
        if (!Double.isFinite(price) || price <= 0) {
            player.sendMessage(ChatColor.RED + "Invalid price.");
            return false;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();

        if (hand.getType() == Material.AIR) {
            player.sendMessage(ChatColor.RED + "Hold an item in your hand.");
            return false;
        }

        ItemStack listedItem = hand.clone();
        String id = UUID.randomUUID().toString();

        listings.put(id, new Listing(
                id,
                player.getUniqueId(),
                listedItem,
                price
        ));

        player.getInventory().setItemInMainHand(null);

        saveListings();

        player.sendMessage(
                ChatColor.GREEN + "Your item was listed for $"
                + format(price) + "!"
        );

        return true;
    }

    private void buy(Player buyer, String id) {
        Listing listing = listings.get(id);

        if (listing == null) {
            buyer.sendMessage(ChatColor.RED + "This listing is no longer available.");
            open(buyer);
            return;
        }

        if (listing.seller.equals(buyer.getUniqueId())) {
            buyer.sendMessage(ChatColor.RED + "You cannot buy your own item.");
            return;
        }

        if (plugin.getEconomy().getBalance(buyer.getUniqueId()) < listing.price) {
            buyer.sendMessage(ChatColor.RED + "You don't have enough money.");
            return;
        }

        if (!plugin.getEconomy().removeMoney(
                buyer.getUniqueId(), listing.price)) {
            buyer.sendMessage(ChatColor.RED + "Purchase failed.");
            return;
        }

        plugin.getEconomy().addMoney(
                listing.seller, listing.price
        );

        listings.remove(id);
        saveListings();

        HashMap<Integer, ItemStack> leftovers =
                buyer.getInventory().addItem(listing.item.clone());

        for (ItemStack leftover : leftovers.values()) {
            buyer.getWorld().dropItemNaturally(
                    buyer.getLocation(), leftover
            );
        }

        buyer.sendMessage(
                ChatColor.GREEN + "You bought "
                + listing.item.getType().name()
                + " for $" + format(listing.price) + "!"
        );

        Player seller = Bukkit.getPlayer(listing.seller);

        if (seller != null) {
            seller.sendMessage(
                    ChatColor.GREEN + "Your auction item was sold for $"
                    + format(listing.price) + "!"
            );
        }

        openPage(buyer, 0, false);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory()
                .getHolder() instanceof AuctionHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getRawSlot();

        if (slot < 0 || slot >= 54) return;

        if (holder.listingSlots.containsKey(slot)) {
            buy(player, holder.listingSlots.get(slot));
            return;
        }

        if (slot == 45) {
            openPage(player, holder.page - 1, holder.own);
        } else if (slot == 53) {
            openPage(player, holder.page + 1, holder.own);
        } else if (slot == 47) {
            openPage(player, 0, !holder.own);
        } else if (slot == 51) {
            player.closeInventory();
            player.sendMessage(
                    ChatColor.YELLOW + "Hold an item and type /ah sell <price>"
            );
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory()
                .getHolder() instanceof AuctionHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();

        if (!waitingForPrice.remove(uuid, true)) return;

        event.setCancelled(true);

        String message = event.getMessage().trim();

        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = event.getPlayer();

            if (message.equalsIgnoreCase("cancel")) {
                player.sendMessage(ChatColor.YELLOW + "Listing cancelled.");
                return;
            }

            try {
                double price = Double.parseDouble(
                        message.replace(",", ".")
                );

                listItem(player, price);
            } catch (NumberFormatException exception) {
                player.sendMessage(ChatColor.RED + "Enter a valid number.");
            }
        });
    }

    private String format(double value) {
        return String.format(Locale.US, "%,.2f", value);
    }

    private void loadListings() {
        ConfigurationSection section =
                plugin.getConfig().getConfigurationSection("auction-listings");

        if (section == null) return;

        for (String id : section.getKeys(false)) {
            String path = "auction-listings." + id;

            try {
                UUID seller = UUID.fromString(
                        plugin.getConfig().getString(path + ".seller")
                );

                ItemStack item = plugin.getConfig().getItemStack(path + ".item");
                double price = plugin.getConfig().getDouble(path + ".price");

                if (item == null || item.getType() == Material.AIR
                        || !Double.isFinite(price) || price <= 0) {
                    continue;
                }

                listings.put(id, new Listing(id, seller, item, price));
            } catch (Exception exception) {
                plugin.getLogger().warning(
                        "Could not load auction listing: " + id
                );
            }
        }
    }

    private void saveListings() {
        plugin.getConfig().set("auction-listings", null);

        for (Listing listing : listings.values()) {
            String path = "auction-listings." + listing.id;

            plugin.getConfig().set(
                    path + ".seller", listing.seller.toString()
            );
            plugin.getConfig().set(
                    path + ".item", listing.item.clone()
            );
            plugin.getConfig().set(
                    path + ".price", listing.price
            );
        }

        plugin.saveConfig();
    }
}

