package Entity;

import UI.Renderable;
import createGrid.GridPosition;

import java.awt.*;

public class ReviveCharm implements Renderable {
    private static final Color AURA_COLOR = new Color(56, 189, 248, 95);
    private static final Color SHIELD_COLOR = new Color(250, 204, 21);
    private static final Color BORDER_COLOR = new Color(255, 255, 255, 220);
    private static final Color CROSS_COLOR = new Color(16, 185, 129);

    private final GridPosition position;

    public ReviveCharm(GridPosition position){
        this.position = position;
    }

    public GridPosition getPosition(){
        return position;
    }

    public boolean collidesWith(GridPosition pos){
        return position.equals(pos);
    }

    @Override
    public void render(Graphics2D g, int tileSize){
        int px = position.getX() * tileSize;
        int py = position.getY() * tileSize;
        drawIcon(g, px, py, tileSize);
    }

    public static void drawIcon(Graphics2D g, int px, int py, int size){
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            //Outer aura
            int aura = Math.max(1, size / 12);
            g2.setColor(AURA_COLOR);
            g2.fillOval(px + aura, py + aura, size - aura * 2, size - aura * 2);

            //Diamond charm
            int cx = px + size / 2;
            int cy = py + size / 2;
            int half = Math.max(4, (int) Math.round(size * 0.36));
            int[] xs = {cx, cx + half, cx, cx - half};
            int[] ys = {cy - half, cy, cy + half, cy};

            g2.setColor(SHIELD_COLOR);
            g2.fillPolygon(xs, ys, 4);
            g2.setColor(BORDER_COLOR);
            g2.setStroke(new BasicStroke(Math.max(1f, size / 16f)));
            g2.drawPolygon(xs, ys, 4);

            //Inner revive cross
            int arm = Math.max(2, size / 4);
            int thick = Math.max(2, size / 7);
            g2.setColor(CROSS_COLOR);
            g2.fillRoundRect(cx - thick / 2, cy - arm / 2, thick, arm, 2, 2);
            g2.fillRoundRect(cx - arm / 2, cy - thick / 2, arm, thick, 2, 2);
        } finally {
            g2.dispose();
        }
    }
}

