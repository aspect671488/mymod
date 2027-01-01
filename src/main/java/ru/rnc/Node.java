package ru.rnc;

public enum Node {
    VITALITY("Живучесть", "+2 сердца", 3, -1),
    TOUGH("Стойкость", "+4 брони", 8, 0),
    ABILITY("Способность", "Открывает навык (клавиша R)", 5, -1),
    MASTERY("Мастерство", "Перезарядка вдвое быстрее", 10, 2);

    public final String title, info;
    public final int cost, parent;

    Node(String title, String info, int cost, int parent) {
        this.title = title; this.info = info; this.cost = cost; this.parent = parent;
    }
    public boolean in(int mask) { return (mask & (1 << ordinal())) != 0; }
}
