package ReplaySystem;
import java.time.LocalDateTime;
import java.util.Objects;

import Enum.GameState;

public class ReplayInformation {
    private final int formatVersion;
    private final String ruleVersion;
    private final String id;
    private final String label;
    private final int levelIdx;
    private final String levelName;
    private final String mapHash;
    private final int startScore;
    private final int endScore;
    private final int finalTick;
    private final GameState state;
    private final LocalDateTime createdAt;

    public ReplayInformation(int formatVersion, String ruleVersion, String id, String label, int levelIdx,
                             String levelName, String mapHash, int startScore, int endScore, int finalTick,
                             GameState state, LocalDateTime createdAt){
        this.formatVersion = formatVersion;
        this.ruleVersion = Objects.requireNonNull(ruleVersion, "ruleVersion must not be null");
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.label = label == null ? "" : label;
        this.levelIdx = levelIdx;
        this.levelName = levelName == null ? ("Level " + (levelIdx + 1)) : levelName;
        this.mapHash = Objects.requireNonNull(mapHash, "mapHash must not be null");
        this.startScore = startScore;
        this.endScore = endScore;
        this.finalTick = finalTick;
        this.state = Objects.requireNonNull(state, "state must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public int getFormatVersion() {
        return formatVersion;
    }

    public String getRuleVersion() {
        return ruleVersion;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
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

    public int getLevelScore(){
        return endScore - startScore;
    }

}
