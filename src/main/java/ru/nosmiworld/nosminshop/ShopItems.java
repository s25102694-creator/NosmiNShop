package ru.nosmiworld.nosminshop;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ShopItems {

    private static final Pattern HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");

    public static final NamespacedKey SHOP_ID_KEY = new NamespacedKey("nosminshop", "shop_item_id");
    public static final NamespacedKey ENCHANT_UNBREAKABLE_KEY = new NamespacedKey("nosminshop", "ench_unbreakable");
    public static final NamespacedKey CUSTOM_BUNDLE_KEY = new NamespacedKey("nosminshop", "custom_bundle_data");
    public static final NamespacedKey ENCHANT_FLY_KEY = new NamespacedKey("nosminshop", "ench_fly_level");
    public static final NamespacedKey SPECIAL_KEY = new NamespacedKey("nosminshop", "special_id");
    public static final NamespacedKey PICK_KEY = new NamespacedKey("nosminshop", "pickaxe_type");

    public static void init(JavaPlugin plugin) {
        // Инициализация ключей
    }

    public static String color(String text) {
        Matcher matcher = HEX.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, ChatColor.of("#" + matcher.group(1)).toString());
        }
        matcher.appendTail(buffer);
        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    public static ItemStack getItemById(String id, int amount) {
        return switch (id) {
            case "punisher_pickaxe" -> punisherPickaxe();
            case "heracles_pickaxe" -> heraclesPickaxe();
            case "heracles_sword" -> heraclesSword();
            case "god_sword" -> godSword();
            case "plast", "desor", "freeze_snowball", "damager", "god_aura",
                 "loader_1x1", "loader_2x2", "loader_3x3" -> specialItem(id, amount);
            case "book_unbreakable" -> bookUnbreakable();
            case "book_fly_1" -> bookFly(1);
            case "book_fly_2" -> bookFly(2);
            case "custom_bundle" -> customBundle();
            case "talisman_ares" -> talismanAres();
            case "talisman_heracles" -> talismanHeracles();
            case "talisman_air" -> talismanAir();
            case "talisman_life" -> talismanLife();
            case "potion_stink" -> potionStink();
            case "potion_god" -> potionGodHelp();
            case "potion_winner" -> potionWinner();
            case "potion_corruption" -> potionCorruption();
            case "potion_killer" -> potionKiller();
            default -> null;
        };
    }

    // --- 1. ОРУЖИЕ ---
    public static ItemStack netheriteSword() {
        return new ItemStack(Material.NETHERITE_SWORD);
    }

    public static ItemStack heraclesSword() {
        ItemStack is = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#FF8C00&l⚔ Меч Геракла"));
            m.setLore(List.of(
                    color("&8Легендарное оружие"),
                    "",
                    color(" &8▪ &7Острота &cVII"),
                    color(" &8▪ &7Заговор огня &6II"),
                    color(" &8▪ &7Разящий клинок &eV"),
                    color(" &8▪ &7Прочность &aV &8| &7Починка")
            ));
            m.addEnchant(Enchantment.SHARPNESS, 7, true);
            m.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
            m.addEnchant(Enchantment.UNBREAKING, 5, true);
            m.addEnchant(Enchantment.MENDING, 1, true);
            m.addEnchant(Enchantment.SWEEPING_EDGE, 5, true);
            is.setItemMeta(m);
        }
        return is;
    }

    public static ItemStack godSword() {
        ItemStack is = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#FF2A2A&l⚡ Меч Бога ⚡"));
            m.setLore(List.of(
                    color("&8Божественный клинок"),
                    "",
                    color(" &8▪ &7Острота &cVIII"),
                    color(" &8▪ &7Заговор огня &6II"),
                    color(" &8▪ &7Разящий клинок &eV"),
                    color(" &8▪ &7Добыча &bII"),
                    color(" &8▪ &7Прочность &a255 &8| &7Починка")
            ));
            m.addEnchant(Enchantment.SHARPNESS, 8, true);
            m.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
            m.addEnchant(Enchantment.UNBREAKING, 255, true);
            m.addEnchant(Enchantment.MENDING, 1, true);
            m.addEnchant(Enchantment.SWEEPING_EDGE, 5, true);
            m.addEnchant(Enchantment.LOOTING, 2, true);
            m.setItemModel(new NamespacedKey("nosmi", "nosmi_sword"));
            is.setItemMeta(m);
        }
        return is;
    }

    // --- 2. БРОНЯ ---
    public static ItemStack armorZ4(Material mat) {
        ItemStack is = new ItemStack(mat);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.addEnchant(Enchantment.PROTECTION, 4, true);
            m.addEnchant(Enchantment.UNBREAKING, 3, true);
            m.addEnchant(Enchantment.MENDING, 1, true);
            is.setItemMeta(m);
        }
        return is;
    }

    public static ItemStack armorZ5Max(Material mat) {
        ItemStack is = new ItemStack(mat);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#AA00FF&lНезеритовая броня [З5]"));
            m.addEnchant(Enchantment.PROTECTION, 5, true);
            m.addEnchant(Enchantment.FIRE_PROTECTION, 4, true);
            m.addEnchant(Enchantment.BLAST_PROTECTION, 4, true);
            m.addEnchant(Enchantment.PROJECTILE_PROTECTION, 4, true);
            m.addEnchant(Enchantment.UNBREAKING, 3, true);
            m.addEnchant(Enchantment.MENDING, 1, true);
            if (mat == Material.NETHERITE_HELMET) {
                m.addEnchant(Enchantment.RESPIRATION, 3, true);
                m.addEnchant(Enchantment.AQUA_AFFINITY, 1, true);
            } else if (mat == Material.NETHERITE_BOOTS) {
                m.addEnchant(Enchantment.FEATHER_FALLING, 4, true);
                m.addEnchant(Enchantment.DEPTH_STRIDER, 3, true);
                m.addEnchant(Enchantment.SOUL_SPEED, 3, true);
            }
            is.setItemMeta(m);
        }
        return is;
    }

    // --- 3. ИНСТРУМЕНТЫ ---
    public static ItemStack punisherPickaxe() {
        ItemStack is = new ItemStack(Material.NETHERITE_PICKAXE);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#FF5500&l⛏ Кирка Карателя"));
            m.setLore(List.of(
                    color("&8Уникальный инструмент"),
                    "",
                    color(" &8▪ &7Эффективность &eVI"),
                    color(" &8▪ &6Бульдозер I &7(Копает 3x3)"),
                    color(" &8▪ &cАвто-плавка &7(Переплавляет руды)"),
                    color(" &8▪ &bМагнит &7(Дроп сразу в инвентарь)"),
                    color(" &8▪ &7Прочность &aX &8| &7Починка")
            ));
            m.addEnchant(Enchantment.EFFICIENCY, 6, true);
            m.addEnchant(Enchantment.UNBREAKING, 10, true);
            m.addEnchant(Enchantment.MENDING, 1, true);
            m.getPersistentDataContainer().set(PICK_KEY, PersistentDataType.STRING, "punisher");
            is.setItemMeta(m);
        }
        return is;
    }

    public static ItemStack heraclesPickaxe() {
        ItemStack is = new ItemStack(Material.NETHERITE_PICKAXE);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#FFD700&l⛏ Кирка Геракла"));
            m.setLore(List.of(
                    color("&8Мифический инструмент"),
                    "",
                    color(" &8▪ &7Эффективность &eX"),
                    color(" &8▪ &6Бульдозер II &7(Копает 5x5)"),
                    color(" &8▪ &cАвто-плавка &7(Переплавляет руды)"),
                    color(" &8▪ &bМагнит &7(Дроп сразу в инвентарь)"),
                    color(" &8▪ &dПингер &7(ПКМ — подсветка руд рядом)"),
                    color(" &8▪ &fПаутина &7(Мгновенно ломает паутину)"),
                    color(" &8▪ &7Прочность &aX &8| &7Удача &bIII &8| &7Починка")
            ));
            m.addEnchant(Enchantment.EFFICIENCY, 10, true);
            m.addEnchant(Enchantment.UNBREAKING, 10, true);
            m.addEnchant(Enchantment.FORTUNE, 3, true);
            m.addEnchant(Enchantment.MENDING, 1, true);
            m.getPersistentDataContainer().set(PICK_KEY, PersistentDataType.STRING, "heracles");
            is.setItemMeta(m);
        }
        return is;
    }

    // --- 4. ТАЛИСМАНЫ ---
    public static ItemStack talismanAres() {
        ItemStack is = new ItemStack(Material.TOTEM_OF_UNDYING);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#FF3333&lТалисман Ареса"));
            m.setLore(List.of(
                    color("&7Работает только во &cвторой руке&7:"),
                    color(" &8▪ &c+2 урона"),
                    color(" &8▪ &e+10% скорость атаки"),
                    color(" &8▪ &c+3 здоровья"),
                    color(" &8▪ &b+3 брони")
            ));
            m.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(new NamespacedKey("nosminshop", "ares_dmg"), 2.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.OFFHAND));
            m.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(new NamespacedKey("nosminshop", "ares_spd"), 0.10, AttributeModifier.Operation.ADD_SCALAR, EquipmentSlotGroup.OFFHAND));
            m.addAttributeModifier(Attribute.MAX_HEALTH, new AttributeModifier(new NamespacedKey("nosminshop", "ares_hp"), 3.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.OFFHAND));
            m.addAttributeModifier(Attribute.ARMOR, new AttributeModifier(new NamespacedKey("nosminshop", "ares_arm"), 3.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.OFFHAND));
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            is.setItemMeta(m);
        }
        return is;
    }

    public static ItemStack talismanHeracles() {
        ItemStack is = new ItemStack(Material.TOTEM_OF_UNDYING);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#FF8800&lТалисман Геракла"));
            m.setLore(List.of(
                    color("&7Работает только во &cвторой руке&7:"),
                    color(" &8▪ &c+3 урона"),
                    color(" &8▪ &b+15% скорость передвижения"),
                    color(" &8▪ &4-3 здоровья")
            ));
            m.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(new NamespacedKey("nosminshop", "her_dmg"), 3.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.OFFHAND));
            m.addAttributeModifier(Attribute.MOVEMENT_SPEED, new AttributeModifier(new NamespacedKey("nosminshop", "her_spd"), 0.15, AttributeModifier.Operation.ADD_SCALAR, EquipmentSlotGroup.OFFHAND));
            m.addAttributeModifier(Attribute.MAX_HEALTH, new AttributeModifier(new NamespacedKey("nosminshop", "her_hp"), -3.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.OFFHAND));
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            is.setItemMeta(m);
        }
        return is;
    }

    public static ItemStack talismanAir() {
        ItemStack is = new ItemStack(Material.TOTEM_OF_UNDYING);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#55FFFF&lТалисман Воздуха"));
            m.setLore(List.of(
                    color("&7Работает только во &cвторой руке&7:"),
                    color(" &8▪ &b+20% скорость передвижения"),
                    color(" &8▪ &c+4 здоровья")
            ));
            m.addAttributeModifier(Attribute.MOVEMENT_SPEED, new AttributeModifier(new NamespacedKey("nosminshop", "air_spd"), 0.20, AttributeModifier.Operation.ADD_SCALAR, EquipmentSlotGroup.OFFHAND));
            m.addAttributeModifier(Attribute.MAX_HEALTH, new AttributeModifier(new NamespacedKey("nosminshop", "air_hp"), 4.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.OFFHAND));
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            is.setItemMeta(m);
        }
        return is;
    }

    public static ItemStack talismanLife() {
        ItemStack is = new ItemStack(Material.TOTEM_OF_UNDYING);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#55FF55&lТалисман Жизни"));
            m.setLore(List.of(
                    color("&7Работает только во &cвторой руке&7:"),
                    color(" &8▪ &c+2.5 здоровья"),
                    color(" &8▪ &b+2.5 брони")
            ));
            m.addAttributeModifier(Attribute.MAX_HEALTH, new AttributeModifier(new NamespacedKey("nosminshop", "life_hp"), 2.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.OFFHAND));
            m.addAttributeModifier(Attribute.ARMOR, new AttributeModifier(new NamespacedKey("nosminshop", "life_arm"), 2.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.OFFHAND));
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            is.setItemMeta(m);
        }
        return is;
    }

    // --- 5. ВЗРЫВНЫЕ ЗЕЛЬЯ ---
    private static ItemStack makeSplashPotion(String name, Color col, List<PotionEffect> effects, List<String> lore) {
        ItemStack is = new ItemStack(Material.SPLASH_POTION);
        PotionMeta pm = (PotionMeta) is.getItemMeta();
        if (pm != null) {
            pm.setDisplayName(color(name));
            pm.setColor(col);
            for (PotionEffect ef : effects) {
                pm.addCustomEffect(ef, true);
            }
            pm.setLore(lore);
            is.setItemMeta(pm);
        }
        return is;
    }

    public static ItemStack potionStink() {
        return makeSplashPotion("&#55AA00&lЗелье Вонючки", Color.OLIVE, List.of(
                new PotionEffect(PotionEffectType.POISON, 15 * 20, 1),
                new PotionEffect(PotionEffectType.GLOWING, 25 * 20, 0),
                new PotionEffect(PotionEffectType.SLOWNESS, 10 * 20, 1)
        ), List.of(
                color(" &8▪ &2Отравление II &7(15 сек)"),
                color(" &8▪ &eСвечение &7(25 сек)"),
                color(" &8▪ &7Замедление II &7(10 сек)")
        ));
    }

    public static ItemStack potionGodHelp() {
        return makeSplashPotion("&#FFD700&lЗелье Божьей помощи", Color.YELLOW, List.of(
                new PotionEffect(PotionEffectType.INSTANT_HEALTH, 1, 2),
                new PotionEffect(PotionEffectType.REGENERATION, 5 * 20, 1),
                new PotionEffect(PotionEffectType.HEALTH_BOOST, 10 * 20, 0)
        ), List.of(
                color(" &8▪ &cИсцеление III"),
                color(" &8▪ &dРегенерация II &7(5 сек)"),
                color(" &8▪ &6Прилив здоровья I &7(10 сек)")
        ));
    }

    public static ItemStack potionWinner() {
        return makeSplashPotion("&#55FFFF&lЗелье Победителя", Color.AQUA, List.of(
                new PotionEffect(PotionEffectType.HEALTH_BOOST, 90 * 20, 1),
                new PotionEffect(PotionEffectType.INVISIBILITY, 90 * 20, 0),
                new PotionEffect(PotionEffectType.INSTANT_HEALTH, 1, 1)
        ), List.of(
                color(" &8▪ &6Прилив здоровья II &7(90 сек)"),
                color(" &8▪ &fНевидимость &7(90 сек)"),
                color(" &8▪ &cИсцеление II")
        ));
    }

    public static ItemStack potionCorruption() {
        return makeSplashPotion("&#4B0082&lЗелье Порчи", Color.PURPLE, List.of(
                new PotionEffect(PotionEffectType.WEAKNESS, 60 * 20, 1),
                new PotionEffect(PotionEffectType.SLOWNESS, 60 * 20, 1),
                new PotionEffect(PotionEffectType.GLOWING, 60 * 20, 0),
                new PotionEffect(PotionEffectType.BLINDNESS, 25 * 20, 0),
                new PotionEffect(PotionEffectType.MINING_FATIGUE, 5 * 20, 0)
        ), List.of(
                color(" &8▪ &7Слабость II &7(1 мин)"),
                color(" &8▪ &7Замедление II &7(1 мин)"),
                color(" &8▪ &eСвечение &7(1 мин)"),
                color(" &8▪ &8Слепота &7(25 сек)"),
                color(" &8▪ &6Утомление &7(5 сек)")
        ));
    }

    public static ItemStack potionKiller() {
        return makeSplashPotion("&#CC0000&lЗелье Убийцы", Color.RED, List.of(
                new PotionEffect(PotionEffectType.STRENGTH, 90 * 20, 3),
                new PotionEffect(PotionEffectType.HASTE, 90 * 20, 1),
                new PotionEffect(PotionEffectType.INVISIBILITY, 90 * 20, 0),
                new PotionEffect(PotionEffectType.INSTANT_DAMAGE, 1, 1)
        ), List.of(
                color(" &8▪ &cСила IV &7(90 сек)"),
                color(" &8▪ &eСпешка II &7(90 сек)"),
                color(" &8▪ &fНевидимость &7(90 сек)"),
                color(" &8▪ &4Моментальный урон II")
        ));
    }

    // --- 6. СПЕЦ-ПРЕДМЕТЫ (как на FunTime) ---
    public static ItemStack specialItem(String id, int amount) {
        Material mat = Material.PAPER;
        String name = "";
        List<String> lore = new ArrayList<>();

        if (id.equals("plast")) {
            mat = Material.DRIED_KELP;
            name = "&#FF6A00&lПласт";
            lore = List.of(
                    color("&7ПКМ — создает защитную платформу 5x5"),
                    color("&7из обсидиана и булыжника на &e15 сек.")
            );
        } else if (id.equals("desor")) {
            mat = Material.ENDER_EYE;
            name = "&#AA00FF&lДезориентация";
            lore = List.of(
                    color("&7ПКМ — дезориентирует врагов в радиусе 8 бл."),
                    color("&7Разворачивает камеру, дает тошноту и слепоту.")
            );
        } else if (id.equals("freeze_snowball")) {
            mat = Material.SNOWBALL;
            name = "&#55FFFF&lСнежок заморозки";
            lore = List.of(
                    color("&7Попадание замораживает врага в ледяной"),
                    color("&7сфере и накладывает сильное замедление.")
            );
        } else if (id.equals("god_aura")) {
            mat = Material.NETHER_STAR;
            name = "&#FFD700&l✦ Божья аура";
            lore = List.of(
                    color("&7ПКМ — мгновенно снимает &cвсе эффекты &7и дает:"),
                    color(" &8▪ &cСила II &7(2 мин)"),
                    color(" &8▪ &bСкорость II &7(2 мин)"),
                    color(" &8▪ &6Огнестойкость &7(2 мин)")
            );
        } else if (id.equals("damager")) {
            mat = Material.DISPENSER;
            name = "&#FF3333&lДамагер";
            lore = List.of(
                    color("&7Установите блок на землю, чтобы он автоматически"),
                    color("&7атаковал &eмобов &7в радиусе &c2.5 блоков&7."),
                    color("&7ПКМ по установленному блоку — положить меч с чарами.")
            );
        } else if (id.startsWith("loader_")) {
            String size = id.replace("loader_", "");
            mat = Material.BEACON;
            name = "&#55FF55&lПрогрузчик чанков [" + size + "]";
            lore = List.of(
                    color("&7Установите блок, чтобы чанки в зоне &a" + size),
                    color("&7оставались загруженными даже без игроков.")
            );
        }

        ItemStack is = new ItemStack(mat, amount);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color(name));
            m.setLore(lore);
            m.getPersistentDataContainer().set(SPECIAL_KEY, PersistentDataType.STRING, id);
            is.setItemMeta(m);
        }
        return is;
    }

    // --- 7. СПАВНЕРА И ЯЙЦА ---
    public static ItemStack spawnerItem(int amount) {
        return new ItemStack(Material.SPAWNER, amount);
    }

    public static ItemStack eggItem(Material eggMat) {
        return new ItemStack(eggMat, 1);
    }

    // --- 8. КАСТОМНЫЕ ЧАРЫ ---
    public static ItemStack bookUnbreakable() {
        ItemStack is = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#FFAA00&l📖 Книга: Нерушимость"));
            m.setLore(List.of(
                    color("&8Уникальное зачарование"),
                    "",
                    color(" &8▪ &7Делает предмет &eполностью неломаемым"),
                    color(" &8▪ &7Накладывается на: &fИнструменты и Броню"),
                    color(" &8▪ &7Объедините с предметом в &aнаковальне")
            ));
            m.getPersistentDataContainer().set(ENCHANT_UNBREAKABLE_KEY, PersistentDataType.BYTE, (byte) 1);
            is.setItemMeta(m);
        }
        return is;
    }

    public static ItemStack bookFly(int level) {
        ItemStack is = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            String roman = level == 1 ? "I" : "II";
            int chance = level == 1 ? 15 : 20;
            m.setDisplayName(color("&#55FFFF&l📖 Книга: Лети " + roman));
            m.setLore(List.of(
                    color("&8Боевое зачарование"),
                    "",
                    color(" &8▪ &7Шанс при ударе: &b" + chance + "%"),
                    color(" &8▪ &7Подкидывает врага на &e15 блоков &7вверх"),
                    color(" &8▪ &7Через 2 сек. резко кидает вниз (урон от падения)"),
                    color(" &8▪ &7Накладывается на: &fМечи и Топоры")
            ));
            m.getPersistentDataContainer().set(ENCHANT_FLY_KEY, PersistentDataType.INTEGER, level);
            is.setItemMeta(m);
        }
        return is;
    }

    // --- 9. РАСХОДНИКИ ---
    public static ItemStack consumable(Material mat, int amount, String displayName) {
        ItemStack is = new ItemStack(mat, amount);
        if (displayName != null && !displayName.isEmpty()) {
            ItemMeta m = is.getItemMeta();
            if (m != null) {
                m.setDisplayName(color(displayName));
                is.setItemMeta(m);
            }
        }
        return is;
    }

    // --- 10. КАСТОМНЫЙ МЕШОК ---
    public static ItemStack customBundle() {
        ItemStack is = new ItemStack(Material.BUNDLE);
        ItemMeta m = is.getItemMeta();
        if (m != null) {
            m.setDisplayName(color("&#FF8C00&l🎒 Бездонный Мешок &7(5 стаков)"));
            m.setLore(List.of(
                    color("&8Уникальный рюкзак"),
                    "",
                    color(" &8▪ &7Вмещает до &e5 полных стаков &7любых предметов"),
                    color(" &8▪ &7Нажмите &aПКМ &7в руке, чтобы открыть"),
                    color(" &8▪ &7Вещи сохраняются внутри при передаче")
            ));
            m.getPersistentDataContainer().set(CUSTOM_BUNDLE_KEY, PersistentDataType.STRING, "");
            is.setItemMeta(m);
        }
        return is;
    }
}
