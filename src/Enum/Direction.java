package Enum;

public enum Direction {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1 ,0),
    RIGHT(1, 0);

    private final int directionX;
    private final int directionY;

    Direction(int directionX, int directionY){
        this.directionX = directionX;
        this.directionY = directionY;
    }
    public int getDirectionY() {
        return directionY;
    }

    public int getDirectionX() {
        return directionX;
    }

    public boolean isOpposite(Direction other){
        return other != null && this.directionX + other.directionX == 0 && this.directionY + other.directionY == 0;
    }
}
