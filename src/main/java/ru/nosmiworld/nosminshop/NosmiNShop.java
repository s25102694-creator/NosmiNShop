package ru.nosmiworld.nosminshop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.*;
import java.util.stream.Collectors;

public class NosmiNShop extends JavaPlugin implements Listener {

    private NamespacedKey shopActionKey;

    private static class MainHolder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }

    private record CatHolder(String catId) implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }

    public record ShopEntry(int slot, String id, ItemStack item, long price, String title) {}

    private final Map<String, List<ShopEntry>> categories = new LinkedHashMap<>();

    @Override
    public void onEnable() {
        shopActionKey = new NamespacedKey(this, "shop_action");
        initCatalog();
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getPluginManager().registerEvents(new MechanicsListener(this), this);
    }

    private void initCatalog() {
        // 1. ОРУЖИЕ
        categories.put("weapons", List.of(
                new ShopEntry(11, "neth_sword", ShopItems.netheriteSword(), 2500L, "&fНезеритовый меч"),
                new ShopEntry(13, "her_sword", ShopItems.heraclesSword(), 13000L, "&#FF8C00&lМеч Геракла"),
                new ShopEntry(15, "god_sword", ShopItems.godSword(), 35000L, "&#FF2A2A&lМеч Бога")
        ));

        // 2. БРОНЯ
        categories.put("armor", List.of(
                // Алмазный сет без чар (по 1к)
                new ShopEntry(1, "d_helm", new ItemStack(Material.DIAMOND_HELMET), 1000L, "&bАлмазный шлем"),
                new ShopEntry(10, "d_chest", new ItemStack(Material.DIAMOND_CHESTPLATE), 1000L, "&bАлмазный нагрудник"),
                new ShopEntry(19, "d_legs", new ItemStack(Material.DIAMOND_LEGGINGS), 1000L, "&bАлмазные поножи"),
                new ShopEntry(28, "d_boots", new ItemStack(Material.DIAMOND_BOOTS), 1000L, "&bАлмазные ботинки"),

                // Незеритовый сет без чар (по 3.5к)
                new ShopEntry(3, "n_helm", new ItemStack(Material.NETHERITE_HELMET), 3500L, "&7Незеритовый шлем"),
                new ShopEntry(12, "n_chest", new ItemStack(Material.NETHERITE_CHESTPLATE), 3500L, "&7Незеритовый нагрудник"),
                new ShopEntry(21, "n_legs", new ItemStack(Material.NETHERITE_LEGGINGS), 3500L, "&7Незеритовые поножи"),
                new ShopEntry(30, "n_boots", new ItemStack(Material.NETHERITE_BOOTS), 3500L, "&7Незеритовые ботинки"),

                // Незеритовый сет З4 (по 7.5к)
                new ShopEntry(5, "z4_helm", ShopItems.armorZ4(Material.NETHERITE_HELMET), 7500L, "&#FFD700Незеритовый шлем [З4]"),
                new ShopEntry(14, "z4_chest", ShopItems.armorZ4(Material.NETHERITE_CHESTPLATE), 7500L, "&#FFD700Незеритовый нагрудник [З4]"),
                new ShopEntry(23, "z4_legs", ShopItems.armorZ4(Material.NETHERITE_LEGGINGS), 7500L, "&#FFD700Незеритовые поножи [З4]"),
                new ShopEntry(32, "z4_boots", ShopItems.armorZ4(Material.NETHERITE_BOOTS), 7500L, "&#FFD700Незеритовые ботинки [З4]"),

                // Незеритовый сет З5 макс (по 13к)
                new ShopEntry(7, "z5_helm", ShopItems.armorZ5Max(Material.NETHERITE_HELMET), 13000L, "&#AA00FF&lНезеритовый шлем [З5]"),
                new ShopEntry(16, "z5_chest", ShopItems.armorZ5Max(Material.NETHERITE_CHESTPLATE), 13000L, "&#AA00FF&lНезеритовый нагрудник [З5]"),
                new ShopEntry(25, "z5_legs", ShopItems.armorZ5Max(Material.NETHERITE_LEGGINGS), 13000L, "&#AA00FF&lНезеритовые поножи [З5]"),
                new ShopEntry(34, "z5_boots", ShopItems.armorZ5Max(Material.NETHERITE_BOOTS), 13000L, "&#AA00FF&lНезеритовые ботинки [З5]")
        ));

        // 3. ИНСТРУМЕНТЫ
        categories.put("tools", List.of(
                new ShopEntry(10, "d_pick", new ItemStack(Material.DIAMOND_PICKAXE), 2500L, "&bАлмазная кирка"),
                new ShopEntry(12, "n_pick", new ItemStack(Material.NETHERITE_PICKAXE), 4500L, "&7Незеритовая кирка"),
                new ShopEntry(14, "pun_pick", ShopItems.punisherPickaxe(), 12000L, "&#FF5500&lКирка Карателя"),
                new ShopEntry(16, "her_pick", ShopItems.heraclesPickaxe(), 17300L, "&#FFD700&lКирка Геракла")
        ));

        // 4. ТАЛИСМАНЫ
        categories.put("talismans", List.of(
                new ShopEntry(10, "tal_ares", ShopItems.talismanAres(), 13000L, "&#FF3333&lТалисман Ареса"),
                new ShopEntry(12, "tal_her", ShopItems.talismanHeracles(), 10000L, "&#FF8800&lТалисман Геракла"),
                new ShopEntry(14, "tal_air", ShopItems.talismanAir(), 6700L, "&#55FFFF&lТалисман Воздуха"),
                new ShopEntry(16, "tal_life", ShopItems.talismanLife(), 8400L, "&#55FF55&lТалисман Жизни")
        ));

        // 5. ЗЕЛЬЯ (Взрывные)
        categories.put("potions", List.of(
                new ShopEntry(11, "pot_stink", ShopItems.potionStink(), 6000L, "&#55AA00&lЗелье Вонючки"),
                new ShopEntry(12, "pot_god", ShopItems.potionGodHelp(), 3700L, "&#FFD700&lЗелье Божьей помощи"),
                new ShopEntry(13, "pot_win", ShopItems.potionWinner(), 5000L, "&#55FFFF&lЗелье Победителя"),
                new ShopEntry(14, "pot_corr", ShopItems.potionCorruption(), 10000L, "&#4B0082&lЗелье Порчи"),
                new ShopEntry(15, "pot_kill", ShopItems.potionKiller(), 8000L, "&#CC0000&lЗелье Убийцы")
        ));

        // 6. СПЕЦ-ПРЕДМЕТЫ
        categories.put("special", List.of(
                new ShopEntry(11, "spec_plast", ShopItems.specialItem("plast", 16), 6000L, "&#FF6A00&lПласт (16 шт.)"),
                new ShopEntry(13, "spec_desor", ShopItems.specialItem("desor", 8), 6000L, "&#AA00FF&lДезориентация (8 шт.)"),
                new ShopEntry(15, "spec_snow", ShopItems.specialItem("freeze_snowball", 16), 8000L, "&#55FFFF&lСнежок заморозки (16 шт.)")
        ));

        // 7. СПАВНЕРА И ЯЙЦА
        categories.put("spawners", List.of(
                new ShopEntry(11, "sp_1", ShopItems.spawnerItem(1), 8000L, "&eСпавнер (1 шт.)"),
                new ShopEntry(13, "sp_8", ShopItems.spawnerItem(8), 62000L, "&6Спавнер (8 шт.)"),
                new ShopEntry(15, "sp_16", ShopItems.spawnerItem(16), 120000L, "&#FF5500&lСпавнер (16 шт.)"),

                new ShopEntry(20, "egg_zombie", ShopItems.eggItem(Material.ZOMBIE_SPAWN_EGG), 4000L, "&2Яйцо Зомби"),
                new ShopEntry(21, "egg_skel", ShopItems.eggItem(Material.SKELETON_SPAWN_EGG), 5000L, "&7Яйцо Скелета"),
                new ShopEntry(22, "egg_spider", ShopItems.eggItem(Material.SPIDER_SPAWN_EGG), 8000L, "&8Яйцо Паука"),
                new ShopEntry(23, "egg_shulker", ShopItems.eggItem(Material.SHULKER_SPAWN_EGG), 12000L, "&dЯйцо Шалкера"),
                new ShopEntry(24, "egg_creeper", ShopItems.eggItem(Material.CREEPER_SPAWN_EGG), 35000L, "&a&lЯйцо Крипера")
        ));

        // 8. КАСТОМ-ПРЕДМЕТЫ
        categories.put("custom", List.of(
                new ShopEntry(10, "cust_damager", ShopItems.specialItem("damager", 1), 15000L, "&#FF3333&lДамагер"),
                new ShopEntry(12, "cust_l1", ShopItems.specialItem("loader_1x1", 1), 10000L, "&#55FF55&lПрогрузчик чанков [1x1]"),
                new ShopEntry(14, "cust_l2", ShopItems.specialItem("loader_2x2", 1), 15000L, "&#55FF55&lПрогрузчик чанков [2x2]"),
                new ShopEntry(16, "cust_l3", ShopItems.specialItem("loader_3x3", 1), 20000L, "&#55FF55&lПрогрузчик чанков [3x3]")
        ));
    }
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Только для игроков!");
            return true;
        }
        openMainMenu(p);
        return true;
    }

    private void openMainMenu(Player p) {
        Inventory inv = Bukkit.createInventory(new MainHolder(), 36, ShopItems.color("§8» &#FF6A00&lМагазин за Носмики"));
        fillGlass(inv);

        long bal = getNosmiki(p.getName());
        inv.setItem(4, makeMenuBtn(Material.SUNFLOWER, "&#FFD700&lВаш баланс: &#55FF55" + formatNum(bal) + " ✪",
                List.of("&7Покупайте уникальные вещи,", "&7талисманы, зелья и спец-предметы!"), "none"));

        inv.setItem(10, makeMenuBtn(Material.NETHERITE_SWORD, "&#FF3333&l⚔ Оружие", List.of("&7Мечи с высокими чарами и Меч Бога", "", "&e▶ Нажмите, чтобы открыть"), "cat:weapons"));
        inv.setItem(11, makeMenuBtn(Material.NETHERITE_CHESTPLATE, "&#AA00FF&l🛡 Броня", List.of("&7Алмазные и Незеритовые сеты (З4 / З5)", "", "&e▶ Нажмите, чтобы открыть"), "cat:armor"));
        inv.setItem(12, makeMenuBtn(Material.NETHERITE_PICKAXE, "&#FF8C00&l⛏ Инструменты", List.of("&7Кирки Карателя (3x3) и Геракла (5x5)", "", "&e▶ Нажмите, чтобы открыть"), "cat:tools"));
        inv.setItem(13, makeMenuBtn(Material.TOTEM_OF_UNDYING, "&#55FFFF&l✨ Талисманы", List.of("&7Талисманы Ареса, Геракла, Воздуха и Жизни", "", "&e▶ Нажмите, чтобы открыть"), "cat:talismans"));
        inv.setItem(14, makeMenuBtn(Material.SPLASH_POTION, "&#55FF55&l🧪 Зелья", List.of("&7Взрывные зелья как на FunTime", "", "&e▶ Нажмите, чтобы открыть"), "cat:potions"));
        inv.setItem(15, makeMenuBtn(Material.ENDER_EYE, "&#FF6A00&l💣 Спец-Предметы", List.of("&7Пласты, Дезориентации и Снежки заморозки", "", "&e▶ Нажмите, чтобы открыть"), "cat:special"));
        inv.setItem(16, makeMenuBtn(Material.SPAWNER, "&#FFD700&l🔥 Спавнера", List.of("&7Спавнера и яйца призыва мобов", "", "&e▶ Нажмите, чтобы открыть"), "cat:spawners"));
        inv.setItem(22, makeMenuBtn(Material.DISPENSER, "&#FF2A2A&l⚙ Кастом-Предметы", List.of("&7Дамагер и Прогрузчики чанков 1x1 — 3x3", "", "&e▶ Нажмите, чтобы открыть"), "cat:custom"));

        p.openInventory(inv);
    }

    private void openCategoryMenu(Player p, String catId) {
        List<ShopEntry> items = categories.get(catId);
        if (items == null) return;

        int size = catId.equals("armor") ? 45 : 27;
        String catName = switch (catId) {
            case "weapons" -> "Оружие";
            case "armor" -> "Броня";
            case "tools" -> "Инструменты";
            case "talismans" -> "Талисманы";
            case "potions" -> "Зелья";
            case "special" -> "Спец-Предметы";
            case "spawners" -> "Спавнера";
            case "custom" -> "Кастом-Предметы";
            default -> "Каталог";
        };

        Inventory inv = Bukkit.createInventory(new CatHolder(catId), size, ShopItems.color("§8» &#FF6A00&l" + catName));
        fillGlass(inv);

        for (ShopEntry entry : items) {
            ItemStack disp = entry.item().clone();
            ItemMeta meta = disp.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ShopItems.color(entry.title()));
                List<String> lore = meta.hasLore() && meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                lore.add("");
                lore.add(ShopItems.color("&#FFB700╔════════════════════════════╗"));
                lore.add(ShopItems.color("&#FFD700║ &fЦена: &#FFD700&l" + formatNum(entry.price()) + " ✪"));
                lore.add(ShopItems.color("&#FFB700╚════════════════════════════╝"));
                lore.add(ShopItems.color("&a▶ Нажмите, чтобы купить"));
                meta.setLore(lore);
                meta.getPersistentDataContainer().set(shopActionKey, PersistentDataType.STRING, "buy:" + catId + ":" + entry.id());
                disp.setItemMeta(meta);
            }
            inv.setItem(entry.slot(), disp);
        }

        inv.setItem(size - 5, makeMenuBtn(Material.BARRIER, "&c◀ Назад к категориям", List.of(), "back"));
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        InventoryHolder holder = e.getInventory().getHolder();
        if (!(holder instanceof MainHolder || holder instanceof CatHolder)) return;

        e.setCancelled(true);
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;

        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        String act = clicked.getItemMeta().getPersistentDataContainer().get(shopActionKey, PersistentDataType.STRING);
        if (act == null || act.equals("none")) return;

        if (act.equals("back")) {
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            openMainMenu(p);
            return;
        }

        if (act.startsWith("cat:")) {
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            openCategoryMenu(p, act.substring(4));
            return;
        }

        if (act.startsWith("buy:")) {
            String[] parts = act.split(":");
            if (parts.length < 3) return;
            List<ShopEntry> list = categories.get(parts[1]);
            if (list == null) return;

            ShopEntry found = list.stream().filter(se -> se.id().equals(parts[2])).findFirst().orElse(null);
            if (found == null) return;

            long bal = getNosmiki(p.getName());
            if (bal < found.price()) {
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                p.sendMessage(ShopItems.color("&cНедостаточно носмиков! Нужно: &#FFD700" + formatNum(found.price()) + " ✪ &7(у вас: " + formatNum(bal) + " ✪)"));
                return;
            }

            if (p.getInventory().firstEmpty() == -1) {
                p.sendMessage(ShopItems.color("&cОсвободите место в инвентаре перед покупкой!"));
                return;
            }

            if (!takeNosmiki(p.getName(), found.price())) {
                p.sendMessage(ShopItems.color("&cОшибка списания носмиков! Проверьте работу NosmiDonate."));
                return;
            }

            p.getInventory().addItem(found.item().clone());
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.4f);
            p.sendMessage(ShopItems.color("&#55FF55✔ Вы успешно купили " + found.title() + " &aза &#FFD700" + formatNum(found.price()) + " ✪&a!"));
            openCategoryMenu(p, parts[1]);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        InventoryHolder holder = e.getInventory().getHolder();
        if (holder instanceof MainHolder || holder instanceof CatHolder) e.setCancelled(true);
    }

    // При установке спавнера без моба по умолчанию ставим Свинью (меняется купленным яйцом ПКМ)
    @EventHandler
    public void onSpawnerPlace(BlockPlaceEvent e) {
        if (e.getBlockPlaced().getType() == Material.SPAWNER && e.getBlockPlaced().getState() instanceof org.bukkit.block.CreatureSpawner cs) {
            if (cs.getSpawnedType() == null) {
                cs.setSpawnedType(EntityType.PIG);
                cs.update();
            }
        }
    }

    // --- РАБОТА С БАЛАНСОМ НОСМИКОВ ИЗ NosmiDonate/data.yml ---
    private long getNosmiki(String playerName) {
        File file = new File(getDataFolder().getParentFile(), "NosmiDonate/data.yml");
        if (!file.exists()) return 0L;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        return cfg.getLong("players." + playerName.toLowerCase(Locale.ROOT) + ".nosmiki", 0L);
    }

    private boolean takeNosmiki(String playerName, long amount) {
        File file = new File(getDataFolder().getParentFile(), "NosmiDonate/data.yml");
        if (!file.exists()) return false;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        String path = "players." + playerName.toLowerCase(Locale.ROOT) + ".nosmiki";
        long cur = cfg.getLong(path, 0L);
        if (cur < amount) return false;
        cfg.set(path, cur - amount);
        try {
            cfg.save(file);
            // Обновляем кэш в NosmiDonate через консоль, чтобы плейсхолдер в скорборде сразу обновился
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "nosmiki set " + playerName + " " + (cur - amount));
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private void fillGlass(Inventory inv) {
        ItemStack pane = makeMenuBtn(Material.BLACK_STAINED_GLASS_PANE, " ", List.of(), "none");
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);
    }

    private ItemStack makeMenuBtn(Material mat, String name, List<String> lore, String action) {
        ItemStack is = new ItemStack(mat);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(ShopItems.color(name));
            if (!lore.isEmpty()) m.setLore(lore.stream().map(ShopItems::color).collect(Collectors.toList()));
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            m.getPersistentDataContainer().set(shopActionKey, PersistentDataType.STRING, action);
            is.setItemMeta(m);
        }
        return is;
    }

    private String formatNum(long val) {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.US);
        sym.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0", sym).format(val);
    }
}
