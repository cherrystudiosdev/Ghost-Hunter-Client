package dev.ghosthunter.client.config;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Case-insensitive names matching the vanilla player-name format. */
public final class Friends {
    private final Set<String> names = new TreeSet<>();

    public static boolean valid(String name) {
        return name != null && name.length() <= 16 && name.matches("[A-Za-z0-9_]{1,16}");
    }

    public boolean add(String name) { return valid(name) && names.add(canonical(name)); }
    public boolean remove(String name) { return valid(name) && names.remove(canonical(name)); }
    public boolean contains(String name) { return valid(name) && names.contains(canonical(name)); }
    public void clear() { names.clear(); }
    public Set<String> names() { return Collections.unmodifiableSet(names); }
    private static String canonical(String name) { return name.toLowerCase(Locale.ROOT); }
}
