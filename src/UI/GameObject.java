package UI;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Objects;
import createGrid.GridPosition;

public abstract class GameObject implements Renderable{
    private final GridPosition position;
    private final Color color;

    protected GameObject(GridPosition position, Color color){
        this.position = Objects.requireNonNull(position, "position must not be null");
        this.color = Objects.requireNonNull(color, "color must not be null");
    }

    public GridPosition getPosition(){
        return position;
    }

    public Color getColor(){
        return color;
    }

    public boolean collidesWith(GridPosition target){
        return position.equals(target);
    }

    @Override
    public abstract void render(Graphics2D g2, int tileSize);
}
