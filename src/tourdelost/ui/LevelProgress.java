package tourdelost.ui;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/** Records completed levels without coupling progress to a single attempt. */
final class LevelProgress {
    private final Path directory;
    private final Set<String> completed = new HashSet<>();

    LevelProgress() {
        this(null);
    }

    LevelProgress(Path directory) {
        this.directory = directory;
    }

    boolean isComplete(String id) {
        return completed.contains(id)
            || (directory != null && Files.isRegularFile(directory.resolve(id)));
    }

    void complete(String id) {
        if (!completed.add(id) || directory == null) {
            return;
        }
        try {
            Files.createDirectories(directory);
            // An empty marker is atomic and preserves wins from other game windows.
            Files.createFile(directory.resolve(id));
        } catch (FileAlreadyExistsException alreadySaved) {
            // Replaying a completed level leaves its marker intact.
        } catch (IOException | SecurityException unavailable) {
            System.getLogger(LevelProgress.class.getName()).log(System.Logger.Level.WARNING,
                "Could not save completion for " + id, unavailable);
        }
    }
}
