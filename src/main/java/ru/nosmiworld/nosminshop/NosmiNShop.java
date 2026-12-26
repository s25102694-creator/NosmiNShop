package ru.nosmiworld.nosminshop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class NosmiNShop extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private final String MAIN_TITLE = ShopItems.color("&#FF8C00&lМагазин за Носмики (/nshop)");
    private final String CAT_WEAPONS = ShopItems.color("&#FF5555&l⚔ Оружие и Броня");
    private final String CAT_TOOLS = ShopItems.color("&#FFD700&l⛏ Инструменты");
    private final String CAT_TALISMANS = ShopItems.color("&#55FFFF&l🔮 Талисманы");
    private final String CAT_POTIONS = ShopItems.color("&#AA00FF&l🧪 Зелья и Спец-предметы");
    private final String CAT_ENCHANTS = ShopItems.color("&#FFAA00&l📖 Чары");
    private final String CAT_CONSUMABLES = ShopItems.color("&#55FF55&l🍎 Расходники");

    private record ShopProduct(int slot, int price, ItemStack displayItem, ItemStack giveItem) {}

    private final Map<String, List<ShopProduct>> catalogs = new HashMap<>();

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new MechanicsListener(this), this);
        PluginCommand cmd = getCommand("nshop");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }
        setupCatalogs();
    }

    private void setupCatalogs() {
        catalogs.clear();

        // 1. Оружие и броня
        catalogs.put(CAT_WEAPONS, List.of(
                prod(10, 12000, ShopItems.heraclesSword()),
                prod(11, 25000, ShopItems.godSword()),
                prod(13, 18000, ShopItems.armorZ5Max(Material.NETHERITE_HELMET)),
                prod(14, 22000, ShopItems.armorZ5Max(Material.NETHERITE_CHESTPLATE)),
                prod(15, 20000, ShopItems.armorZ5Max(Material.NETHERITE_LEGGINGS)),
                prod(16, 18000, ShopItems.armorZ5Max(Material.NETHERITE_BOOTS))
        ));

        // 2. Инструменты
        catalogs.put(CAT_TOOLS, List.of(
                prod(12, 15000, ShopItems.punisherPickaxe()),
                prod(14, 30000, ShopItems.heraclesPickaxe())
        ));

        // 3. Талисманы
        catalogs.put(CAT_TALISMANS, List.of(
                prod(10, 14000, ShopItems.talismanAres()),
                prod(12, 14000, ShopItems.talismanHeracles()),
                prod(14, 12000, ShopItems.talismanAir()),
                prod(16, 12000, ShopItems.talismanLife())
        ));

        // 4. Зелья и спец-предметы
        catalogs.put(CAT_POTIONS, List.of(
                prod(10, 2500, ShopItems.potionStink()),
                prod(11, 3000, ShopItems.potionGodHelp()),
                prod(12, 3500, ShopItems.potionWinner()),
                prod(13, 3000, ShopItems.potionCorruption()),
                prod(14, 4500, ShopItems.potionKiller()),
                prod(19, 3500, ShopItems.specialItem("plast", 1)),
                prod(20, 4000, ShopItems.specialItem("desor", 1)),
                prod(21, 3000, ShopItems.specialItem("freeze_snowball", 2)),
                prod(22, 12000, ShopItems.specialItem("damager", 1)),
                prod(24, 15000, ShopItems.specialItem("loader_1x1", 1))
        ));

        // 5. Категория: Чары
        catalogs.put(CAT_ENCHANTS, List.of(
                prod(11, 17500, ShopItems.bookUnbreakable()),
                prod(13, 23500, ShopItems.bookFly(1)),
                prod(15, 30000, ShopItems.bookFly(2))
        ));

        // 6. Категория: Расходники
        catalogs.put(CAT_CONSUMABLES, List.of(
                prod(10, 1212, ShopItems.consumable(Material.GOLDEN_CARROT, 64, "&#FFAA00&lЗолотая морковь &7(x64)")),
                prod(11, 4000, ShopItems.consumable(Material.GOLDEN_APPLE, 16, "&#FFD700&lЗолотое яблоко &7(x16)")),
                prod(12, 4000, ShopItems.consumable(Material.ENCHANTED_GOLDEN_APPLE, 8, "&#FF55FF&lЗачарованное яблоко &7(x8)")),
                prod(13, 3500, ShopItems.consumable(Material.TOTEM_OF_UNDYING, 2, "&#FFFF55&lТотем бессмертия &7(x2)")),
                prod(14, 2500, ShopItems.consumable(Material.EXPERIENCE_BOTTLE, 64, "&#55FF55&lПузырёк опыта &7(x64)")),
                prod(15, 1500, ShopItems.consumable(Material.ENDER_PEARL, 16, "&#55FFFF&lЭндер-жемчуг &7(x16)")),
                prod(16, 1800, ShopItems.consumable(Material.CHORUS_FRUIT, 32, "&#AA00FF&lПлод хоруса &7(x32)")),
                prod(22, 2000, ShopItems.consumable(Material.FIREWORK_ROCKET, 64, "&#FF5555&lФейерверки &7(x64)"))
        ));
    }

    private ShopProduct prod(int slot, int price, ItemStack base) {
        ItemStack disp = base.clone();
        ItemMeta m = disp.getItemMeta();
        if (m != null) {
            List<String> lore = m.hasLore() && m.getLore() != null ? new ArrayList<>(m.getLore()) : new ArrayList<>();
            lore.add("");
            lore.add(ShopItems.color(" &8▪ &7Цена: &e" + price + " носмиков"));
            lore.add(ShopItems.color(" &a▶ Нажмите ЛКМ, чтобы купить!"));
            m.setLore(lore);
            disp.setItemMeta(m);
        }
        return new ShopProduct(slot, price, disp, base);
    }

    private int getNosmiki(Player p) {
        File f = new File(getDataFolder().getParentFile(), "NosmiDonate/data.yml");
        if (!f.exists()) return 0;
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(f);
        return cfg.getInt("players." + p.getName() + ".nosmiki", cfg.getInt(p.getName(), 0));
    }

    private boolean takeNosmiki(Player p, int amount) {
        File f = new File(getDataFolder().getParentFile(), "NosmiDonate/data.yml");
        if (!f.exists()) return false;
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(f);
        String path = cfg.contains("players." + p.getName() + ".nosmiki")
                ? "players." + p.getName() + ".nosmiki"
                : p.getName();
        int bal = cfg.getInt(path, 0);
        if (bal < amount) return false;
        cfg.set(path, bal - amount);
        try {
            cfg.save(f);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
    private void openMainMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 36, MAIN_TITLE);
        ItemStack glass = makeIcon(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 36; i++) inv.setItem(i, glass);

        int bal = getNosmiki(p);
        inv.setItem(4, makeIcon(Material.SUNFLOWER, "&#FFD700&lВаш баланс: &f" + bal + " носмиков",
                List.of("&7Выберите нужную категорию ниже")));

        inv.setItem(10, makeIcon(Material.NETHERITE_SWORD, CAT_WEAPONS, List.of("&7Мечи и броня [З5]")));
        inv.setItem(11, makeIcon(Material.NETHERITE_PICKAXE, CAT_TOOLS, List.of("&7Кирки Карателя (3x3) и Геракла (5x5)")));
        inv.setItem(12, makeIcon(Material.TOTEM_OF_UNDYING, CAT_TALISMANS, List.of("&7Уникальные талисманы во вторую руку")));
        inv.setItem(14, makeIcon(Material.SPLASH_POTION, CAT_POTIONS, List.of("&7Боевые зелья, пласт, дезор, дамагер")));
        inv.setItem(15, makeIcon(Material.ENCHANTED_BOOK, CAT_ENCHANTS, List.of("&7Книги: Нерушимость, Лети I и II")));
        inv.setItem(16, makeIcon(Material.GOLDEN_CARROT, CAT_CONSUMABLES, List.of("&7Золотая морковь, яблоки, тотемы, опыт")));

        p.openInventory(inv);
    }

    private void openCategory(Player p, String title) {
        Inventory inv = Bukkit.createInventory(null, 36, title);
        ItemStack glass = makeIcon(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 36; i++) inv.setItem(i, glass);

        List<ShopProduct> list = catalogs.getOrDefault(title, List.of());
        for (ShopProduct sp : list) {
            if (sp.slot() >= 0 && sp.slot() < 36) inv.setItem(sp.slot(), sp.displayItem());
        }
        inv.setItem(31, makeIcon(Material.ARROW, "&c◀ Назад в меню", List.of("&7Вернуться к выбору категорий")));
        p.openInventory(inv);
    }

    private ItemStack makeIcon(Material mat, String name, List<String> lore) {
        ItemStack is = new ItemStack(mat);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(ShopItems.color(name));
            List<String> colored = new ArrayList<>();
            for (String s : lore) colored.add(ShopItems.color(s));
            m.setLore(colored);
            is.setItemMeta(m);
        }
        return is;
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent e) {
        String title = e.getView().getTitle();
        if (!title.equals(MAIN_TITLE) && !catalogs.containsKey(title)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;

        int slot = e.getRawSlot();
        if (title.equals(MAIN_TITLE)) {
            switch (slot) {
                case 10 -> openCategory(p, CAT_WEAPONS);
                case 11 -> openCategory(p, CAT_TOOLS);
                case 12 -> openCategory(p, CAT_TALISMANS);
                case 14 -> openCategory(p, CAT_POTIONS);
                case 15 -> openCategory(p, CAT_ENCHANTS);
                case 16 -> openCategory(p, CAT_CONSUMABLES);
            }
            return;
        }

        if (slot == 31) {
            openMainMenu(p);
            return;
        }

        for (ShopProduct sp : catalogs.getOrDefault(title, List.of())) {
            if (sp.slot() == slot) {
                if (!takeNosmiki(p, sp.price())) {
                    p.sendMessage(ShopItems.color("&c[Магазин] Недостаточно носмиков! Нужно: &e" + sp.price()));
                    p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                    return;
                }
                p.getInventory().addItem(sp.giveItem().clone());
                p.sendMessage(ShopItems.color("&a[Магазин] Вы успешно купили товар за &e" + sp.price() + " носмиков&a!"));
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.3f);
                openCategory(p, title);
                return;
            }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length >= 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission("nosminshop.admin")) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ShopItems.color("&cИгрок не в сети!"));
                return true;
            }
            int amount = args.length >= 4 ? Integer.parseInt(args[3]) : 1;
            ItemStack item = getById(args[2].toLowerCase(), amount);
            if (item == null) {
                sender.sendMessage(ShopItems.color("&cНеизвестный ID предмета: " + args[2]));
                return true;
            }
            target.getInventory().addItem(item);
            sender.sendMessage(ShopItems.color("&aВыдано &e" + args[2] + " x" + amount + " &aигроку &f" + target.getName()));
            return true;
        }

        if (!(sender instanceof Player p)) {
            sender.sendMessage("Только для игроков.");
            return true;
        }
        openMainMenu(p);
        return true;
    }

    private ItemStack getById(String id, int amount) {
        ItemStack base = switch (id) {
            case "heracles_sword" -> ShopItems.heraclesSword();
            case "god_sword" -> ShopItems.godSword();
            case "punisher_pickaxe" -> ShopItems.punisherPickaxe();
            case "heracles_pickaxe" -> ShopItems.heraclesPickaxe();
            case "talisman_ares" -> ShopItems.talismanAres();
            case "talisman_heracles" -> ShopItems.talismanHeracles();
            case "talisman_air" -> ShopItems.talismanAir();
            case "talisman_life" -> ShopItems.talismanLife();
            case "book_unbreakable" -> ShopItems.bookUnbreakable();
            case "book_fly1" -> ShopItems.bookFly(1);
            case "book_fly2" -> ShopItems.bookFly(2);
            case "plast" -> ShopItems.specialItem("plast", amount);
            case "desor" -> ShopItems.specialItem("desor", amount);
            case "freeze_snowball" -> ShopItems.specialItem("freeze_snowball", amount);
            case "damager" -> ShopItems.specialItem("damager", amount);
            default -> null;
        };
        if (base != null && !id.equals("plast") && !id.equals("desor") && !id.equals("freeze_snowball") && !id.equals("damager")) {
            base.setAmount(amount);
        }
        return base;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("nosminshop.admin")) return Collections.emptyList();
        if (args.length == 1) return List.of("give");
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return List.of("heracles_sword", "god_sword", "punisher_pickaxe", "heracles_pickaxe",
                    "talisman_ares", "talisman_heracles", "talisman_air", "talisman_life",
                    "book_unbreakable", "book_fly1", "book_fly2", "plast", "desor", "freeze_snowball", "damager");
        }
        return null;
    }
}
