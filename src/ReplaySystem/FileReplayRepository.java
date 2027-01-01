package ReplaySystem;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;
import Enum.*;

public class FileReplayRepository implements ReplayRepository{
    private static final String FILE_EXTENSION = " .txt";
    private static final String EVENTS_MARKER = "EVENTS:";
    private static final Pattern SAFE_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final int MAX_LABEL_LENGTH = 60;

    private final Path storageDir;

    public FileReplayRepository(Path storageDir){
        this.storageDir = storageDir.toAbsolutePath().normalize();
    }

    @Override
    public Path getStorageDir(){
        return storageDir;
    }

    @Override
    public void save(ReplayData data) throws IOException {
        ensureDirectoryExists();
        Path targetFile = resolveSafePath(data.getId());
        ReplayData sanitized = data.withLabel(sanitizeLabel(data.getLabel()));

        Path tempFile = Files.createTempFile(storageDir, "replay_", ".tmp");
        try {
            writeToFile(tempFile, sanitized);
            try {
                Files.move(tempFile, targetFile,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Override
    public ReplayData load(String replayId) throws IOException {
        Path targetFile = resolveSafePath(replayId);
        if (!Files.exists(targetFile)) {
            throw new IOException("Cannot find the replay file: " + replayId);
        }

        try (BufferedReader reader = Files.newBufferedReader(targetFile, StandardCharsets.UTF_8)) {
            Map<String, String> header = readHeaderMap(reader);
            List<ReplayEvent> events = new ArrayList<>();
            int prevTick = -1;

            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                int comma = trimmed.indexOf(',');
                int tick = parseIntRequired(trimmed.substring(0, comma).trim(), "event tick");
                Direction dir = parseDirCode(trimmed.substring(comma + 1).trim());
                events.add(new ReplayEvent(tick, dir));
                prevTick = tick;
            }

            return buildReplayData(header, events);
        }
    }

    @Override
    public List<ReplayInformation> listAll() throws IOException {
        ensureDirectoryExists();
        List<ReplayInformation> summaries = new ArrayList<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(storageDir, "*" + FILE_EXTENSION)) {
            for (Path file : stream) {
                if (!Files.isRegularFile(file)) {
                    continue;
                }
                try {
                    summaries.add(readSummaryOnly(file));
                } catch (IOException | IllegalArgumentException e) {
                    // Bỏ qua file hỏng để không chặn các bản replay hợp lệ khác
                    System.err.println("Pass error file" + file.getFileName() + ": " + e.getMessage());
                }
            }
        }

        summaries.sort(Comparator.comparing(ReplayInformation::getCreatedAt).reversed());
        return summaries;
    }

    @Override
    public List<ReplayInformation> listByLevel(int levelIndex) throws IOException {
        List<ReplayInformation> all = listAll();
        List<ReplayInformation> filtered = new ArrayList<>();
        for (ReplayInformation summary : all) {
            if (summary.getLevelIdx() == levelIndex) {
                filtered.add(summary);
            }
        }
        return filtered;
    }

    @Override
    public ReplayInformation rename(String replayId, String newLabel) throws IOException {
        ReplayData existing = load(replayId);
        String cleaned = sanitizeLabel(newLabel);
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Name of file replay should not be null");
        }
        ReplayData updated = existing.withLabel(cleaned);
        save(updated);
        return updated.toSummary();
    }

    @Override
    public boolean delete(String replayId) throws IOException {
        Path targetFile = resolveSafePath(replayId);
        return Files.deleteIfExists(targetFile);
    }

    private ReplayInformation readSummaryOnly(Path file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Map<String, String> header = readHeaderMap(reader);
            int levelIndex = parseIntRequired(requireHeader(header, "LEVEL_INDEX"), "LEVEL_INDEX");
            return new ReplayInformation(
                    parseIntRequired(requireHeader(header, "FORMAT_VERSION"), "FORMAT_VERSION"),
                    requireHeader(header, "RULES_VERSION"),
                    requireValidId(requireHeader(header, "REPLAY_ID")),
                    header.getOrDefault("LABEL", ""),
                    levelIndex,
                    header.getOrDefault("LEVEL_NAME", "Màn " + (levelIndex + 1)),
                    requireHeader(header, "MAP_HASH"),
                    parseIntRequired(requireHeader(header, "STARTING_SCORE"), "STARTING_SCORE"),
                    parseIntRequired(requireHeader(header, "FINAL_SCORE"), "FINAL_SCORE"),
                    parseIntRequired(requireHeader(header, "FINAL_TICK"), "FINAL_TICK"),
                    parseTerminalState(requireHeader(header, "END_STATE")),
                    LocalDateTime.parse(requireHeader(header, "CREATED_AT"), ISO_FORMAT)
            );
        }
    }

    private Map<String, String> readHeaderMap(BufferedReader reader) throws IOException {
        Map<String, String> header = new HashMap<>();
        String line;
        while ((line = reader.readLine()) != null) {
            if (EVENTS_MARKER.equals(line.trim())) {
                return header;
            }
            int eq = line.indexOf('=');
            if (eq > 0) {
                header.put(line.substring(0, eq).trim(), line.substring(eq + 1));
            }
        }
        throw new IOException("Missing header" + EVENTS_MARKER + " in replay file.");
    }

    private ReplayData buildReplayData(Map<String, String> header, List<ReplayEvent> events) throws IOException {
        int levelIndex = parseIntRequired(requireHeader(header, "LEVEL_INDEX"), "LEVEL_INDEX");
        return new ReplayData(
                parseIntRequired(requireHeader(header, "FORMAT_VERSION"), "FORMAT_VERSION"),
                requireHeader(header, "RULES_VERSION"),
                requireValidId(requireHeader(header, "REPLAY_ID")),
                header.getOrDefault("LABEL", ""),
                levelIndex,
                header.getOrDefault("LEVEL_NAME", "Level " + (levelIndex + 1)),
                requireHeader(header, "MAP_HASH"),
                parseLongRequired(requireHeader(header, "RANDOM_SEED"), "RANDOM_SEED"),
                parseIntRequired(requireHeader(header, "STARTING_SCORE"), "STARTING_SCORE"),
                parseIntRequired(requireHeader(header, "FINAL_SCORE"), "FINAL_SCORE"),
                parseIntRequired(requireHeader(header, "FINAL_TICK"), "FINAL_TICK"),
                parseTerminalState(requireHeader(header, "END_STATE")),
                LocalDateTime.parse(requireHeader(header, "CREATED_AT"), ISO_FORMAT),
                events
        );
    }

    private void writeToFile(Path file, ReplayData data) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writeKV(writer, "FORMAT_VERSION", String.valueOf(data.getFormatVersion()));
            writeKV(writer, "RULES_VERSION", data.getRuleVersion());
            writeKV(writer, "REPLAY_ID", data.getId());
            writeKV(writer, "LABEL", sanitizeLabel(data.getLabel()));
            writeKV(writer, "LEVEL_INDEX", String.valueOf(data.getLevelIdx()));
            writeKV(writer, "LEVEL_NAME", sanitizeLabel(data.getLevelName()));
            writeKV(writer, "MAP_HASH", data.getMapHash());
            writeKV(writer, "RANDOM_SEED", String.valueOf(data.getRandomSeed()));
            writeKV(writer, "STARTING_SCORE", String.valueOf(data.getStartScore()));
            writeKV(writer, "FINAL_SCORE", String.valueOf(data.getEndScore()));
            writeKV(writer, "FINAL_TICK", String.valueOf(data.getFinalTick()));
            writeKV(writer, "END_STATE", data.getState().name());
            writeKV(writer, "CREATED_AT", ISO_FORMAT.format(data.getCreatedAt()));
            writer.write(EVENTS_MARKER);
            writer.newLine();
            for (ReplayEvent event : data.getEvents()) {
                writer.write(event.getTickIndex() + "," + toDirCode(event.getDirection()));
                writer.newLine();
            }
        }
    }

    private void writeKV(BufferedWriter writer, String key, String value) throws IOException {
        writer.write(key);
        writer.write('=');
        writer.write(value);
        writer.newLine();
    }

    private void ensureDirectoryExists() throws IOException {
        if (!Files.exists(storageDir)) {
            Files.createDirectories(storageDir);
        }
    }

    private Path resolveSafePath(String replayId) throws IOException {
        String validId = requireValidId(replayId);
        Path candidate = storageDir.resolve(validId + FILE_EXTENSION).normalize();
        if (!candidate.startsWith(storageDir)) {
            throw new IOException("Invalid Path");
        }
        return candidate;
    }

    private static String requireValidId(String id) throws IOException {
        if (id == null || !SAFE_ID_PATTERN.matcher(id).matches()) {
            throw new IOException("REPLAY_ID Invalid" + id);
        }
        return id;
    }

    private static String requireHeader(Map<String, String> header, String key) throws IOException {
        String value = header.get(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IOException("Missing keyHeader" + key);
        }
        return value.trim();
    }

    private static int parseIntRequired(String raw, String field) throws IOException {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid int type at" + field + ": " + raw, e);
        }
    }

    private static long parseLongRequired(String raw, String field) throws IOException {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid long type at" + field + ": " + raw, e);
        }
    }

    private static GameState parseTerminalState(String raw) throws IOException {
        try {
            GameState parsed = GameState.valueOf(raw);
            if (parsed != GameState.GAME_OVER && parsed != GameState.LEVEL_CLEAR && parsed != GameState.VICTORY) {
                throw new IOException("Invalid state: " + raw);
            }
            return parsed;
        } catch (IllegalArgumentException e) {
            throw new IOException("invalid state: " + raw, e);
        }
    }

    private static String toDirCode(Direction dir) {
        switch (dir) {
            case UP: return "U";
            case DOWN: return "D";
            case LEFT: return "L";
            case RIGHT: return "R";
            default: throw new IllegalArgumentException("Direction not support: " + dir);
        }
    }

    private static Direction parseDirCode(String code) throws IOException {
        switch (code) {
            case "U":
            case "UP": return Direction.UP;
            case "D":
            case "DOWN": return Direction.DOWN;
            case "L":
            case "LEFT": return Direction.LEFT;
            case "R":
            case "RIGHT": return Direction.RIGHT;
            default: throw new IOException("Invalid Direction: " + code);
        }
    }

    private static String sanitizeLabel(String raw) {
        if (raw == null) {
            return "";
        }
        String singleLine = raw.replaceAll("[\\r\\n\\t]+", " ").trim();
        if (singleLine.length() > MAX_LABEL_LENGTH) {
            return singleLine.substring(0, MAX_LABEL_LENGTH);
        }
        return singleLine;
    }
}