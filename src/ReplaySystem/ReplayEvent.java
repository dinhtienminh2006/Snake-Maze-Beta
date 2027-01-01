package ReplaySystem;
import Enum.Direction;

public class ReplayEvent {
    private final int tickIndex;
    private final Direction direction;

    public ReplayEvent(int tickIndex, Direction direction){
        if (tickIndex < 0){
            throw new IllegalArgumentException("tickIndex must be positive" + tickIndex);
        }
        this.tickIndex = tickIndex;
        this.direction = direction;
    }

    public int getTickIndex(){
        return tickIndex;
    }

    public Direction getDirection(){
        return direction;
    }
}
