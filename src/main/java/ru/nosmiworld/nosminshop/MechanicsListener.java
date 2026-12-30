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
import org.bukkit.inventory.meta.BundleMeta;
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

    // Установленные блоки Дамагера: локация -> меч внутри
    private final Map<Location, ItemStack> placedDamagers = new ConcurrentHashMap<>();
    private final Map<Location, TextDisplay> damagerHolos = new ConcurrentHashMap<>();
    private final Map<UUID, Location> editingDamager = new ConcurrentHashMap<>();

    private final Map<Location, Integer> chunkLoaders = new ConcurrentHashMap<>();
    private final Map<Location, TextDisplay> loaderHolos = new ConcurrentHashMap<>();

    private static final String DAMAGER_TITLE = "§8» §c§lДамагер §7(Положите меч)";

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
        if (pitch < -45.0f) return BlockFace.UP;
        if (pitch > 45.0f) return BlockFace.DOWN;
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

    // --- 2. ПЛАСТ, ДЕЗОР И БОЖЬЯ АУРА ---
    @EventHandler
    public void onSpecialUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        ItemStack item = e.getItem();
        if (item == null || !item.hasItemMeta()) return;

        String specId = item.getItemMeta().getPersistentDataContainer().get(ShopItems.SPECIAL_KEY, PersistentDataType.STRING);
        if (specId == null) return;

        if (specId.equals("god_aura")) {
            e.setCancelled(true);
            item.setAmount(item.getAmount() - 1);

            // Снимаем ВСЕ активные эффекты с игрока
            for (PotionEffect active : new ArrayList<>(p.getActivePotionEffects())) {
                p.removePotionEffect(active.getType());
            }

            // Выдаём Силу II (1), Скорость II (1) и Огнестойкость (0) на 2 минуты (2400 тиков)
            p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 2400, 1));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 2400, 1));
            p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 2400, 0));

            p.getWorld().playSound(p.getLocation(), Sound.ITEM_TOTEM_USE, 0.8f, 1.3f);
            p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, p.getLocation().add(0, 1, 0), 40, 0.6, 0.8, 0.6, 0.2);
            p.sendMessage(ShopItems.color("&#FFD700&l[Божья аура] &fВсе эффекты сняты! Получены &#FF5555Сила II&f, &#55FFFFСкорость II &fи &#FFAA00Огнестойкость &fна 2 мин."));
            return;
        }

        if (specId.equals("plast")) {
            e.setCancelled(true);
            long now = System.currentTimeMillis();
            long cd = cooldowns.getOrDefault(p.getUniqueId(), 0L);
            if (now < cd) {
                p.sendMessage(ShopItems.color("&cПодождите ещё &e" + ((cd - now) / 1000 + 1) + " сек."));
                return;
            }
            cooldowns.put(p.getUniqueId(), now + 15000L);
            item.setAmount(item.getAmount() - 1);

            Location base = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(2));
            List<Block> placed = new ArrayList<>();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = 0; dy <= 2; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (Math.abs(dx) < 2 && Math.abs(dz) < 2 && dy > 0) continue;
                        Block b = base.getBlock().getRelative(dx, dy, dz);
                        if (b.getType() == Material.AIR) {
                            b.setType((dx + dz) % 2 == 0 ? Material.OBSIDIAN : Material.COBBLESTONE);
                            placed.add(b);
                        }
                    }
                }
            }
            p.getWorld().playSound(base, Sound.BLOCK_ANVIL_PLACE, 1f, 1f);
            new BukkitRunnable() {
                @Override
                public void run() {
                    for (Block b : placed) {
                        if (b.getType() == Material.OBSIDIAN || b.getType() == Material.COBBLESTONE) {
                            b.setType(Material.AIR);
                        }
                    }
                }
            }.runTaskLater(plugin, 300L);
        } else if (specId.equals("desor")) {
            e.setCancelled(true);
            long now = System.currentTimeMillis();
            long cd = cooldowns.getOrDefault(p.getUniqueId(), 0L);
            if (now < cd) {
                p.sendMessage(ShopItems.color("&cПодождите ещё &e" + ((cd - now) / 1000 + 1) + " сек."));
                return;
}
cooldowns.put(p.getUniqueId(), now + 20000L);
item.setAmount(item.getAmount() - 1);
p.getWorld().playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.8f, 1.5f);
p.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, p.getLocation(), 1);
for (Entity ent : p.getNearbyEntities(8, 8, 8)) {
if (ent instanceof Player target && !target.equals(p)) {
Location tLoc = target.getLocation();
tLoc.setYaw(tLoc.getYaw() + 180f);
target.teleport(tLoc);
target.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 160, 1));
target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 80, 0));
target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 1));
target.sendMessage(ShopItems.color("&#AA00FF[Дезор] &fВас дезориентировал игрок &#FFD700" + p.getName() + "&f!"));
}
}
}
}
// --- 3. СНЕЖОК ЗАМОРОЗКИ ---
@EventHandler
public void onSnowballThrow(ProjectileLaunchEvent e) {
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
String specId = sb.getPersistentDataContainer().get(ShopItems.SPECIAL_KEY, PersistentDataType.STRING);
if (!"freeze_snowball".equals(specId)) return;
if (!(e.getHitEntity() instanceof LivingEntity target)) return;
target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 3));
target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 1));
target.setFreezeTicks(200);
target.getWorld().spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0, 1, 0), 30, 0.5, 0.8, 0.5, 0.05);
target.getWorld().playSound(target.getLocation(), Sound.BLOCK_GLASS_BREAK, 1f, 0.7f);
}    // --- 4. ДАМАГЕР (УСТАНОВКА НА ЗЕМЛЮ, АТАКА ТОЛЬКО МОБОВ В 2.5 БЛОКАХ С ЧАРАМИ МЕЧА) ---
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamagerPlace(BlockPlaceEvent e) {
        ItemStack item = e.getItemInHand();
        if (!item.hasItemMeta()) return;
        String specId = item.getItemMeta().getPersistentDataContainer().get(ShopItems.SPECIAL_KEY, PersistentDataType.STRING);
        if (!"damager".equals(specId)) return;

        Location loc = e.getBlockPlaced().getLocation();
        placedDamagers.put(loc, new ItemStack(Material.AIR));

        Location holoLoc = loc.clone().add(0.5, 1.35, 0.5);
        TextDisplay td = (TextDisplay) loc.getWorld().spawnEntity(holoLoc, EntityType.TEXT_DISPLAY);
        td.setBillboard(Display.Billboard.CENTER);
        td.setShadowed(true);
        td.setText(ShopItems.color("&#FF3333&lДамагер &7[2.5м]\n&7ПКМ — положить меч\n&cОружие: &7отсутствует"));
        damagerHolos.put(loc, td);

        e.getPlayer().sendMessage(ShopItems.color("&#55FF55✔ Дамагер установлен! Нажмите по нему ПКМ, чтобы положить меч."));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamagerOpen(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block clicked = e.getClickedBlock();
        if (clicked == null) return;

        Location loc = clicked.getLocation();
        if (!placedDamagers.containsKey(loc)) return;

        e.setCancelled(true);
        Player p = e.getPlayer();
        editingDamager.put(p.getUniqueId(), loc);

        Inventory inv = Bukkit.createInventory(null, 9, DAMAGER_TITLE);
        ItemStack glass = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta gm = glass.getItemMeta();
        if (gm != null) {
            gm.setDisplayName(" ");
            glass.setItemMeta(gm);
        }
        for (int i = 0; i < 9; i++) inv.setItem(i, glass);

        ItemStack savedSword = placedDamagers.get(loc);
        inv.setItem(4, savedSword != null ? savedSword.clone() : new ItemStack(Material.AIR));
        p.openInventory(inv);
        p.playSound(loc, Sound.BLOCK_IRON_TRAPDOOR_OPEN, 0.8f, 1.2f);
    }

    @EventHandler
    public void onDamagerInvClick(InventoryClickEvent e) {
        if (!e.getView().getTitle().equals(DAMAGER_TITLE)) return;
        if (e.getRawSlot() < 9 && e.getRawSlot() != 4) {
            e.setCancelled(true);
            return;
        }
        // Запрещаем класть в слот 4 что-либо, кроме меча
        if (e.getRawSlot() == 4) {
            ItemStack cursor = e.getCursor();
            if (cursor != null && cursor.getType() != Material.AIR && !isSword(cursor.getType())) {
                e.setCancelled(true);
                if (e.getWhoClicked() instanceof Player p) {
                    p.sendMessage(ShopItems.color("&cВ Дамагер можно положить только меч!"));
                }
            }
        }
    }

    @EventHandler
    public void onDamagerInvClose(InventoryCloseEvent e) {
        if (!e.getView().getTitle().equals(DAMAGER_TITLE)) return;
        if (!(e.getPlayer() instanceof Player p)) return;

        Location loc = editingDamager.remove(p.getUniqueId());
        if (loc == null || !placedDamagers.containsKey(loc)) return;

        ItemStack inSlot = e.getInventory().getItem(4);
        TextDisplay td = damagerHolos.get(loc);

        if (inSlot != null && inSlot.getType() != Material.AIR && isSword(inSlot.getType())) {
            placedDamagers.put(loc, inSlot.clone());
            String swordName = inSlot.hasItemMeta() && inSlot.getItemMeta().hasDisplayName()
                    ? inSlot.getItemMeta().getDisplayName()
                    : "§f" + inSlot.getType().name();
            if (td != null && !td.isDead()) {
                td.setText(ShopItems.color("&#FF3333&lДамагер &7[2.5м]\n&#55FF55● Активен (бьёт мобов)\n&7Меч: " + swordName));
            }
            p.sendMessage(ShopItems.color("&#55FF55✔ Меч загружен в Дамагер!"));
        } else {
            if (inSlot != null && inSlot.getType() != Material.AIR) {
                p.getInventory().addItem(inSlot).values().forEach(rem -> p.getWorld().dropItemNaturally(p.getLocation(), rem));
            }
            placedDamagers.put(loc, new ItemStack(Material.AIR));
            if (td != null && !td.isDead()) {
                td.setText(ShopItems.color("&#FF3333&lДамагер &7[2.5м]\n&7ПКМ — положить меч\n&cОружие: &7отсутствует"));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamagerBreak(BlockBreakEvent e) {
        Location loc = e.getBlock().getLocation();
        if (!placedDamagers.containsKey(loc)) return;

        e.setDropItems(false);
        ItemStack sword = placedDamagers.remove(loc);
        TextDisplay td = damagerHolos.remove(loc);
        if (td != null) td.remove();

        World w = loc.getWorld();
        if (w != null) {
            w.dropItemNaturally(loc, ShopItems.specialItem("damager", 1));
            if (sword != null && sword.getType() != Material.AIR) {
                w.dropItemNaturally(loc, sword);
            }
        }
        e.getPlayer().sendMessage(ShopItems.color("&c✖ Дамагер снят, меч и блок возвращены."));
    }

    private boolean isSword(Material mat) {
        return mat == Material.WOODEN_SWORD || mat == Material.STONE_SWORD
                || mat == Material.IRON_SWORD || mat == Material.GOLDEN_SWORD
                || mat == Material.DIAMOND_SWORD || mat == Material.NETHERITE_SWORD;
    }

    private double calculateSwordDamage(ItemStack sword, LivingEntity target) {
        double base = switch (sword.getType()) {
            case NETHERITE_SWORD -> 8.0;
            case DIAMOND_SWORD -> 7.0;
            case IRON_SWORD -> 6.0;
            case STONE_SWORD -> 5.0;
            default -> 4.0;
        };

        // Учёт чара Острота (Sharpness)
        int sharp = sword.getEnchantmentLevel(Enchantment.SHARPNESS);
        if (sharp > 0) {
            base += 0.5 * sharp + 0.5;
        }

        // Учёт чара Небесная кара (Smite) против нежити
        int smite = sword.getEnchantmentLevel(Enchantment.SMITE);
        if (smite > 0 && target.getCategory() == EntityCategory.UNDEAD) {
            base += 2.5 * smite;
        }

        // Учёт чара Бич членистоногих (Bane of Arthropods) против насекомых
        int boa = sword.getEnchantmentLevel(Enchantment.BANE_OF_ARTHROPODS);
        if (boa > 0 && target.getCategory() == EntityCategory.ARTHROPOD) {
            base += 2.5 * boa;
        }

        return base;
    }

    private void startDamagerTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Map.Entry<Location, ItemStack> entry : placedDamagers.entrySet()) {
                    Location loc = entry.getKey();
                    ItemStack sword = entry.getValue();
                    if (sword == null || sword.getType() == Material.AIR || !isSword(sword.getType())) continue;

                    World w = loc.getWorld();
                    if (w == null || !w.isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) continue;

                    Location center = loc.clone().add(0.5, 0.5, 0.5);
                    // Бьёт ТОЛЬКО мобов (Mob) в радиусе 2.5 блоков, игроков и стойки не трогает
                    for (Entity ent : w.getNearbyEntities(center, 2.5, 2.5, 2.5)) {
                        if (ent instanceof Mob mob && !mob.isDead()) {
                            double dmg = calculateSwordDamage(sword, mob);

                            // Заговор огня (Fire Aspect)
                            int fire = sword.getEnchantmentLevel(Enchantment.FIRE_ASPECT);
                            if (fire > 0) {
                                mob.setFireTicks(fire * 80);
                            }

                            // Отдача (Knockback)
                            int kb = sword.getEnchantmentLevel(Enchantment.KNOCKBACK);
                            if (kb > 0) {
                                Vector push = mob.getLocation().toVector().subtract(center.toVector());
                                if (push.lengthSquared() > 0.001) {
                                    mob.setVelocity(push.normalize().multiply(0.4 * kb).setY(0.25));
                                }
                            }

                            mob.damage(dmg);
                            w.spawnParticle(Particle.SWEEP_ATTACK, mob.getLocation().add(0, 1.0, 0), 1);
                            w.playSound(center, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.5f, 1.3f);
                            break; // 1 удар за тик (раз в 0.75 сек)
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 15L, 15L);
    }

    // --- 5. ПРОГРУЗЧИКИ ЧАНКОВ (1x1, 2x2, 3x3) ---
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLoaderPlace(BlockPlaceEvent e) {
        ItemStack item = e.getItemInHand();
        if (!item.hasItemMeta()) return;
        String specId = item.getItemMeta().getPersistentDataContainer().get(ShopItems.SPECIAL_KEY, PersistentDataType.STRING);
        if (specId == null || !specId.startsWith("loader_")) return;

        int radius = switch (specId) {
            case "loader_2x2" -> 1;
            case "loader_3x3" -> 2;
            default -> 0;
        };

        Location loc = e.getBlockPlaced().getLocation();
        chunkLoaders.put(loc, radius);
        setChunksForced(loc, radius, true);

        Location holoLoc = loc.clone().add(0.5, 1.4, 0.5);
        TextDisplay td = (TextDisplay) loc.getWorld().spawnEntity(holoLoc, EntityType.TEXT_DISPLAY);
        td.setBillboard(Display.Billboard.CENTER);
        td.setShadowed(true);
        String size = specId.replace("loader_", "");
td.setText(ShopItems.color("&#55FF55&lПрогрузчик чанков\n&7Радиус: &#FFD700" + size + " чанка\n&#55FF55● Активен"));
loaderHolos.put(loc, td);
e.getPlayer().sendMessage(ShopItems.color("&#55FF55✔ Прогрузчик чанков [" + size + "] установлен и активирован!"));
}
@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
public void onLoaderBreak(BlockBreakEvent e) {
Location loc = e.getBlock().getLocation();
Integer radius = chunkLoaders.remove(loc);
if (radius == null) return;
setChunksForced(loc, radius, false);
TextDisplay td = loaderHolos.remove(loc);
if (td != null) td.remove();
e.getPlayer().sendMessage(ShopItems.color("&c✖ Прогрузчик чанков деактивирован и снят."));
}
private void setChunksForced(Location loc, int radius, boolean forced) {
World w = loc.getWorld();
if (w == null) return;
int cx = loc.getBlockX() >> 4;
int cz = loc.getBlockZ() >> 4;
for (int dx = -radius; dx <= radius; dx++) {
for (int dz = -radius; dz <= radius; dz++) {
w.setChunkForceLoaded(cx + dx, cz + dz, forced);
}
}
}
// --- 6. УНИКАЛЬНЫЕ КНИГИ (НЕРУШИМОСТЬ, ЛЕТИ I / II) ---
@EventHandler
public void onAnvilPrepare(PrepareAnvilEvent e) {
AnvilInventory inv = e.getInventory();
ItemStack first = inv.getItem(0);
ItemStack second = inv.getItem(1);
if (first == null || second == null || !second.hasItemMeta()) return;
ItemMeta secMeta = second.getItemMeta();
boolean isUnb = secMeta.getPersistentDataContainer().has(ShopItems.ENCHANT_UNBREAKABLE_KEY, PersistentDataType.BYTE);
Integer flyLvl = secMeta.getPersistentDataContainer().get(ShopItems.ENCHANT_FLY_KEY, PersistentDataType.INTEGER);
if (!isUnb && flyLvl == null) return;
ItemStack result = first.clone();
ItemMeta meta = result.getItemMeta();
if (meta == null) return;
List lore = meta.hasLore() && meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
if (isUnb) {
meta.setUnbreakable(true);
lore.add(ShopItems.color("&#55FFFF✦ Нерушимость"));
}
if (flyLvl != null) {
meta.getPersistentDataContainer().set(ShopItems.ENCHANT_FLY_KEY, PersistentDataType.INTEGER, flyLvl);
lore.add(ShopItems.color("&#55FFFF✦ Лети " + (flyLvl == 1 ? "I" : "II")));
}
meta.setLore(lore);
result.setItemMeta(meta);
e.setResult(result);
inv.setRepairCost(15);
}
@EventHandler
public void onFlyEnchantHit(EntityDamageByEntityEvent e) {
if (!(e.getDamager() instanceof Player attacker)) return;
if (!(e.getEntity() instanceof LivingEntity victim)) return;
ItemStack weapon = attacker.getInventory().getItemInMainHand();
if (!weapon.hasItemMeta()) return;
Integer flyLvl = weapon.getItemMeta().getPersistentDataContainer().get(ShopItems.ENCHANT_FLY_KEY, PersistentDataType.INTEGER);
if (flyLvl == null) return;
int chance = flyLvl == 1 ? 15 : 20;
if (ThreadLocalRandom.current().nextInt(100) < chance) {
victim.setVelocity(new Vector(0, 1.45, 0));
victim.getWorld().playSound(victim.getLocation(), Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1f, 1.2f);
new BukkitRunnable() {
@Override
public void run() {
if (!victim.isDead()) {
victim.setVelocity(new Vector(0, -1.8, 0));
}
}
}.runTaskLater(plugin, 35L);
}
}
@EventHandler
public void onItemDamage(PlayerItemDamageEvent e) {
ItemStack item = e.getItem();
if (item.hasItemMeta() && item.getItemMeta().isUnbreakable()) {
e.setCancelled(true);
}
}
// --- 7. БЕЗДОННЫЙ МЕШОК ---
@EventHandler
public void onBundleClick(InventoryClickEvent e) {
if (e.getInventory().getType() != InventoryType.CRAFTING) return;
ItemStack current = e.getCurrentItem();
if (current != null && current.hasItemMeta()
&& current.getItemMeta().getPersistentDataContainer().has(ShopItems.CUSTOM_BUNDLE_KEY, PersistentDataType.STRING)) {
if (current.getItemMeta() instanceof BundleMeta) {
// Стандартная механика мешка 1.21.4 работает автоматически
}
}
}
}
