package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;

public class MyLabSMP extends JavaPlugin {
    private static MyLabSMP instance;
    private EconomyManager economy;
    private SellManager sellManager;
    private SellGUI sellGUI;
    private SpawnerManager spawnerManager;
    private TeamManager teamManager;
    private TeamClaimManager teamClaimManager;
    private SidebarManager sidebarManager;
    private SpawnProtectionManager spawnProtectionManager;
    private AuctionHouse auctionHouse;
    private ShopGUI shopGUI;
    private RandomTeleportManager randomTeleportManager;
    private CookieManager cookieManager;
    private NPCManager npcManager;
    private CookieShopGUI cookieShopGUI;
    private MobSackManager mobSackManager;
    private EndAccessManager endAccessManager;
    private CookieToolsManager cookieToolsManager;
    private HomeManager homeManager;
    private AntiCheatManager antiCheatManager;
    private OreSystemManager oreSystemManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        // Do not keep spawn chunks loaded when no player is nearby.
        // Player view-distance still controls which chunks are loaded around players.
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            world.setKeepSpawnInMemory(false);
            getLogger().info("Disabled keep-spawn-loaded for world: " + world.getName());
        }
        economy = new EconomyManager(this);
        sellManager = new SellManager(this);
        sellGUI = new SellGUI(this);
        spawnerManager = new SpawnerManager(this);
        teamManager = new TeamManager(this);
        teamClaimManager = new TeamClaimManager(this);
        sidebarManager = new SidebarManager(this);
        randomTeleportManager = new RandomTeleportManager(this);
        cookieManager = new CookieManager(this);
        mobSackManager = new MobSackManager(this);
        endAccessManager = new EndAccessManager(this);
        spawnProtectionManager = new SpawnProtectionManager(this);
        auctionHouse = new AuctionHouse(this);
        shopGUI = new ShopGUI(this);
        npcManager = new NPCManager(this);
        cookieShopGUI = new CookieShopGUI(this);
        cookieToolsManager = new CookieToolsManager(this);
        homeManager = new HomeManager(this);
        antiCheatManager = new AntiCheatManager(this);
        oreSystemManager = new OreSystemManager(this);

        getServer().getPluginManager().registerEvents(teamManager, this);
        getServer().getPluginManager().registerEvents(teamClaimManager, this);
        getServer().getPluginManager().registerEvents(sellGUI, this);
        getServer().getPluginManager().registerEvents(shopGUI, this);
        getServer().getPluginManager().registerEvents(cookieShopGUI, this);
        getServer().getPluginManager().registerEvents(mobSackManager, this);
        getServer().getPluginManager().registerEvents(endAccessManager, this);
        getServer().getPluginManager().registerEvents(homeManager, this);
        getCommand("spawn").setExecutor(spawnProtectionManager);
        getCommand("rtp").setExecutor(randomTeleportManager);
        getCommand("cookies").setExecutor(new CookieCommand(this));

        getServer().getScheduler().runTaskTimer(this, () -> {
            economy.saveBalances();
            for (Player player : Bukkit.getOnlinePlayers()) {
                sidebarManager.update(player);
            }
        }, 20L, 20L);
        getLogger().info("MY LAB SMP ENABLED");
    }

    @Override
    public void onDisable() {
        if (economy != null) economy.saveBalances();
        if (cookieManager != null) cookieManager.stop();
        if (spawnerManager != null) {
            spawnerManager.stop();
            spawnerManager.saveSpawners();
        }
        if (oreSystemManager != null) oreSystemManager.stop();
        getLogger().info("MyLabSMP has been disabled.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("claim")) {
            if (!(sender instanceof Player player)) { sender.sendMessage("Only players can use this command."); return true; }
            return teamClaimManager.handleCommand(player, args);
        }
        if (command.getName().equalsIgnoreCase("upgrade")) {
            if (!(sender instanceof Player player)) { sender.sendMessage("Only players can use this command."); return true; }
            return teamClaimManager.handleCommand(player, args);
        }
        if (command.getName().equalsIgnoreCase("openend")) {
            return endAccessManager.openEnd(sender);
        }
        if (command.getName().equalsIgnoreCase("performance")) {
            int chunks = 0, entities = 0;
            for (org.bukkit.World world : Bukkit.getWorlds()) {
                chunks += world.getLoadedChunks().length;
                entities += world.getEntities().size();
            }
            sender.sendMessage(ChatColor.GOLD + "MyLabSMP performance snapshot");
            sender.sendMessage(ChatColor.YELLOW + "Online players: " + Bukkit.getOnlinePlayers().size());
            sender.sendMessage(ChatColor.YELLOW + "Loaded chunks: " + chunks);
            sender.sendMessage(ChatColor.YELLOW + "Loaded entities: " + entities);
            try {
                double[] tps = (double[]) Bukkit.getServer().getClass().getMethod("getTPS").invoke(Bukkit.getServer());
                sender.sendMessage(ChatColor.YELLOW + "Server TPS: " + String.format("%.2f", Math.min(20.0, tps[0])) + " (1m)");
            } catch (ReflectiveOperationException | ClassCastException ignored) {
                sender.sendMessage(ChatColor.GRAY + "TPS reading is unavailable on this server API.");
            }
            sender.sendMessage(ChatColor.GRAY + "This reports server load; client FPS depends on each player's device.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("mylabnpc")) return npcManager.handleCommand(sender, args);
        if (command.getName().equalsIgnoreCase("cookieblock")) return cookieManager.handleBlockCommand(sender, args);
        if (command.getName().equalsIgnoreCase("homes")) {
            if (!(sender instanceof Player player)) { sender.sendMessage("Only players can use this command."); return true; }
            return homeManager.handleHomes(player);
        }
        if (command.getName().equalsIgnoreCase("home") || command.getName().equalsIgnoreCase("sethome")) {
            if (!(sender instanceof Player player)) { sender.sendMessage("Only players can use this command."); return true; }
            return homeManager.handleHome(player, command.getName(), args);
        }
        if (command.getName().equalsIgnoreCase("tpa")) {
            if (!(sender instanceof Player player)) { sender.sendMessage("Only players can use this command."); return true; }
            return homeManager.handleTpa(player, args);
        }
        if (command.getName().equalsIgnoreCase("give")) {
            if (!(sender instanceof Player admin)) { sender.sendMessage("Only players can use this command."); return true; }
            if (!admin.getName().equalsIgnoreCase("Tad7js")) {
                admin.sendMessage(ChatColor.RED + "You are not allowed to use this command!"); return true;
            }
            if (args.length < 4 || !args[1].equalsIgnoreCase("spawner")) {
                admin.sendMessage(ChatColor.YELLOW + "Usage: /give <player> spawner <amount> <mob> [level]");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) { admin.sendMessage(ChatColor.RED + "Player is not online!"); return true; }
            int amount;
            try { amount = Integer.parseInt(args[2]); }
            catch (NumberFormatException exception) { admin.sendMessage(ChatColor.RED + "Invalid amount!"); return true; }
            if (amount < 1 || amount > 64) { admin.sendMessage(ChatColor.RED + "Amount must be between 1 and 64!"); return true; }

            long level = 1L;
            int mobEnd = args.length;
            if (args.length >= 5) {
                try {
                    level = Long.parseLong(args[args.length - 1]);
                    mobEnd--;
                } catch (NumberFormatException ignored) {
                    // No numeric final argument: treat all remaining arguments as the mob name.
                }
            }
            if (level < 1) {
                admin.sendMessage(ChatColor.RED + "Spawner level must be at least 1!");
                return true;
            }

            String requestedMob = String.join(" ", Arrays.copyOfRange(args, 3, mobEnd))
                    .replace('_', ' ').trim().replaceAll("\\s+", " ");
            String mob = null;
            for (String availableMob : spawnerManager.getAllIncomes().keySet()) {
                if (availableMob.equalsIgnoreCase(requestedMob)) { mob = availableMob; break; }
            }
            if (mob == null) { admin.sendMessage(ChatColor.RED + "Unknown Money Spawner mob: " + requestedMob); return true; }
            ItemStack item = spawnerManager.createSpawnerItem(mob, amount, level);
            if (item == null) { admin.sendMessage(ChatColor.RED + "Could not create spawner!"); return true; }
            target.getInventory().addItem(item);
            admin.sendMessage(ChatColor.GREEN + "Given " + amount + " " + mob
                    + " Money Spawner(s), Level " + level + " to " + target.getName() + "!");
            target.sendMessage(ChatColor.GOLD + "You received " + amount + " " + mob
                    + " Money Spawner(s), Level " + level + "!");
            return true;
        }
        if (!(sender instanceof Player player)) { sender.sendMessage("Only players can use this command."); return true; }
        if (command.getName().equalsIgnoreCase("ah")) {
            if (args.length == 0) { auctionHouse.open(player); return true; }
            if (args[0].equalsIgnoreCase("sell")) {
                if (args.length != 2) { player.sendMessage(ChatColor.YELLOW + "Usage: /ah sell <price>"); return true; }
                double price;
                try { price = Double.parseDouble(args[1].replace(",", ".")); }
                catch (NumberFormatException exception) { player.sendMessage(ChatColor.RED + "Invalid price!"); return true; }
                auctionHouse.listItem(player, price); return true;
            }
            player.sendMessage(ChatColor.GOLD + "Auction House Commands:");
            player.sendMessage(ChatColor.YELLOW + "/ah - Open Auction House");
            player.sendMessage(ChatColor.YELLOW + "/ah sell <price> - Sell item in your hand");
            return true;
        }
        if (command.getName().equalsIgnoreCase("team")) return teamManager.handleCommand(player, args);
        if (command.getName().equalsIgnoreCase("bal")) {
            double balance = economy.getBalance(player.getUniqueId());
            player.sendMessage(ChatColor.GOLD + "Your balance: " + ChatColor.GREEN + String.format("%.2f", balance) + " $");
            return true;
        }
        if (command.getName().equalsIgnoreCase("sell")) { sellGUI.open(player); return true; }
        if (command.getName().equalsIgnoreCase("shop")) { shopGUI.open(player); return true; }
        if (command.getName().equalsIgnoreCase("cookieshop")) { cookieShopGUI.open(player); return true; }
        return false;
    }

    public EconomyManager getEconomy() { return economy; }
    public SellManager getSellManager() { return sellManager; }
    public TeamManager getTeamManager() { return teamManager; }
    public RandomTeleportManager getRandomTeleportManager() { return randomTeleportManager; }
    public SpawnProtectionManager getSpawnProtectionManager() { return spawnProtectionManager; }
    public CookieManager getCookieManager() { return cookieManager; }
    public ShopGUI getShopGUI() { return shopGUI; }
    public CookieShopGUI getCookieShopGUI() { return cookieShopGUI; }
    public MobSackManager getMobSackManager() { return mobSackManager; }
    public SellGUI getSellGUI() { return sellGUI; }
    public AuctionHouse getAuctionHouse() { return auctionHouse; }
    public OreSystemManager getOreSystemManager() { return oreSystemManager; }
    public static MyLabSMP getInstance() { return instance; }
}
