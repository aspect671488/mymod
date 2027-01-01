package ru.rnc;

public enum Job {
    ASSASSIN("Ассасин", "Кожаная броня, саи. Скорость. -3 сердца"),
    WARRIOR("Воин", "Кольчуга, длинный меч, щит. +2 сердца. Медленнее бьёт"),
    BERSERKER("Берсерк", "Большой топор. Сила при HP ниже половины. -2 брони"),
    ARCHER("Лучник", "Лук и стрелы. Сильные стрелы. Слабый ближний бой"),
    PALADIN("Паладин", "Клеймор, щит. Лечение, аура против нежити. Медленный");

    public final String title, info;
    Job(String title, String info) { this.title = title; this.info = info; }
}
