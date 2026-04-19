package hu.elte.cssr.model;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class SaveManager {

    private static final String SAVE_DIRECTORY = "saves/";

    public SaveManager() {
        File dir = new File(SAVE_DIRECTORY);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    public void saveGame(GameState state, String slotName) throws IOException {
        Path path = Paths.get(SAVE_DIRECTORY, slotName + ".save");
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(path.toFile()))) {
            oos.writeObject(state);
        }
    }

    public GameState loadGame(String slotName) throws IOException, ClassNotFoundException {
        Path path = Paths.get(SAVE_DIRECTORY, slotName + ".save");
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(path.toFile()))) {
            return (GameState) ois.readObject();
        }
    }

    public List<String> listSaveSlots() {
        try (Stream<Path> paths = Files.list(Paths.get(SAVE_DIRECTORY))) {
            return paths.filter(p -> p.toString().endsWith(".save"))
                        .map(p -> p.getFileName().toString().replace(".save", ""))
                        .collect(Collectors.toList());
        } catch (IOException e) {
            return List.of();
        }
    }

    public void deleteSave(String slotName) {
        Path path = Paths.get(SAVE_DIRECTORY, slotName + ".save");
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {}
    }
}