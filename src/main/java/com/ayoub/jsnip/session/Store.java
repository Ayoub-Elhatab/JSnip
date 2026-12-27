package com.ayoub.jsnip.session;


import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.*;

/**
 * Plain file persistence under ~/.jsnip.
 */
public final class Store {

    public static final Path HOME = Path.of(System.getProperty("user.home"), ".jsnip");

    /** Utility class. */
    private Store() {
    }

    /**
     * Reads a file.
     *
     * @param name path relative to the data folder
     * @return the content, or an empty string if missing
     */
    public static String read(String name) {
        try {
            Path path = HOME.resolve(name);
            return Files.exists(path) ? Files.readString(path) : "";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Writes a file.
     *
     * @param name path relative to the data folder
     * @param text the content
     */
    public static void write(String name, String text) {
        try {
            Path path = HOME.resolve(name);
            Files.createDirectories(path.getParent());
            Files.writeString(path, text);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Deletes a file if present.
     *
     * @param name path relative to the data folder
     */
    public static void delete(String name) {
        try {
            Files.deleteIfExists(HOME.resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Lists the file names in a folder.
     *
     * @param folder folder relative to the data folder
     * @return sorted names
     */
    public static List<String> list(String folder) {
        String[] names = HOME.resolve(folder).toFile().list();
        return names == null ? List.of() : Arrays.stream(names).sorted().toList();
    }
}
