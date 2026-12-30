package ru.nosmiworld.nosminshop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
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
import java.lang.reflect.Method;
import java.util.*;

public class NosmiNShop extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private static final String MAIN_TITLE = ShopItems.color("&#FF8C00&lМагазин за Носмики (/nshop)");
    private static final String CAT_WEAPONS = ShopItems.color("&#FF5555&l⚔ Оружие и Броня");
    private static final String CAT_TOOLS = ShopItems.color("&#FFD700&l⛏ Инструменты");
    private static final String CAT_TALISMANS = ShopItems.color("&#55FFFF&l🔮 Талисманы");
    private static final String CAT_POTIONS = ShopItems.color("&#AA00FF&l🧪 Зелья и Спец-предметы");
    private static final String CAT_ENCHANTS = ShopItems.color("&#FFAA00&l📖 Чары");
    private static final String CAT_CONSUMABLES = ShopItems.color("&#55FF55&l🍎 Расходники");

    private record ShopProduct(int slot, int price, ItemStack displayItem, ItemStack giveItem) {}

    private final Map<String, List<ShopProduct>> catalogs = new LinkedHashMap<>();

    @Override
    public void onEnable() {
        ShopItems.init(this);
        setupCatalogs();

        if (getCommand("nshop") != null) {
            getCommand("nshop").setExecutor(this);
            getCommand("nshop").setTabCompleter(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getPluginManager().registerEvents(new MechanicsListener(this), this);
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
                prod(15, 6000, ShopItems.getItemById("god_aura", 8)),
                prod(16, 1200, ShopItems.getItemById("custom_bundle", 1)),

                prod(19, 3500, ShopItems.getItemById("plast", 1)),
                prod(20, 4000, ShopItems.getItemById("desor", 1)),
                prod(21, 3000, ShopItems.getItemById("freeze_snowball", 2)),
                prod(22, 12000, ShopItems.getItemById("damager", 1)),
                prod(23, 15000, ShopItems.getItemById("loader_1x1", 1)),
                prod(24, 25000, ShopItems.getItemById("loader_2x2", 1)),
                prod(25, 40000, ShopItems.getItemById("loader_3x3", 1))
        ));

        // 5. Чары
        catalogs.put(CAT_ENCHANTS, List.of(
                prod(11, 17500, ShopItems.bookUnbreakable()),
                prod(13, 23500, ShopItems.bookFly(1)),
                prod(15, 30000, ShopItems.bookFly(2))
        ));

        // 6. Расходники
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
        if (base == null) {
            base = new ItemStack(Material.BARRIER);
        }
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

    public int getNosmiki(Player p) {
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            try {
                Class<?> papi = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
                Method setPlaceholders = papi.getMethod("setPlaceholders", Player.class, String.class);
                String[] placeholders = {"%nosmiki_balance%", "%nosmidonate_nosmiki%", "%nosmi_nosmiki%"};
                for (String ph : placeholders) {
                    String res = (String) setPlaceholders.invoke(null, p, ph);
                    if (res != null && !res.equals(ph)) {
                        String digits = res.replaceAll("[^0-9]", "");
                        if (!digits.isEmpty()) {
                            return Integer.parseInt(digits);
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        File f = new File(getDataFolder().getParentFile(), "NosmiDonate/data.yml");
        if (!f.exists()) return 0;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(f);
        if (cfg.contains("players." + p.getUniqueId() + ".nosmiki")) {
            return cfg.getInt("players." + p.getUniqueId() + ".nosmiki", 0);
        }
        return cfg.getInt("players." + p.getName() + ".nosmiki", 0);
    }

    public boolean takeNosmiki(Player p, int amount) {
        int current = getNosmiki(p);
        if (current < amount) return false;
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "nosmiki забрать " + p.getName() + " " + amount);
        return true;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("give")) {
            if (!sender.hasPermission("nosminshop.admin")) {
                sender.sendMessage(ShopItems.color("&cУ вас нет прав!"));
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage(ShopItems.color("&cИспользование: /nshop give <игрок> <предмет> [кол-во]"));
                return true;
            }
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(ShopItems.color("&cИгрок не найден!"));
                return true;
            }
            int amount = args.length >= 4 ? parseInt(args[3], 1) : 1;
            ItemStack item = getById(args[2].toLowerCase(), amount);
            if (item == null) {
                sender.sendMessage(ShopItems.color("&cНеизвестный предмет: " + args[2]));
                return true;
            }
            target.getInventory().addItem(item);
            sender.sendMessage(ShopItems.color("&#55FF55✔ Выдано игроку &f" + target.getName() + "&a: " + args[2] + " &7x" + amount));
            return true;
        }

        if (!(sender instanceof Player p)) {
            sender.sendMessage("Команда только для игроков.");
            return true;
        }
        openMainMenu(p);
        return true;
    }

    private void openMainMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 36, MAIN_TITLE);
        fillGlass(inv, Material.BLACK_STAINED_GLASS_PANE);

        int bal = getNosmiki(p);
        inv.setItem(4, makeIcon(Material.SUNFLOWER, "&#FFD700&lВаш баланс: &f" + bal + " носмиков",
                List.of("&7Выберите нужную категорию ниже")));

        inv.setItem(10, makeIcon(Material.NETHERITE_SWORD, CAT_WEAPONS, List.of("&7Мечи и броня [З5]")));
        inv.setItem(11, makeIcon(Material.NETHERITE_PICKAXE, CAT_TOOLS, List.of("&7Кирки Карателя (3x3) и Геракла (5x5)")));
inv.setItem(12, makeIcon(Material.TOTEM_OF_UNDYING, CAT_TALISMANS, List.of("&7Уникальные талисманы во вторую руку")));
inv.setItem(14, makeIcon(Material.SPLASH_POTION, CAT_POTIONS, List.of("&7Боевые зелья, пласт, дезор, дамагер, прогрузчики")));
inv.setItem(15, makeIcon(Material.ENCHANTED_BOOK, CAT_ENCHANTS, List.of("&7Книги: Нерушимость, Лети I и II")));
inv.setItem(16, makeIcon(Material.GOLDEN_CARROT, CAT_CONSUMABLES, List.of("&7Золотая морковь, яблоки, тотемы, опыт")));
p.openInventory(inv);
}
private void openCategory(Player p, String title) {
Inventory inv = Bukkit.createInventory(null, 36, title);
fillGlass(inv, Material.GRAY_STAINED_GLASS_PANE);
List list = catalogs.getOrDefault(title, List.of());
        for (ShopProduct sp : catalogs.getOrDefault(title, List.of())) {
            if (sp.slot() >= 0 && sp.slot() < 36) {
                inv.setItem(sp.slot(), sp.displayItem());
            }
        }
inv.setItem(31, makeIcon(Material.ARROW, "&c◀ Назад в меню", List.of("&7Вернуться к выбору категорий")));
p.openInventory(inv);
}
@EventHandler
public void onGuiClick(InventoryClickEvent e) {
String title = e.getView().getTitle();
if (!title.equals(MAIN_TITLE) && !catalogs.containsKey(title)) return;
e.setCancelled(true);
if (!(e.getWhoClicked() instanceof Player p)) return;
ItemStack clicked = e.getCurrentItem();
if (clicked == null || clicked.getType() == Material.AIR || !clicked.hasItemMeta()) return;
int slot = e.getRawSlot();
if (title.equals(MAIN_TITLE)) {
switch (slot) {
case 10 -> openCategory(p, CAT_WEAPONS);
case 11 -> openCategory(p, CAT_TOOLS);
case 12 -> openCategory(p, CAT_TALISMANS);
case 14 -> openCategory(p, CAT_POTIONS);
case 15 -> openCategory(p, CAT_ENCHANTS);
case 16 -> openCategory(p, CAT_CONSUMABLES);
default -> { return; }
}
p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
return;
}
if (slot == 31 && clicked.getType() == Material.ARROW) {
openMainMenu(p);
p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1f);
return;
}
for (ShopProduct sp : catalogs.getOrDefault(title, List.of())) {
if (sp.slot() == slot) {
if (!takeNosmiki(p, sp.price())) {
p.sendMessage(ShopItems.color("&c[Магазин] Недостаточно носмиков! Нужно: &e" + sp.price() + " &c(у вас: &f" + getNosmiki(p) + "&c)."));
p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
return;
}
ItemStack bought = sp.giveItem().clone();
p.getInventory().addItem(bought).values().forEach(rem -> p.getWorld().dropItemNaturally(p.getLocation(), rem));
p.sendMessage(ShopItems.color("&a[Магазин] Вы успешно купили товар за &e" + sp.price() + " носмиков&a!"));
p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.3f);
openCategory(p, title);
return;
}
}
}
private ItemStack getById(String id, int amount) {
ItemStack fromShop = ShopItems.getItemById(id, amount);
if (fromShop != null) return fromShop;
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
case "book_fly1", "book_fly_1" -> ShopItems.bookFly(1);
case "book_fly2", "book_fly_2" -> ShopItems.bookFly(2);
default -> null;
};
if (base != null) {
base.setAmount(amount);
}
return base;
}
private void fillGlass(Inventory inv, Material mat) {
ItemStack glass = makeIcon(mat, " ", List.of());
for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, glass);
}
    private ItemStack makeIcon(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ShopItems.color(name));
            var colored = new ArrayList<String>();
            for (String s : lore) {
                colored.add(ShopItems.color(s));
            }
            meta.setLore(colored);
            item.setItemMeta(meta);
        }
        return item;
    }
private int parseInt(String s, int def) {
try {
return Integer.parseInt(s);
} catch (NumberFormatException e) {
return def;
}
}
    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!sender.hasPermission("nosminshop.admin")) return List.of();
        if (args.length == 1) return List.of("give");
        if (args.length == 2) return null;
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return List.of("heracles_sword", "god_sword", "punisher_pickaxe", "heracles_pickaxe",
                    "talisman_ares", "talisman_heracles", "talisman_air", "talisman_life",
                    "book_unbreakable", "book_fly_1", "book_fly_2",
                    "plast", "desor", "freeze_snowball", "god_aura", "damager", "custom_bundle",
                    "loader_1x1", "loader_2x2", "loader_3x3");
        }
        return List.of();
    }
}
