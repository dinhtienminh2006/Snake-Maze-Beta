package ReplaySystem;

import java.util.List;
import Enum.*;

public class ReplayPlayer {
    private ReplayData replayData;
    private int cursor = 0;

    public void load(ReplayData replayData){
        this.replayData = replayData;
        this.cursor = 0;
    }

    public void reset(){
        this.cursor = 0;
    }

    public void clear(){
        this.replayData = null;
        this.cursor = 0;
    }

    //Search tick
    public Direction pollDirectionAt(int tickIdx){
        if (replayData == null){
            return null;
        }
        List<ReplayEvent> events = replayData.getEvents();
        if (cursor < events.size() && events.get(cursor).getTickIndex() == tickIdx){
            Direction direction = events.get(cursor).getDirection();
            cursor++;
            return direction;
        }
        return null;
    }

    public ReplayData getReplayData(){
        return replayData;
    }
}
