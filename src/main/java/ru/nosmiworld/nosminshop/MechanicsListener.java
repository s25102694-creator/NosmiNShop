package ru.nosmiworld.nosminshop;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class MechanicsListener implements Listener {

    private final JavaPlugin plugin;
    private final Set<Location> activeBulldozer = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, ItemStack> damagerSwords = new ConcurrentHashMap<>();
    private final Map<Location, Integer> chunkLoaders = new ConcurrentHashMap<>();
    private final Map<Location, TextDisplay> loaderHolos = new ConcurrentHashMap<>();
    private static final String DAMAGER_TITLE = "§8» §c§lМеню Дамагера";

    public MechanicsListener(JavaPlugin plugin) {
        this.plugin = plugin;
        startDamagerTask();
    }

    // --- 1. КИРКИ КАРАТЕЛЯ (3x3) И ГЕРАКЛА (5x5) С ЗАЩИТОЙ ПРИВАТОВ WORLDGUARD ---
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMine(BlockBreakEvent e) {
        Block center = e.getBlock();
        if (activeBulldozer.contains(center.getLocation())) return;

        Player p = e.getPlayer();
        ItemStack tool = p.getInventory().getItemInMainHand();
        if (!tool.hasItemMeta()) return;

        String pickType = tool.getItemMeta().getPersistentDataContainer().get(ShopItems.PICK_KEY, PersistentDataType.STRING);
        if (pickType == null) return;

        // Магнит + Автоплавка для центрального блока
        e.setDropItems(false);
        giveSmeltedAndMagnet(p, center, tool);

        int radius = pickType.equals("heracles") ? 2 : 1; // 1 -> 3x3, 2 -> 5x5
        BlockFace face = getTargetFace(p);

        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (a == 0 && b == 0) continue;
                Block rel = getRelativeByFace(center, face, a, b);
                Material t = rel.getType();
                if (t == Material.AIR || t == Material.CAVE_AIR || t == Material.VOID_AIR
                        || t == Material.BEDROCK || t == Material.BARRIER
                        || t == Material.WATER || t == Material.LAVA
                        || t == Material.END_PORTAL || t == Material.END_PORTAL_FRAME || t == Material.NETHER_PORTAL) {
                    continue;
                }

                Location relLoc = rel.getLocation();
                activeBulldozer.add(relLoc);
                try {
                    // Вызываем BlockBreakEvent, чтобы WorldGuard заблокировал ломание в чужом РГ
                    BlockBreakEvent subEvent = new BlockBreakEvent(rel, p);
                    subEvent.setDropItems(false);
                    Bukkit.getPluginManager().callEvent(subEvent);
                    if (subEvent.isCancelled()) {
                        continue;
                    }

                    giveSmeltedAndMagnet(p, rel, tool);
                    rel.setType(Material.AIR);
                } finally {
                    activeBulldozer.remove(relLoc);
                }
            }
        }
    }

    private void giveSmeltedAndMagnet(Player p, Block block, ItemStack tool) {
        Collection<ItemStack> drops = block.getDrops(tool, p);
        for (ItemStack drop : drops) {
            Material smelted = switch (drop.getType()) {
                case RAW_IRON, IRON_ORE, DEEPSLATE_IRON_ORE -> Material.IRON_INGOT;
                case RAW_GOLD, GOLD_ORE, DEEPSLATE_GOLD_ORE -> Material.GOLD_INGOT;
                case RAW_COPPER, COPPER_ORE, DEEPSLATE_COPPER_ORE -> Material.COPPER_INGOT;
                case ANCIENT_DEBRIS -> Material.NETHERITE_SCRAP;
                default -> drop.getType();
            };
            ItemStack result = new ItemStack(smelted, drop.getAmount());
            Map<Integer, ItemStack> left = p.getInventory().addItem(result);
            for (ItemStack rem : left.values()) {
                block.getWorld().dropItemNaturally(block.getLocation(), rem);
            }
        }
    }

    private BlockFace getTargetFace(Player p) {
        float pitch = p.getLocation().getPitch();
        if (pitch < -45.0f) return BlockFace.UP;   // Смотрит вверх -> копает потолок (горизонтально)
        if (pitch > 45.0f) return BlockFace.DOWN;  // Смотрит вниз -> копает пол (горизонтально)
        return p.getFacing();                      // Смотрит прямо -> копает стену (вертикально)
    }

    private Block getRelativeByFace(Block center, BlockFace face, int a, int b) {
        if (face == BlockFace.UP || face == BlockFace.DOWN) {
            return center.getRelative(a, 0, b);
        } else if (face == BlockFace.NORTH || face == BlockFace.SOUTH) {
            return center.getRelative(a, b, 0);
        } else {
            return center.getRelative(0, b, a);
        }
    }
