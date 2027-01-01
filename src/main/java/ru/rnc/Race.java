package ru.rnc;

public enum Race {
    HUMAN("Человек", "+1 сердце, +удача. Без слабостей и особых талантов"),
    ELF("Эльф", "Высокий прыжок, ночное зрение. -1 сердце"),
    DWARF("Дворф", "Быстрее копает, +2 брони. Медленный и низкий"),
    ORC("Орк", "+урон, +2 сердца. Быстрее голодает"),
    UNDEAD("Нежить", "Не тонет, нет яда. Горит на солнце без шлема");

    public final String title, info;
    Race(String title, String info) { this.title = title; this.info = info; }
}
