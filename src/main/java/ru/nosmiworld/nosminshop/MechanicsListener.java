package ru.nosmiworld.nosminshop;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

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

    // --- 1. КИРКИ КАРАТЕЛЯ (3x3) И ГЕРАКЛА (5x5) ---
    @EventHandler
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
                if (t == Material.AIR || t == Material.BEDROCK || t == Material.BARRIER || t == Material.WATER || t == Material.LAVA) continue;

                activeBulldozer.add(rel.getLocation());
                giveSmeltedAndMagnet(p, rel, tool);
                rel.setType(Material.AIR);
                activeBulldozer.remove(rel.getLocation());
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
        if (pitch < -55) return BlockFace.UP;
        if (pitch > 55) return BlockFace.DOWN;
        return p.getFacing();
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

    // --- 2. ПКМ: ПИНГЕР КИРКИ ГЕРАКЛА, ПЛАСТ, ДЕЗОР, ДАМАГЕР ---
    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        ItemStack item = e.getItem();
        if (item == null || !item.hasItemMeta()) return;

        // Мгновенное ломание паутины Киркой Геракла
        String pickType = item.getItemMeta().getPersistentDataContainer().get(ShopItems.PICK_KEY, PersistentDataType.STRING);
        if ("heracles".equals(pickType)) {
            if (e.getAction() == Action.LEFT_CLICK_BLOCK && e.getClickedBlock() != null && e.getClickedBlock().getType() == Material.COBWEB) {
                e.getClickedBlock().setType(Material.AIR);
                p.getInventory().addItem(new ItemStack(Material.STRING));
                return;
            }
            if (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) {
                if (checkCd(p, "pinger", 10)) {
                    int found = 0;
                    Location loc = p.getLocation();
                    for (int x = -12; x <= 12; x++) {
                        for (int y = -12; y <= 12; y++) {
                            for (int z = -12; z <= 12; z++) {
                                Block b = loc.getBlock().getRelative(x, y, z);
                                if (b.getType().name().endsWith("_ORE") || b.getType() == Material.ANCIENT_DEBRIS) {
                                    found++;
                                    p.spawnParticle(Particle.HAPPY_VILLAGER, b.getLocation().add(0.5, 0.5, 0.5), 3);
                                }
                            }
                        }
                    }
                    p.playSound(loc, Sound.BLOCK_NOTE_BLOCK_BELL, 1f, 1.5f);
                    p.sendMessage(ShopItems.color("&#FFD700[Пингер] &fНайдено руд в радиусе 12 бл.: &#55FF55" + found + " шт."));
                }
                return;
            }
        }

        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        String specId = item.getItemMeta().getPersistentDataContainer().get(ShopItems.SPECIAL_KEY, PersistentDataType.STRING);
        if (specId == null) return;

        if (specId.equals("plast")) {
            e.setCancelled(true);
            if (!checkCd(p, "plast", 15)) return;
            item.setAmount(item.getAmount() - 1);

            Location base = p.getLocation().getBlock().getRelative(BlockFace.DOWN).getLocation();
            List<Block> placed = new ArrayList<>();
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    Block b = base.getBlock().getRelative(x, 0, z);
                    if (b.getType() == Material.AIR || b.getType() == Material.WATER || b.getType() == Material.LAVA) {
                        b.setType((Math.abs(x) == 2 || Math.abs(z) == 2) ? Material.OBSIDIAN : Material.COBBLESTONE);
                        placed.add(b);
                    }
                }
            }
            p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.8f, 1.2f);
            p.sendMessage(ShopItems.color("&#FF6A00[Пласт] &fПлатформа создана на 15 секунд!"));

            new BukkitRunnable() {
                @Override
                public void run() {
                    for (Block b : placed) {
                        if (b.getType() == Material.OBSIDIAN || b.getType() == Material.COBBLESTONE) {
                            b.setType(Material.AIR);
                        }
                    }
                }
            }.runTaskLater(plugin, 15 * 20L);
        } else if (specId.equals("desor")) {
            e.setCancelled(true);
            if (!checkCd(p, "desor", 20)) return;
            item.setAmount(item.getAmount() - 1);

            p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_SCREAM, 1f, 0.7f);
            p.getWorld().spawnParticle(Particle.WITCH, p.getLocation().add(0, 1, 0), 40, 2, 1, 2, 0.1);
            int affected = 0;
            for (Entity ent : p.getNearbyEntities(8, 8, 8)) {
                if (ent instanceof Player target && !target.equals(p)) {
                    Location tl = target.getLocation();
                    tl.setYaw(tl.getYaw() + 180f);
                    target.teleport(tl);
                    target.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 8 * 20, 1));
                    target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 5 * 20, 0));
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 6 * 20, 1));
                    target.sendMessage(ShopItems.color("&#AA00FF[Дезор] &fВас дезориентировал игрок &e" + p.getName() + "&f!"));
                    affected++;
                }
            }
            p.sendMessage(ShopItems.color("&#AA00FF[Дезор] &fЗадето врагов: &e" + affected));
        } else if (specId.equals("damager")) {
            e.setCancelled(true);
            openDamagerMenu(p);
        }
    }
    // --- 3. СНЕЖОК ЗАМОРОЗКИ ---
    @EventHandler
    public void onSnowballLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity() instanceof Snowball sb)) return;
        if (!(sb.getShooter() instanceof Player p)) return;
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (!hand.hasItemMeta()) return;
        String specId = hand.getItemMeta().getPersistentDataContainer().get(ShopItems.SPECIAL_KEY, PersistentDataType.STRING);
        if ("freeze_snowball".equals(specId)) {
            sb.getPersistentDataContainer().set(ShopItems.SPECIAL_KEY, PersistentDataType.STRING, "freeze_snowball");
        }
    }

    @EventHandler
    public void onSnowballHit(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof Snowball sb)) return;
        if (!sb.getPersistentDataContainer().has(ShopItems.SPECIAL_KEY, PersistentDataType.STRING)) return;

        if (e.getHitEntity() instanceof LivingEntity target) {
            target.setFreezeTicks(140);
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 5 * 20, 4));
            target.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 5 * 20, 2));
            target.getWorld().playSound(target.getLocation(), Sound.BLOCK_GLASS_BREAK, 1f, 0.8f);
            target.getWorld().spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0, 1, 0), 30, 0.5, 0.8, 0.5, 0.05);

            // Временная ледяная сфера вокруг ног на 4 секунды
            List<Block> iceBlocks = new ArrayList<>();
            Block base = target.getLocation().getBlock();
            for (int x = -1; x <= 1; x++) {
                for (int y = 0; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x == 0 && z == 0) continue;
                        Block b = base.getRelative(x, y, z);
                        if (b.getType() == Material.AIR) {
                            b.setType(Material.PACKED_ICE);
                            iceBlocks.add(b);
                        }
                    }
                }
            }
            new BukkitRunnable() {
                @Override
                public void run() {
                    for (Block b : iceBlocks) {
                        if (b.getType() == Material.PACKED_ICE) b.setType(Material.AIR);
                    }
                }
            }.runTaskLater(plugin, 4 * 20L);
        }
    }

    // --- 4. ДАМАГЕР (GUI-меню + считывание чар меча + авто-атака) ---
    private void openDamagerMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, DAMAGER_TITLE);
        ItemStack pane = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        ItemMeta pm = pane.getItemMeta();
        if (pm != null) {
            pm.setDisplayName(ShopItems.color("&cПоложите меч в центр ➡"));
            pane.setItemMeta(pm);
        }
        for (int i = 0; i < 27; i++) {
            if (i != 13) inv.setItem(i, pane);
        }
        ItemStack saved = damagerSwords.get(p.getUniqueId());
        if (saved != null) inv.setItem(13, saved.clone());
        p.openInventory(inv);
    }

    @EventHandler
    public void onDamagerClick(InventoryClickEvent e) {
        if (!e.getView().getTitle().equals(DAMAGER_TITLE)) return;
        if (e.getClickedInventory() == e.getView().getTopInventory() && e.getSlot() != 13) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onDamagerClose(InventoryCloseEvent e) {
        if (!e.getView().getTitle().equals(DAMAGER_TITLE)) return;
        Player p = (Player) e.getPlayer();
        ItemStack inSlot = e.getInventory().getItem(13);
        if (inSlot == null || inSlot.getType() == Material.AIR) {
            damagerSwords.remove(p.getUniqueId());
            p.sendMessage(ShopItems.color("&#FF5555[Дамагер] &fМеч извлечён, Дамагер остановлен."));
            return;
        }
        if (!inSlot.getType().name().endsWith("_SWORD")) {
            p.getInventory().addItem(inSlot);
            p.sendMessage(ShopItems.color("&cВ Дамагер можно положить только меч!"));
            return;
        }
        damagerSwords.put(p.getUniqueId(), inSlot.clone());
        int sharp = inSlot.getEnchantmentLevel(Enchantment.SHARPNESS);
        int fire = inSlot.getEnchantmentLevel(Enchantment.FIRE_ASPECT);
        p.sendMessage(ShopItems.color("&#55FF55[Дамагер] &fАктивирован! Считаны чары: &cОстрота " + sharp + "&f, &6Огонь " + fire));
    }

    private void startDamagerTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Map.Entry<UUID, ItemStack> entry : damagerSwords.entrySet()) {
                    Player p = Bukkit.getPlayer(entry.getKey());
                    if (p == null || !p.isOnline()) continue;

                    // Работает, пока Дамагер лежит в инвентаре игрока
                    boolean hasDamager = false;
                    for (ItemStack it : p.getInventory().getContents()) {
                        if (it != null && it.hasItemMeta() && "damager".equals(it.getItemMeta().getPersistentDataContainer().get(ShopItems.SPECIAL_KEY, PersistentDataType.STRING))) {
                            hasDamager = true;
                            break;
                        }
                    }
                    if (!hasDamager) continue;

                    ItemStack sword = entry.getValue();
                    double baseDmg = switch (sword.getType()) {
                        case NETHERITE_SWORD -> 8.0;
                        case DIAMOND_SWORD -> 7.0;
                        case IRON_SWORD -> 6.0;
                        default -> 5.0;
                    };
                    int sharp = sword.getEnchantmentLevel(Enchantment.SHARPNESS);
                    int fire = sword.getEnchantmentLevel(Enchantment.FIRE_ASPECT);
                    double totalDmg = baseDmg + (sharp > 0 ? 0.5 * sharp + 0.5 : 0);

                    for (Entity ent : p.getNearbyEntities(4.5, 3.0, 4.5)) {
                        if (ent instanceof LivingEntity target && !target.equals(p) && !(target instanceof ArmorStand)) {
                            target.damage(totalDmg, p);
                            if (fire > 0) target.setFireTicks(fire * 80);
                            target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 8, 0.3, 0.3, 0.3, 0.1);
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 30L, 30L); // Удар каждые 1.5 секунды
    }

    // --- 5. ПРОГРУЗЧИКИ ЧАНКОВ (1x1, 2x2, 3x3) ---
    @EventHandler
    public void onLoaderPlace(BlockPlaceEvent e) {
        ItemStack item = e.getItemInHand();
        if (!item.hasItemMeta()) return;
        String specId = item.getItemMeta().getPersistentDataContainer().get(ShopItems.SPECIAL_KEY, PersistentDataType.STRING);
        if (specId == null || !specId.startsWith("loader_")) return;

        int size = Integer.parseInt(specId.substring(7, 8)); // 1, 2 или 3
        Block b = e.getBlockPlaced();
        setChunksLoaded(b.getLocation(), size, true);
        chunkLoaders.put(b.getLocation(), size);

        TextDisplay td = b.getWorld().spawn(b.getLocation().add(0.5, 1.4, 0.5), TextDisplay.class, d -> {
            d.setBillboard(Display.Billboard.CENTER);
            d.setText(ShopItems.color("&#55FF55&lПрогрузчик чанков [" + size + "x" + size + "]\n&7Владелец: &f" + e.getPlayer().getName()));
        });
        loaderHolos.put(b.getLocation(), td);
        e.getPlayer().sendMessage(ShopItems.color("&#55FF55✔ Прогрузчик чанков " + size + "x" + size + " установлен!"));
    }

    @EventHandler
    public void onLoaderBreak(BlockBreakEvent e) {
        Location loc = e.getBlock().getLocation();
        Integer size = chunkLoaders.remove(loc);
        if (size == null) return;

        e.setDropItems(false);
        setChunksLoaded(loc, size, false);
        TextDisplay td = loaderHolos.remove(loc);
        if (td != null && td.isValid()) td.remove();

        loc.getWorld().dropItemNaturally(loc, ShopItems.specialItem("loader_" + size + "x" + size, 1));
        e.getPlayer().sendMessage(ShopItems.color("&#FFB700Прогрузчик чанков " + size + "x" + size + " снят."));
    }

    private void setChunksLoaded(Location center, int size, boolean state) {
        Chunk base = center.getChunk();
        int minOffset = -(size / 2);
        int maxOffset = minOffset + size - 1;
        for (int dx = minOffset; dx <= maxOffset; dx++) {
            for (int dz = minOffset; dz <= maxOffset; dz++) {
                base.getWorld().getChunkAt(base.getX() + dx, base.getZ() + dz).setForceLoaded(state);
            }
        }
    }

    private boolean checkCd(Player p, String key, int sec) {
        long now = System.currentTimeMillis();
        long until = cooldowns.getOrDefault(p.getUniqueId(), 0L);
        if (now < until) {
            long left = (until - now) / 1000L + 1;
            p.sendMessage(ShopItems.color("&cПодождите ещё &f" + left + " сек. &cперед повторным использованием!"));
            return false;
        }
        cooldowns.put(p.getUniqueId(), now + sec * 1000L);
        return true;
    }
}
