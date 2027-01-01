package GameMain;

public class GameConfig {
    public static final int TILE_SIZE = 20;
    public static final int GRID_COLS = 36;
    public static final int GRID_ROWS = 24;
    public static final int BOARD_WIDTH = GRID_COLS * TILE_SIZE;
    public static final int BOARD_HEIGHT = GRID_ROWS * TILE_SIZE;
    public static final int HUD_HEIGHT = 44;

    //Snake and Apple
    public static final int INITIAL_SNAKE_LENGTH = 3;
    public static final int MAX_INPUT = 2;  //Dùng để chống input lag khi nhấn đồng thời 2 phím
    public static final double SPEED_INCREMENT = 0.3;
    public static final double MAX_TICK_RATE = 22.0;
    public static final int MAX_STEPS_PER_FRAME = 10;

    public static final int CARD_WIDTH = 400;
    public static final int CARD_HEIGHT = 280;
    public static final int CARD_X = (BOARD_WIDTH - CARD_WIDTH) / 2;    //Center
    public static final int CARD_Y = HUD_HEIGHT + (BOARD_HEIGHT - CARD_HEIGHT) / 2;

    public static final double REVIVE_LEVEL_CHANCE = 1.0;
    public static final double REVIVE_SPAWN_CHANCE = 1.0;
    public static final int REVIVE_BLINK_TICKS = 20;

    private GameConfig(){

    }

}
