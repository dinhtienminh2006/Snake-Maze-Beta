package ReplaySystem;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import Enum.*;

public class Recorder {
    private static final DateTimeFormatter ID_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private final List<ReplayEvent> events = new ArrayList<>();
    private boolean isRecording = false;
    private String id;
    private String label;
    private int levelIdx;
    private String levelName;
    private String mapHash;
    private String ruleVersion;
    private long randomSeed;
    private int startScore;
    private LocalDateTime createdAt;
    private Direction lastDirection;

    public void start(int levelIdx, String levelName, String mapHash, String ruleVersion, long randomSeed, int startScore){
        this.events.clear();
        this.isRecording = true;
        this.levelIdx = levelIdx;
        this.levelName = levelName;
        this.mapHash = mapHash;
        this.ruleVersion = ruleVersion;
        this.randomSeed = randomSeed;
        this.startScore = startScore;
        this.createdAt = LocalDateTime.now();
        this.id = generatedId(levelIdx, this.createdAt);
        this.label = "Level: " + (levelIdx + 1) + " - " + levelName;
        this.lastDirection = null;
    }

    //Delta encoding: just save the event at tick 0 or the direction changing
    public void recording(int tickIdx, Direction direction){
        if (!isRecording || direction == null){
            return;
        }
        if (events.isEmpty() || direction != lastDirection){
            events.add(new ReplayEvent(tickIdx, direction));
            lastDirection = direction;
        }
    }

    public ReplayData finish(int finalScore, int finalTick, GameState state){
        if (!isRecording || finalTick <= 0){
            cancel();
            return null;
        }
        isRecording = false;
        ReplayData result = new ReplayData(ReplayData.CURRENT_FORMAT_VERSION, ruleVersion, id, label, levelIdx, levelName,
                mapHash, randomSeed, startScore, finalScore, finalTick, state, createdAt, events);
        events.clear();
        lastDirection = null;
        return result;
    }

    public void cancel(){
        isRecording = false;
        events.clear();
        lastDirection = null;
    }

    private static String generatedId(int levelIdx, LocalDateTime timeGenerates){
        String shortUUID = UUID.randomUUID().toString().substring(0, 6);
        return "LV" + (levelIdx + 1) + "_" + ID_TIME_FORMAT.format(timeGenerates) + "_" + shortUUID;
    }
}
