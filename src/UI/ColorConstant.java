package UI;

import java.awt.Color;

public final class ColorConstant {
    private ColorConstant(){
        //prevent create object
    }

    //Background color
    public static final Color BACKGROUND_GAME_COLOR = new Color(18, 22, 28);

    //Button color
    public static final Color BASE_COLOR_OF_PRIMARYBUTTON = new Color(16, 185, 129);
    public static final Color HOVER_COLOR_OF_PRIMARYBUTTON = new Color(5,  150, 105);
    public static final Color PRESS_COLOR_OF_PRIMARYBUTTON = new Color(4, 120, 87);
    public static final Color BASE_COLOR_OF_SECONDBUTTON = new Color(71, 85, 105);
    public static final Color HOVER_COLOR_OF_SECONDBUTTON = new Color(100, 166, 139);
    public static final Color PRESS_COLOR_OF_SECONDBUTON = new Color(51, 65, 85);

    //Game Panel Attribute
    public static final Color APPLE_COUNT_TEXT = new Color(248,  113, 113);
    public static final Color YOUR_BEST_TEXT = new Color(250,  204, 21);
    public static final Color FPS_GREATER_THAN_50 = new Color(74,  222, 128);
    public static final Color FPS_LOWER_THAN_THIRTY = new Color(248, 113, 113);
    public static final Color FPS_GREATER_THAN_THIRTY = new Color(250, 204, 21);

    //Game Over
    public static final Color GAME_OVER_TEXT = new Color(248, 113, 113);
    public static final Color GAME_OVER_REASON = new Color(252, 165, 165);

}
