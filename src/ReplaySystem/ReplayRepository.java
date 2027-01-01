package ReplaySystem;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface ReplayRepository {
    void save(ReplayData data) throws IOException;
    ReplayData load(String replayedId) throws IOException;
    List<ReplayInformation> listAll() throws IOException;
    List<ReplayInformation> listByLevel(int levelIdx) throws IOException;
    ReplayInformation rename(String replayedId, String newLabel) throws IOException;
    boolean delete(String replayedId) throws IOException;
    Path getStorageDir();
}
