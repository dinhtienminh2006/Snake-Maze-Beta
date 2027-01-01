package ReplaySystem;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import Enum.GameState;

public class ReplayData{
    public static final int CURRENT_FORMAT_VERSION = 1;

    private final int formatVersion;
    private final String ruleVersion;
    private final String id;
    private final String label;
    private final int levelIdx;
    private final String levelName;
    private final String mapHash;
    private final long randomSeed;
    private final int startScore;
    private final int endScore;
    private final int finalTick;
    private final GameState state;
    private final LocalDateTime createdAt;
    private final List<ReplayEvent> events;

    public ReplayData(int formatVersion, String ruleVersion, String id, String label, int levelIdx,
                      String levelName, String mapHash, long randomSeed, int startScore, int endScore,
                      int finalTick, GameState state, LocalDateTime createdAt, List<ReplayEvent> events){
        this.randomSeed = randomSeed;
        this.formatVersion = formatVersion;
        this.ruleVersion = ruleVersion;
        this.id = id;
        this.label = label;
        this.levelIdx = levelIdx;
        this.levelName = levelName;
        this.mapHash = mapHash;
        this.startScore = startScore;
        this.endScore = endScore;
        this.finalTick = finalTick;
        this.state = state;
        this.createdAt = createdAt;
        List<ReplayEvent> copy = new ArrayList<>(events.size());
        int previousTick = -1;
        for (ReplayEvent event : events) {
            if (event.getTickIndex() <= previousTick) {
                throw new IllegalArgumentException("tick should be increasing");
            }
            copy.add(event);
            previousTick = event.getTickIndex();
        }
        this.events = Collections.unmodifiableList(copy);
    }

    public ReplayInformation toSummary(){
        return new ReplayInformation(formatVersion, ruleVersion, id, label, levelIdx, levelName, mapHash,
                startScore, endScore, finalTick, state, createdAt);
    }

    public ReplayData withLabel(String newLabel){
        return new ReplayData(formatVersion, ruleVersion, id, newLabel, levelIdx, levelName, mapHash,
                randomSeed, startScore, endScore, finalTick, state, createdAt, events);
    }

    public List<ReplayEvent> getEvents() {
        return events;
    }

    public String getId(){
        return id;
    }

    public String getLabel(){
        return label;
    }

    public int getFormatVersion() {
        return formatVersion;
    }

    public String getRuleVersion() {
        return ruleVersion;
    }

    public int getLevelIdx() {
        return levelIdx;
    }

    public String getLevelName() {
        return levelName;
    }

    public String getMapHash() {
        return mapHash;
    }

    public long getRandomSeed() {
        return randomSeed;
    }

    public int getStartScore() {
        return startScore;
    }

    public int getEndScore() {
        return endScore;
    }

    public int getFinalTick() {
        return finalTick;
    }

    public GameState getState() {
        return state;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
