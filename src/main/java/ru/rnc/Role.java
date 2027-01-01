package ru.rnc;

public enum Role {
    HUMAN(true, "Человек", "bread", "+1 сердце и удача. Слабостей нет.", "Второе дыхание: лечение", 60),
    ELF(true, "Эльф", "feather", "Высокий прыжок, ночное зрение. -1 сердце.", "Лесной шаг: скорость и прыжок", 40),
    DWARF(true, "Дворф", "iron_pickaxe", "Быстрее копает, +2 брони. Низкий рост.", "Каменная кожа: защита", 60),
    ORC(true, "Орк", "porkchop", "+урон, +2 сердца. Быстро голодает.", "Боевой клич: сила", 60),
    UNDEAD(true, "Нежить", "bone", "Не тонет, нет яда. Горит на солнце без шлема.", "Могильный покров: невидимость", 60),
    VAMPIRE(true, "Вампир", "redstone", "Лечится за убийства, ночное зрение. Горит на солнце.", "Облик летучей мыши (5 с)", 30),
    DRAGONBORN(true, "Драконорождённый", "blaze_powder", "Не горит, +1 сердце. Медленнее бьёт.", "Огненное дыхание", 20),
    ASSASSIN(false, "Ассасин", "iron_sword", "Постоянная скорость. -3 сердца.", "Теневой рывок", 10),
    WARRIOR(false, "Воин", "shield", "+2 сердца, меньше отбрасывает. Медленнее бьёт.", "Стойка: защита и поглощение", 45),
    BERSERKER(false, "Берсерк", "iron_axe", "Сила при HP ниже половины. -2 брони.", "Ярость: сила и скорость", 60),
    ARCHER(false, "Лучник", "bow", "Сильные стрелы. Слабый ближний бой.", "Орлиный глаз: подсветка врагов", 30),
    PALADIN(false, "Паладин", "golden_sword", "Лечится, ранит нежить рядом. Медленный.", "Святой свет: лечение и урон", 45),
    MAGE(false, "Маг", "blaze_rod", "Не горит. -2 сердца.", "Огненный шар", 6),
    NECROMANCER(false, "Некромант", "wither_skeleton_skull", "Лечится за убийства, ночное зрение. -1 сердце.", "Похищение жизни", 20);

    public final boolean race;
    public final String title, icon, info, ability;
    public final int cooldown;

    Role(boolean race, String title, String icon, String info, String ability, int cooldown) {
        this.race = race; this.title = title; this.icon = icon;
        this.info = info; this.ability = ability; this.cooldown = cooldown;
    }
}
