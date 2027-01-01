package Entity;
import UI.FoodClass;
import java.awt.*;
import createGrid.GridPosition;

public final class GoldenApple extends FoodClass{
    private static final Color BODY_COLOR = new Color(250,  204, 21);
    private static final Color GLOW_COLOR =  new Color(250, 204, 21, 75);
    private static final Color LEAF_COLOR = new Color(74,  222, 128);
    private static final Color GLINT_COLOR = new Color(255, 255, 255,  210);
    public static final int SCORE = 3;

    public GoldenApple(GridPosition position){
        super(position, BODY_COLOR);
    }
    @Override
    public int getScoreValue(){
        return SCORE;
    }

    @Override
    public String getLabel(){
        return "Golden Apple";
    }

    @Override
    public void render(Graphics2D g, int tileSize){
        int px = getPosition().getX() * tileSize;
        int py = getPosition().getY() * tileSize;

        g.setColor(GLOW_COLOR);
        g.fillOval(px + 1, py + 2, tileSize - 2, tileSize - 3);
        g.setColor(getColor());
        g.fillOval(px + 3, py + 4,tileSize - 6, tileSize - 6);
        g.setColor(GLINT_COLOR);
        g.fillOval(px + 6, py + 6, 4,  4);
        g.setColor(LEAF_COLOR);
        g.fillOval(px + 10, py + 1, 6, 4);
    }

}
