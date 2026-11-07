package dev.ghosthunter.client.core;

public enum Category {
    PLAYER("Player"), RENDER("Render"), COMBAT("Combat"),
    MOVEMENT("Movement"), MISC("Misc"), WORLD("World");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
