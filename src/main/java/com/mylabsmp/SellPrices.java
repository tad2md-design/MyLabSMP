package com.mylabsmp;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

public class SellPrices {

    private static final Map<Material, Double> PRICES =
            new EnumMap<>(Material.class);

    private static final Set<String> BLOCKED = Set.of(
            "SPAWNER",
            "TRIAL_SPAWNER",
            "VAULT",
            "BEDROCK",
            "BARRIER",
            "COMMAND_BLOCK",
            "CHAIN_COMMAND_BLOCK",
            "REPEATING_COMMAND_BLOCK",
            "STRUCTURE_BLOCK",
            "STRUCTURE_VOID",
            "JIGSAW",
            "DEBUG_STICK",
            "KNOWLEDGE_BOOK",
            "LIGHT",
            "REINFORCED_DEEPSLATE"
    );

    static {
        for (Material material : Material.values()) {
            if (!material.isItem() || material.isAir()) {
                continue;
            }

            String name = material.name();

            if (isBlocked(name)) {
                continue;
            }

            PRICES.put(material, calculatePrice(material, name));
        }
    }

    private static boolean isBlocked(String name) {
        return BLOCKED.contains(name)
                || name.endsWith("_SPAWN_EGG");
    }

    private static double calculatePrice(Material material, String name) {

        // NETHERITE: keep raw materials valuable, but prevent gear-box resale profit.
        if (name.equals("NETHERITE_INGOT")) return 25_000_000;
        if (name.equals("NETHERITE_BLOCK")) return 225_000_000;
        if (name.equals("NETHERITE_SCRAP")) return 5_000_000;
        if (name.startsWith("NETHERITE_")) return 100_000;

        // ARMOR
        if (name.endsWith("_HELMET")
                || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS")
                || name.endsWith("_BOOTS")) {

            if (name.startsWith("LEATHER_")) return 100;
            if (name.startsWith("CHAINMAIL_")) return 500;
            if (name.startsWith("IRON_")) return 1_500;
            if (name.startsWith("GOLDEN_")) return 2_000;
            if (name.startsWith("DIAMOND_")) return 50_000;

            if (name.equals("TURTLE_HELMET")) return 25_000;

            return 1_000;
        }

        if (name.equals("WOLF_ARMOR")) return 5_000;

        // DIAMONDS
        if (name.equals("DIAMOND")) return 10_000;
        if (name.equals("DIAMOND_BLOCK")) return 90_000;
        if (name.equals("DIAMOND_ORE")
                || name.equals("DEEPSLATE_DIAMOND_ORE")) return 15_000;

        // EMERALDS
        if (name.equals("EMERALD")) return 5_000;
        if (name.equals("EMERALD_BLOCK")) return 45_000;
        if (name.contains("EMERALD_ORE")) return 7_500;

        // IRON
        if (name.equals("IRON_INGOT")) return 2_500;
        if (name.equals("IRON_BLOCK")) return 22_500;
        if (name.equals("RAW_IRON")) return 2_000;

        // GOLD
        if (name.equals("GOLD_INGOT")) return 5_000;
        if (name.equals("GOLD_BLOCK")) return 45_000;
        if (name.equals("RAW_GOLD")) return 4_000;

        // COPPER
        if (name.equals("COPPER_INGOT")) return 500;
        if (name.equals("RAW_COPPER")) return 400;

        // NETHER
        if (name.equals("ANCIENT_DEBRIS")) return 100_000;
        if (name.equals("NETHER_STAR")) return 5_000_000;
        if (name.equals("WITHER_SKELETON_SKULL")) return 50_000;

        // ORES
        if (name.contains("DIAMOND_ORE")) return 15_000;
        if (name.contains("EMERALD_ORE")) return 7_500;
        if (name.contains("GOLD_ORE")) return 3_000;
        if (name.contains("IRON_ORE")) return 1_500;
        if (name.contains("COPPER_ORE")) return 500;
        if (name.contains("COAL_ORE")) return 300;
        if (name.contains("LAPIS_ORE")) return 500;
        if (name.contains("REDSTONE_ORE")) return 500;

        // VALUABLE ITEMS
        if (name.equals("ELYTRA")) return 400_000_000;
        if (name.equals("TOTEM_OF_UNDYING")) return 1_000;
        if (name.equals("ENCHANTED_GOLDEN_APPLE")) return 100;
        if (name.equals("GOLDEN_APPLE")) return 100;

        // SHOP STACKS: selling them must return less than their purchase cost.
        if (name.equals("ENDER_PEARL")) return 10;
        if (name.equals("COOKED_BEEF")) return 10;
        if (name.equals("FIREWORK_ROCKET")) return 10;

        // FARMING
        if (name.equals("BAMBOO")) return 70;
        if (name.equals("SUGAR_CANE")) return 55;
        if (name.equals("CACTUS")) return 60;
        if (name.equals("MELON_SLICE")) return 40;
        if (name.equals("PUMPKIN")) return 45;
        if (name.equals("WHEAT")) return 100;
        if (name.equals("CARROT")) return 15;
        if (name.equals("POTATO")) return 15;

        // WOOD
        if (name.endsWith("_LOG")
                || name.endsWith("_WOOD")
                || name.equals("BAMBOO_BLOCK")) return 20;

        if (name.endsWith("_LEAVES")) return 2;

        // MOB DROPS
        if (name.equals("BLAZE_ROD")) return 500;
        if (name.equals("GHAST_TEAR")) return 2_000;
        if (name.equals("SLIME_BALL")) return 100;
        if (name.equals("BONE")) return 30;
        if (name.equals("STRING")) return 30;
        if (name.equals("GUNPOWDER")) return 100;
        if (name.equals("ROTTEN_FLESH")) return 10;

        // TOOLS
        if (name.startsWith("DIAMOND_")) return 50_000;
        if (name.startsWith("IRON_")) return 2_500;
        if (name.startsWith("GOLDEN_")) return 2_000;
        if (name.startsWith("STONE_")) return 100;
        if (name.startsWith("WOODEN_")) return 50;

        // BASIC BLOCKS AND ITEMS
        if (name.equals("DIRT")
                || name.equals("GRASS_BLOCK")
                || name.equals("STONE")
                || name.equals("COBBLESTONE")
                || name.equals("SAND")
                || name.equals("GRAVEL")) return 10;

        // AUTOMATIC DEFAULT FOR ALL OTHER MATERIALS
        return material.isBlock() ? 10 : 25;
    }

    public static double getPrice(Material material) {
        return PRICES.getOrDefault(material, 0.0);
    }

    public static boolean canSell(Material material) {
        return PRICES.containsKey(material);
    }

    public static double getTotalPrice(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return 0;
        }

        return getPrice(item.getType()) * item.getAmount();
    }
}
