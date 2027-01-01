package Entity;
import java.awt.*;
import UI.Renderable;
import java.util.*;
import createGrid.GridPosition;
import Enum.Direction;

public final class Snake implements Renderable{
    private static final Color HEAD_COLOR = new Color(52, 211, 153);
    private static final Color BODY_COLOR = new Color(22, 163, 74);
    private static final Color EYE_COLOR = new Color(12, 15, 20);

    private final Deque<GridPosition> body = new ArrayDeque<>();
    private final Set<GridPosition> occupiedCells = new HashSet<>();
    private final Deque<Direction> inputQueue = new ArrayDeque<>();
    private final int maxInput;
    private Direction direction = Direction.RIGHT;

    public Snake(int maxInput){
        this.maxInput = maxInput;
    }

    public void reset(GridPosition spawnHead, int firstLength, Direction initialDirection){
        body.clear();
        occupiedCells.clear();
        inputQueue.clear();
        this.direction = initialDirection;

        //Loop return the inital length and position of the snake
        for (int i = 0; i < firstLength; i++){
            //Inital direction is right so dx = 1, dy = 0
            int snakeX = spawnHead.getX() - initialDirection.getDirectionX() * i;
            int snakeY = spawnHead.getY() - initialDirection.getDirectionY() * i;
            GridPosition seg = new GridPosition(snakeX, snakeY);
            body.addLast(seg);
            occupiedCells.add(seg);
        }
    }

    public void queueDirection(Direction dr){
        if (dr == null || inputQueue.size() >= maxInput){
            return;
        }
        Direction lastInput = inputQueue.isEmpty() ? direction : inputQueue.peekLast();
        if (dr == lastInput || dr.isOpposite(lastInput)){
            return;
        }
        inputQueue.addLast(dr);
    }

    public void executeNextDirection(){
        if (!inputQueue.isEmpty()){
            direction = inputQueue.pollFirst();
        }
    }

    public GridPosition computeNextHead(int cols, int rows) {
        return body.peekFirst().moveWrapped(direction, cols, rows);
    }

    public boolean checkCollideWithSelf(GridPosition nextHead, boolean willGrow){
        GridPosition tailSnake = body.peekLast();
        return occupiedCells.contains(nextHead)  && (willGrow || !nextHead.equals(tailSnake));
    }

    public void resetSnake(GridPosition nextHead, boolean grow){
        //Delete the tail before adds the new head so the occuipiedCells always = body
        if (!grow){
            GridPosition removeTail = body.removeLast();
            occupiedCells.remove(removeTail);
        }
        body.addFirst(nextHead);
        occupiedCells.add(nextHead);
    }

    public void forceDirection(Direction dir){
        if  (dir != null){
            this.direction = dir;
            this.inputQueue.clear();
        }
    }

    public boolean occupies(GridPosition pos){
        return occupiedCells.contains(pos);
    }

    public Direction getDirection(){
        return direction;
    }

    public GridPosition getHead(){
        return body.peekFirst();
    }

    public int getLength(){
        return body.size();
    }

    @Override
    public void render(Graphics2D g, int tileSize){
        boolean isHead = true;
        for (GridPosition seg : body){
            int px = seg.getX() * tileSize;
            int py = seg.getY()  * tileSize;
            if (isHead){
                g.setColor(HEAD_COLOR);
                g.fillRoundRect(px + 1, py + 1, tileSize - 2, tileSize - 2, 7, 7);
                drawEyes(g, px, py);
                isHead = false;
            }  else {
                g.setColor(BODY_COLOR);
                g.fillRoundRect(px + 2, py + 2, tileSize - 4, tileSize - 4, 5, 5);
            }
        }
    }

    private void drawEyes(Graphics2D g, int px, int py){
        g.setColor(EYE_COLOR);
        switch(direction){
            case RIGHT:
                g.fillOval(px + 13, py + 4, 4, 4);
                g.fillOval(px + 13, py + 12, 4, 4);
                break;
            case LEFT:
                g.fillOval(px + 3, py + 4, 4, 4);
                g.fillOval(px + 3, py + 12,  4, 4);
                break;
            case UP:
                g.fillOval(px + 4, py + 3, 4, 4);
                g.fillOval(px + 12, py + 3, 4, 4);
                break;
            case DOWN:
                g.fillOval(px + 4, py + 13, 4, 4);
                g.fillOval(px + 12, py + 13, 4, 4);
                break;
        }
    }

}
