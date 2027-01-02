package Entity;

import UI.Renderable;
import createGrid.GridPosition;

import java.awt.*;

public class PortalFlash implements Renderable {
    private static final Color VOID_COLOR = new Color(12, 15, 20);
    private static final Color CORE_COLOR = new Color(255, 255, 255, 215);

    private final GridPosition nodeA;
    private final GridPosition nodeB;
    private final Color color;
    private final boolean bidirectional;

    //Default constructor: two-way portal (A <-> B)
    public PortalFlash(GridPosition nodeA, GridPosition nodeB, Color color){
        this(nodeA, nodeB, color, true);
    }

    //One-way constructor: A -> B
    public PortalFlash(GridPosition nodeA, GridPosition nodeB, Color color, boolean bidirectional){
        this.nodeA = nodeA;
        this.nodeB = nodeB;
        this.color = color;
        this.bidirectional = bidirectional;
    }

    public GridPosition getNodeA() {
        return nodeA;
    }

    public GridPosition getNodeB() {
        return nodeB;
    }

    public Color getColor() {
        return color;
    }

    public boolean isBidirectional() {
        return bidirectional;
    }

    public GridPosition getDestination(GridPosition pos){
        if (nodeA.equals(pos)){
            return nodeB;
        }
        return null;
    }

    @Override
    public void render(Graphics2D g, int tileSize){
        drawPortalNode(g, nodeA, tileSize, true);
        drawPortalNode(g, nodeB, tileSize, bidirectional);
    }

    private void drawPortalNode(Graphics2D g, GridPosition pos, int tileSize, boolean isEntry){
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int px = pos.getX() * tileSize;
            int py = pos.getY() * tileSize;

            //Outer glow
            int auraPad = Math.max(1, tileSize / 12);
            Color aura = new Color(color.getRed(), color.getGreen(), color.getBlue(), isEntry ? 80 : 50);
            g2.setColor(aura);
            g2.fillOval(px + auraPad, py + auraPad, tileSize - auraPad * 2, tileSize - auraPad * 2);

            //Inner dark
            int voidPad = Math.max(4, tileSize / 3);
            g2.setColor(VOID_COLOR);
            g2.fillOval(px + voidPad, py + voidPad, tileSize - voidPad * 2, tileSize - voidPad * 2);

            //Outer ring
            int ringPad = Math.max(2, tileSize / 6);
            int ringSize = tileSize - ringPad * 2;
            float strokeWidth = Math.max(1.5f, tileSize / 10f);
            g2.setColor(color);
            if (isEntry){
                g2.setStroke(new BasicStroke(strokeWidth));
            } else {
                g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{4f, 4f}, 0f));
            }
            g2.drawOval(px + ringPad, py + ringPad, ringSize, ringSize);

            if (isEntry){
                int coreSize = Math.max(3, tileSize / 5);
                int cx = px + (tileSize - coreSize) / 2;
                int cy = py + (tileSize - coreSize) / 2;
                g2.setColor(CORE_COLOR);
                g2.fillOval(cx, cy, coreSize, coreSize);
            }
        } finally {
            g2.dispose();
        }

    }
}
