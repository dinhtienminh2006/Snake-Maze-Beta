package createGrid;

import java.util.Objects;
import Enum.Direction;

public class GridPosition {
    private final int x;
    private final int y;

    public GridPosition(int x, int y){
        this.x = x;
        this.y = y;
    }

    public int getX(){
        return x;
    }

    public int getY(){
        return y;
    }

    public GridPosition moveWrapped(Direction dir, int cols,  int rows){
        int nx = (x + dir.getDirectionX()  + cols)  % cols;
        int ny = (y + dir.getDirectionY() + rows) % rows;
        return new GridPosition(nx, ny);
    }

    @Override
    public boolean equals(Object o){
        if (this == o){
            return true;
        }
        if (!(o instanceof GridPosition)){
            return false;
        }
        GridPosition other = (GridPosition) o;
        return x == other.x && y == other.y;
    }

    @Override
    public int hashCode(){
        return Objects.hash(x, y);
    }
}
