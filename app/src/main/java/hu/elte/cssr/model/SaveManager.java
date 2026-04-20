package hu.elte.cssr.model;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Persists and loads {@link GameState} objects to/from files in the {@code saves/} directory
 * using Java object serialisation. Each save slot is a {@code .save} file.
 */
public class SaveManager {

    private final String saveDirectory;

    /** Creates a SaveManager using the default {@code saves/} directory. */
    public SaveManager() {
        this("saves/");
    }

    /**
     * Creates a SaveManager writing to a custom directory. Package-private to allow tests
     * to use a temporary directory without touching the real {@code saves/} folder.
     *
     * @param saveDirectory path (with trailing separator) to use for save files
     */
    SaveManager(String saveDirectory) {
        this.saveDirectory = saveDirectory;
        File dir = new File(saveDirectory);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    /**
     * Serialises {@code state} to {@code <saveDirectory>/<slotName>.save}.
     *
     * @throws IOException if the file cannot be written
     */
    public void saveGame(GameState state, String slotName) throws IOException {
        Path path = Paths.get(saveDirectory, slotName + ".save");
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(path.toFile()))) {
            oos.writeObject(state);
        }
    }

    /**
     * Deserialises and returns the {@link GameState} from {@code <saveDirectory>/<slotName>.save}.
     *
     * @throws IOException if the file cannot be read
     * @throws ClassNotFoundException if the serialised class is no longer on the classpath
     */
    public GameState loadGame(String slotName) throws IOException, ClassNotFoundException {
        Path path = Paths.get(saveDirectory, slotName + ".save");
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(path.toFile()))) {
            return (GameState) ois.readObject();
        }
    }

    /** @return names of all existing save slots (without the {@code .save} extension) */
    public List<String> listSaveSlots() {
        try (Stream<Path> paths = Files.list(Paths.get(saveDirectory))) {
            return paths.filter(p -> p.toString().endsWith(".save"))
                        .map(p -> p.getFileName().toString().replace(".save", ""))
                        .collect(Collectors.toList());
        } catch (IOException e) {
            return List.of();
        }
    }

    /** Silently deletes the named save slot. Does nothing if the slot does not exist. */
    public void deleteSave(String slotName) {
        Path path = Paths.get(saveDirectory, slotName + ".save");
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {}
    }
}