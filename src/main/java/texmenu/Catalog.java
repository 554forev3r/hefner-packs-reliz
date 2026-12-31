package texmenu;

/** The first eight slot IDs and their variant numbers remain stable for existing configs. */
final class Catalog {
    static final String[] SLOT_KEYS = {
        "sword_d","sword_n","mace","totem","apple","armor_d","armor_n","sky",
        "sword_other","axes","tools","shields","bows","crystals","particles","pearls",
        "blocks","glint","crosshair","food","spears","potions","elytra","animal_armor",
        "armor_other","fire","hud","trident","materials","trims","inventory"
    };
    // Removed categories are hidden without renumbering slots or discarding resources.
    static final String[] TABS = {
        "Мечи","Булавы","Тотемы","Яблоки","Броня","Небо",
        "Щиты","Луки","Жемчуг","Прицел","Еда","Элитры",
        "Огонь","Трезубцы","Инвентарь"
    };
    static final int[][] TAB_SLOTS = {
        {1,0,8},{2},{3},{4},{5,6,24,23,29},{7},
        {11},{12},{15},{18},{19},{22},{25},{27},{30}
    };
    static boolean visibleSlot(int slot) {
        for (int[] group : TAB_SLOTS) for (int id : group) if (slot == id) return true;
        return false;
    }
    static final int INVENTORY=30, SKY=7;
    static boolean usesWheel(int slot){return slot==INVENTORY||slot==SKY;}
    static final int SECRET_TOTEM = 6;
    static final String[] SLOT_LABELS = {
        "Алмазные","Незеритовые","Булавы","Тотемы","Яблоки","Алмазная","Незеритовая","Небо",
        "Остальные","Топоры","Инструменты","Щиты","Луки / стрелы","Кристаллы","Частицы","Жемчуг Эндера",
        "Блоки","Блеск чар","Прицел","Еда","Копья","Зелья","Элитры","Животные",
        "Другая","Огонь","HUD","Трезубцы","Материалы","Отделка","Инвентарь"
    };
    static final int TABS_PER_PAGE=6;
    static int tabPages(){return (TABS.length+TABS_PER_PAGE-1)/TABS_PER_PAGE;}
    static int variantPages(int slot,int capacity){return Math.max(1,(Skins.count(slot)+capacity-1)/capacity);}
    static String role(String name){return "sosonut554".equalsIgnoreCase(name)?"Owner":"Player";}
    private Catalog(){}
}
