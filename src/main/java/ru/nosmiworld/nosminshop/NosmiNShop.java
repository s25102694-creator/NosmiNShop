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
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.lang.reflect.Method;
import java.util.*;

public class NosmiNShop extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private static final String MAIN_TITLE = ShopItems.color("&8» &#FF6A00&lМагазин Носмиков");
    private static final String CAT_PICKAXES = ShopItems.color("&8» &#FFD700&lУникальные кирки");
    private static final String CAT_PVP = ShopItems.color("&8» &#FF3366&lПредметы для ПВП");
    private static final String CAT_LOADERS = ShopItems.color("&8» &#55FF55&lПрогрузчики чанков");
    private static final String CAT_BOOKS = ShopItems.color("&8» &#55FFFF&lУникальные книги");

    private final Map<String, Integer> prices = new LinkedHashMap<>();
    private final Map<String, Integer> giveAmounts = new LinkedHashMap<>();

    @Override
    public void onEnable() {
        ShopItems.init(this);
        setupPricesAndAmounts();
        if (getCommand("nshop") != null) {
            getCommand("nshop").setExecutor(this);
            getCommand("nshop").setTabCompleter(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getPluginManager().registerEvents(new MechanicsListener(this), this);
    }

    private void setupPricesAndAmounts() {
        prices.put("punisher_pickaxe", 250);
        prices.put("heracles_pickaxe", 600);

        prices.put("plast", 120);
        giveAmounts.put("plast", 8);

        prices.put("desor", 150);
        giveAmounts.put("desor", 8);

        prices.put("freeze_snowball", 100);
        giveAmounts.put("freeze_snowball", 16);

        prices.put("god_aura", 6000);
        giveAmounts.put("god_aura", 8);

        prices.put("damager", 350);
        prices.put("custom_bundle", 120);

        prices.put("loader_1x1", 150);
        prices.put("loader_2x2", 350);
        prices.put("loader_3x3", 750);

        prices.put("book_unbreakable", 200);
        prices.put("book_fly_1", 180);
        prices.put("book_fly_2", 320);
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
            int amount = args.length >= 4 ? parseInt(args[3], giveAmounts.getOrDefault(args[2], 1)) : giveAmounts.getOrDefault(args[2], 1);
            ItemStack item = ShopItems.getItemById(args[2], amount);
            if (item == null) {
                sender.sendMessage(ShopItems.color("&cНеизвестный предмет!"));
                return true;
            }
            target.getInventory().addItem(item);
            sender.sendMessage(ShopItems.color("&#55FF55✔ Выдано игроку &f" + target.getName() + "&a: " + item.getItemMeta().getDisplayName() + " &7x" + amount));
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
        Inventory inv = Bukkit.createInventory(null, 27, MAIN_TITLE);
        fillGlass(inv, Material.BLACK_STAINED_GLASS_PANE);

        inv.setItem(10, makeIcon(Material.NETHERITE_PICKAXE, "&#FFD700&l⛏ Уникальные кирки",
                List.of("&7Кирки Карателя (3x3) и Геракла (5x5)", "&7с магнитом, автоплавкой и пингером.", "", "&#55FF55▶ Нажмите, чтобы открыть")));
        inv.setItem(12, makeIcon(Material.TOTEM_OF_UNDYING, "&#FF3366&l⚔ Предметы для ПВП",
                List.of("&7Пласт (8 шт), Дезор (8 шт), Снежки (16 шт),", "&7Божья аура (8 шт), Дамагер и Мешок.", "", "&#55FF55▶ Нажмите, чтобы открыть")));
        inv.setItem(14, makeIcon(Material.BEACON, "&#55FF55&l⚡ Прогрузчики чанков",
                List.of("&7Держат фермы активными 24/7", "&7в радиусе 1x1, 2x2 и 3x3 чанка.", "", "&#55FF55▶ Нажмите, чтобы открыть")));
        inv.setItem(16, makeIcon(Material.ENCHANTED_BOOK, "&#55FFFF&l📖 Уникальные книги",
                List.of("&7Зачарования Нерушимость, Лети I", "&7и Лети II для наковальни.", "", "&#55FF55▶ Нажмите, чтобы открыть")));

        inv.setItem(22, makeIcon(Material.SUNFLOWER, "&#FFAA00&lВаш баланс: &f" + getNosmiki(p) + " носмиков",
                List.of("&7Пополнить баланс можно на сайте сервера.")));

        p.openInventory(inv);
    }

    private void openCategory(Player p, String title, List<String> itemIds) {
        Inventory inv = Bukkit.createInventory(null, 27, title);
        fillGlass(inv, Material.GRAY_STAINED_GLASS_PANE);

        int[] slots = {10, 11, 12, 13, 14, 15, 16};
        for (int i = 0; i < itemIds.size() && i < slots.length; i++) {
            String id = itemIds.get(i);
            int amt = giveAmounts.getOrDefault(id, 1);
            ItemStack item = ShopItems.getItemById(id, amt);
            if (item == null) continue;
            ItemMeta meta = item.getItemMeta();
            List<String> lore = meta.hasLore() && meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            int price = prices.getOrDefault(id, 100);
            lore.add("");
            lore.add(ShopItems.color("&8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬"));
            lore.add(ShopItems.color("&fКоличество: &#55FFFF" + amt + " шт."));
            lore.add(ShopItems.color("&fЦена: &#FFD700&l" + price + " носмиков"));
            lore.add(ShopItems.color("&#55FF55▶ Нажмите ЛКМ для покупки"));
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(ShopItems.SHOP_ID_KEY, PersistentDataType.STRING, id);
            item.setItemMeta(meta);
            inv.setItem(slots[i], item);
        }

        inv.setItem(22, makeIcon(Material.ARROW, "&c« Назад в меню", List.of("&7Вернуться к выбору категорий")));
        p.openInventory(inv);
    }

    @EventHandler
    public void onGuiClick(InventoryClickEvent e) {
        String title = e.getView().getTitle();
        if (!title.equals(MAIN_TITLE) && !title.equals(CAT_PICKAXES) && !title.equals(CAT_PVP)
                && !title.equals(CAT_LOADERS) && !title.equals(CAT_BOOKS)) return;

        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR || !clicked.hasItemMeta()) return;

        if (title.equals(MAIN_TITLE)) {
            switch (e.getRawSlot()) {
                case 10 -> openCategory(p, CAT_PICKAXES, List.of("punisher_pickaxe", "heracles_pickaxe"));
                case 12 -> openCategory(p, CAT_PVP, List.of("plast", "desor", "freeze_snowball", "god_aura", "damager", "custom_bundle"));
                case 14 -> openCategory(p, CAT_LOADERS, List.of("loader_1x1", "loader_2x2", "loader_3x3"));
                case 16 -> openCategory(p, CAT_BOOKS, List.of("book_unbreakable", "book_fly_1", "book_fly_2"));
            }
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            return;
        }

if (e.getRawSlot() == 22 && clicked.getType() == Material.ARROW) {
openMainMenu(p);
p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1f);
return;
}
String shopId = clicked.getItemMeta().getPersistentDataContainer().get(ShopItems.SHOP_ID_KEY, PersistentDataType.STRING);
if (shopId == null) return;
int price = prices.getOrDefault(shopId, 100);
int amt = giveAmounts.getOrDefault(shopId, 1);
if (!takeNosmiki(p, price)) {
p.sendMessage(ShopItems.color("&c✖ Недостаточно носмиков! Нужно: &#FFD700" + price + " &c(у вас: &f" + getNosmiki(p) + "&c)."));
p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
return;
}
ItemStack bought = ShopItems.getItemById(shopId, amt);
p.getInventory().addItem(bought).values().forEach(rem -> p.getWorld().dropItemNaturally(p.getLocation(), rem));
p.sendMessage(ShopItems.color("&#55FF55✔ Вы успешно приобрели " + bought.getItemMeta().getDisplayName() + " &7(" + amt + " шт.) &aза &#FFD700" + price + " носмиков&a!"));
p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.3f);
p.closeInventory();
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
            List<String> colored = new ArrayList<>();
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
        if (args.length == 3) return new ArrayList<>(prices.keySet());
        return List.of();
    }
}
