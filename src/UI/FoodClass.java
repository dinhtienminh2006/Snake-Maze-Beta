package UI;
import java.awt.Color;
import createGrid.GridPosition;

public abstract class FoodClass extends GameObject{
    protected FoodClass(GridPosition position, Color color){
        super(position, color);
    }

    public abstract int getScoreValue();
    public abstract String getLabel();
}
