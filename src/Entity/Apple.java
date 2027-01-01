package Entity;
import UI.FoodClass;
import java.awt.*;
import createGrid.GridPosition;
public final class Apple extends FoodClass{
    //Define some value for a apple
    private static final Color BODY_COLOR = new Color(239, 68, 68);
    private static final Color LEAF_COLOR = new Color(74, 222, 128 );
    private static final Color GLINT_COLOR = new Color(255,255, 255, 160);
    public static final int SCORE = 1;

    public Apple(GridPosition position){
        super(position, BODY_COLOR);
    }

    @Override
    public int getScoreValue(){
        return SCORE;
    }
    @Override
    public String getLabel(){
        return "Red Apple";
    }
    @Override
    public void render(Graphics2D g, int tileSize){
        int px = getPosition().getX() * tileSize;
        int py = getPosition().getY() * tileSize;

        g.setColor(getColor());
        g.fillOval(px + 2, py + 3, tileSize - 4, tileSize - 4);
        g.setColor(GLINT_COLOR);
        g.fillOval(px + 5, py + 6, 4, 4);
        g.setColor(LEAF_COLOR);
        g.fillOval(px + 10, py + 1, 6, 4);
    }

}
