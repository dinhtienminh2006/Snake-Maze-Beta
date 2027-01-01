package UI;
import java.awt.*;
import createGrid.GridPosition;

public final class Obstacle extends GameObject{
    public Obstacle(GridPosition position, Color color){
        super(position, color);
    }

    @Override
    public void render(Graphics2D g, int tileSize){
        int px = getPosition().getX() * tileSize;
        int py = getPosition().getY() * tileSize;
        Color base = getColor();

        g.setColor(base);
        g.fillRect(px, py, tileSize, tileSize);
        g.setColor(base.brighter());
        g.drawLine(px + 1, py + 1, px + tileSize - 2, py + 1);
        g.drawLine(px + 1, py + 1, px + 1, py + tileSize - 2);
        g.setColor(base.darker().darker());
        g.drawRect(px, py, tileSize - 1, tileSize -1);
    }
}
