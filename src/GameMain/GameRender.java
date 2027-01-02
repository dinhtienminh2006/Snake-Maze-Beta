package GameMain;
import java.awt.*;

import Entity.ReviveCharm;
import ReplaySystem.GameModeSystem;
import UI.*;
import java.util.*;
import java.util.List;
import Enum.GameState;
import Leveling.*;

import static UI.ColorConstant.*;

public class GameRender {
    private static final Color BACKGROUND_HUD = new Color(12, 15, 20);
    private static final Color BACKGROUND_BOARD = new Color(18,  22, 28);
    private static final Color GRID_LINE =  new Color(28, 34, 43);
    private static final Color OVERLAY_DIM = new Color(0, 0, 0, 175);
    private static final Color CARD_BG = new Color(24, 30, 40);
    private static final Color CARD_BORDER = new Color(71, 85, 105);
    private static final Color TITLE_GREEN = new Color(52, 211, 153);
    private static final Color MUTED_TEXT = new Color(148, 163, 184);

    private static final Font FONT_HUD = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    private static final Font FONT_TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 30);
    private static final Font FONT_SUB = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
    private static final Font FONT_STATS = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    private static final Font FONT_INFO = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    private static final Font FONT_HINT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

    private static final Color WARN_YELLOW = new Color(250, 204, 21);
    private static final Color ERROR_RED = new Color(248, 113, 113);
    private static final Color INFO_BLUE = new Color(125, 211, 252);
    private static final Color SOFT_RED = new Color(252, 165, 165);

    private final List<Renderable> renderQueue = new ArrayList<>();

    public void render(Graphics2D g, GameEngine engine, int currentFps) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawHud(g, engine, currentFps);

        Graphics2D boardG = (Graphics2D) g.create(0, GameConfig.HUD_HEIGHT, GameConfig.BOARD_WIDTH, GameConfig.BOARD_HEIGHT);
        try {
            boardG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawBoard(boardG, engine);
        } finally {
            boardG.dispose();
        }

        if (engine.getState() != GameState.PLAYING) {
            drawOverlay(g, engine);
        }
    }

    private void drawHud(Graphics2D g, GameEngine engine, int currentFps) {
        g.setColor(BACKGROUND_HUD);
        g.fillRect(0, 0, GameConfig.BOARD_WIDTH, GameConfig.HUD_HEIGHT);
        g.setColor(new Color(45, 55, 72));
        g.drawLine(0, GameConfig.HUD_HEIGHT - 1, GameConfig.BOARD_WIDTH, GameConfig.HUD_HEIGHT - 1);

        g.setFont(FONT_HUD);
        FontMetrics fm = g.getFontMetrics();
        int baselineY = (GameConfig.HUD_HEIGHT - fm.getHeight()) / 2 + fm.getAscent();

        int x = 16;
        LevelMap level = engine.getCurrentLevel();
        String fpsText = "FPS: " + currentFps;
        Color fpsColor = currentFps >= 50
                ? FPS_GREATER_THAN_50
                : (currentFps >= 30 ? FPS_GREATER_THAN_THIRTY : FPS_LOWER_THAN_THIRTY);
        int fpsX = GameConfig.BOARD_WIDTH - 16 - fm.stringWidth(fpsText);
        g.setColor(fpsColor);
        g.drawString(fpsText, fpsX, baselineY);

        String tpsText = String.format("TPS: %.1f", engine.getCurrentTickRate());
        int tpsX = fpsX - 16 - fm.stringWidth(tpsText);
        g.setColor(new Color(125, 211, 252));
        g.drawString(tpsText, tpsX, baselineY);

        if (engine.isHasReviveCharm()) {
            int iconSize = 20;
            int charmX = tpsX - 16 - iconSize;
            int charmY = (GameConfig.HUD_HEIGHT - iconSize) / 2;
            ReviveCharm.drawIcon(g, charmX, charmY, iconSize);
        }

        if (engine.getMode() == GameModeSystem.REPLAY){
            String badge = String.format("REPLAY • %.1fx", engine.getReplaySpeedMultiplier());
            g.setColor(new Color(125, 211, 252));
            g.drawString(badge, x, baselineY);
            x += fm.stringWidth(badge) + 18;

            String info = "Level " + (engine.getCurrentLevelIndx() + 1) + " • " + level.getMapName();
            g.setColor(MUTED_TEXT);
            g.drawString(info, x, baselineY);
            x += fm.stringWidth(info) + 18;

            String tickText = "Tick: " + engine.getTickCount() + "/" + engine.getReplayTargetTick();
            g.setColor(new Color(250, 204, 21));
            g.drawString(tickText, x, baselineY);
            x += fm.stringWidth(tickText) + 18;

            g.setColor(Color.WHITE);
            g.drawString("Points: " + engine.getScore(), x, baselineY);
        } else {
            String levelText = "lEVEL " + (engine.getCurrentLevelIndx() + 1) + "/" + engine.getTotalLevels() + " • " + level.getMapName();
            g.setColor(MUTED_TEXT);
            g.drawString(levelText, x, baselineY);
            x += fm.stringWidth(levelText) + 18;

            String appleText = "Apple: " + engine.getAppleInLevel() + "/" + level.getTargetApple();
            g.setColor(APPLE_COUNT_TEXT);
            g.drawString(appleText, x, baselineY);
            x += fm.stringWidth(appleText) + 16;

            String scoreText = "Points: " + engine.getScore();
            g.setColor(Color.WHITE);
            g.drawString(scoreText, x, baselineY);
            x += fm.stringWidth(scoreText) + 16;

            String bestText = "Your Record: " + engine.getTotalScore();
            g.setColor(YOUR_BEST_TEXT);
            g.drawString(bestText, x, baselineY);
        }
    }

    private void drawBoard(Graphics2D g, GameEngine engine) {
        g.setColor(BACKGROUND_BOARD);
        g.fillRect(0, 0, GameConfig.BOARD_WIDTH, GameConfig.BOARD_HEIGHT);

        g.setColor(GRID_LINE);
        for (int c = 1; c < GameConfig.GRID_COLS; c++) {
            int lx = c * GameConfig.TILE_SIZE;
            g.drawLine(lx, 0, lx, GameConfig.BOARD_HEIGHT);
        }
        for (int r = 1; r < GameConfig.GRID_ROWS; r++) {
            int ly = r * GameConfig.TILE_SIZE;
            g.drawLine(0, ly, GameConfig.BOARD_WIDTH, ly);
        }

        renderQueue.clear();
        renderQueue.addAll(engine.getCurrentLevel().getObstacles());
        renderQueue.addAll(engine.getCurrentLevel().getPortal());
        if (engine.getCurrentFood() != null) {
            renderQueue.add(engine.getCurrentFood());
        }
        if (engine.getActiveReviveCharm() != null){
            renderQueue.add(engine.getActiveReviveCharm());
        }

        for (Renderable entity : renderQueue) {
            entity.render(g, GameConfig.TILE_SIZE);
        }

        int blinkTicks = engine.getReviveBlinkTicks();
        if (blinkTicks > 0 && blinkTicks % 2 == 0){
            Composite oldComposite = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.30f));
            try{
                engine.getSnake().render(g, GameConfig.TILE_SIZE);
            } finally {
                g.setComposite(oldComposite);
            }
        } else {
            engine.getSnake().render(g, GameConfig.TILE_SIZE);
        }

        if (engine.getMode() == GameModeSystem.REPLAY && engine.getState() == GameState.PLAYING){
            String hint = "P/Space: Stop  •  1-4: Speed (0.5x–4x)  •  R: Replay  •  L: DS  •  ESC: Exit";
            g.setFont(FONT_HINT);
            FontMetrics hfm = g.getFontMetrics();
            int pw = hfm.stringWidth(hint) + 20;
            int px = (GameConfig.BOARD_WIDTH - pw) / 2;
            int py = GameConfig.BOARD_HEIGHT - 28;
            g.setColor(new Color(12, 15, 20, 200));
            g.fillRoundRect(px, py, pw, 22, 10, 10);
            g.setColor(MUTED_TEXT);
            g.drawString(hint, px + 10, py + 15);
        }
    }

    private void drawOverlay(Graphics2D g2, GameEngine engine) {
        g2.setColor(OVERLAY_DIM);
        g2.fillRect(0, GameConfig.HUD_HEIGHT, GameConfig.BOARD_WIDTH, GameConfig.BOARD_HEIGHT);

        g2.setColor(CARD_BG);
        g2.fillRoundRect(
                GameConfig.CARD_X,
                GameConfig.CARD_Y,
                GameConfig.CARD_WIDTH,
                GameConfig.CARD_HEIGHT,
                18,
                18
        );
        g2.setColor(CARD_BORDER);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(
                GameConfig.CARD_X,
                GameConfig.CARD_Y,
                GameConfig.CARD_WIDTH,
                GameConfig.CARD_HEIGHT,
                18,
                18
        );

        int cx = GameConfig.BOARD_WIDTH / 2;
        int cy = GameConfig.CARD_Y;
        int infoY = cy + 144;
        int hintY = cy + 262; // Matches GameConfig.CARD_HEIGHT = 280 and two button rows

        boolean isReplay = engine.getMode() == GameModeSystem.REPLAY;
        LevelMap level = engine.getCurrentLevel();
        int levelNum = engine.getCurrentLevelIndx() + 1;
        int totalLevels = engine.getTotalLevels();

        switch (engine.getState()) {
            case START:
                drawCentered(g2, "SNAKE GAME", cx, cy + 54, FONT_TITLE, TITLE_GREEN);
                drawCentered(g2, "Move: Arrow Keys or W / A / S / D", cx, cy + 86, FONT_SUB, Color.LIGHT_GRAY);
                drawCentered(g2, "Red Apple: +1  |  Golden Apple: +3", cx, cy + 114, FONT_STATS, WARN_YELLOW);
                drawCentered(g2, "Pause: P / ESC  •  " + totalLevels + " Levels", cx, infoY, FONT_INFO, MUTED_TEXT);
                drawCentered(g2, "Press Enter / Space to start - L: Replay List", cx, hintY, FONT_HINT, MUTED_TEXT);
                break;

            case PAUSED: {
                String title = isReplay ? "REPLAY PAUSED" : "PAUSED";
                String stats = isReplay
                        ? "Score: " + engine.getScore() + "  |  Tick: " + engine.getTickCount() + "/" + engine.getReplayTargetTick()
                        : "Score: " + engine.getScore() + "  |  Best: " + engine.getTotalScore();
                String defaultInfo = "Apples: " + engine.getAppleInLevel() + "/" + level.getTargetApple();
                String hint = isReplay
                        ? "P / Space: Resume  •  R: Restart  •  ESC: Exit"
                        : "Press P / ESC / Enter / Space to resume";

                drawCentered(g2, title, cx, cy + 54, FONT_TITLE, WARN_YELLOW);
                drawCentered(g2, "Level " + levelNum + "/" + totalLevels + " - " + level.getMapName(), cx, cy + 86, FONT_SUB, Color.LIGHT_GRAY);
                drawCentered(g2, stats, cx, cy + 118, FONT_STATS, Color.WHITE);
                drawInfoOrReplayAlert(g2, engine, cx, infoY, defaultInfo, MUTED_TEXT);
                drawCentered(g2, hint, cx, hintY, FONT_HINT, MUTED_TEXT);
                break;
            }

            case LEVEL_CLEAR: {
                String title = isReplay ? "REPLAY ENDED" : "LEVEL " + levelNum + " CLEAR!";
                String sub = "Cleared map: " + level.getMapName();
                String stats = isReplay
                        ? "Score: " + engine.getScore() + "  |  Tick: " + engine.getTickCount() + "/" + engine.getReplayTargetTick()
                        : "Total Score: " + engine.getScore() + "  |  Best: " + engine.getTotalScore();
                String defaultInfo = isReplay
                        ? "Playback completed cleanly"
                        : "Next: Level " + (levelNum + 1) + " - " + engine.getNextLevelName();
                Color defaultInfoColor = isReplay ? TITLE_GREEN : INFO_BLUE;
                String hint = isReplay
                        ? "R: Restart  •  L: Replay List  •  ESC: Exit"
                        : "Press Enter / Space for the next level";

                drawCentered(g2, title, cx, cy + 54, FONT_TITLE, TITLE_GREEN);
                drawCentered(g2, sub, cx, cy + 86, FONT_SUB, Color.LIGHT_GRAY);
                drawCentered(g2, stats, cx, cy + 118, FONT_STATS, Color.WHITE);
                drawInfoOrReplayAlert(g2, engine, cx, infoY, defaultInfo, defaultInfoColor);
                drawCentered(g2, hint, cx, hintY, FONT_HINT, MUTED_TEXT);
                break;
            }

            case GAME_OVER: {
                String title = isReplay ? "REPLAY ENDED" : "GAME OVER";
                String stats = isReplay
                        ? "Score: " + engine.getScore() + "  |  Tick: " + engine.getTickCount() + "/" + engine.getReplayTargetTick()
                        : "Score: " + engine.getScore() + "  |  Best: " + engine.getTotalScore();
                String defaultInfo = "Level " + levelNum + "/" + totalLevels + " (" + level.getMapName() + ")";
                String hint = isReplay
                        ? "R: Restart  •  L: Replay List  •  ESC: Exit"
                        : "Press Enter / Space to retry this level";

                drawCentered(g2, title, cx, cy + 54, FONT_TITLE, ERROR_RED);
                drawCentered(g2, engine.getGameOverReason(), cx, cy + 86, FONT_SUB, SOFT_RED);
                drawCentered(g2, stats, cx, cy + 118, FONT_STATS, Color.WHITE);
                drawInfoOrReplayAlert(g2, engine, cx, infoY, defaultInfo, MUTED_TEXT);
                drawCentered(g2, hint, cx, hintY, FONT_HINT, MUTED_TEXT);
                break;
            }

            case VICTORY: {
                String title = isReplay ? "REPLAY VICTORY" : "VICTORY!";
                String sub = isReplay
                        ? "Finished map: " + level.getMapName()
                        : "You conquered all " + totalLevels + " levels!";
                String stats = isReplay
                        ? "Score: " + engine.getScore() + "  |  Tick: " + engine.getTickCount() + "/" + engine.getReplayTargetTick()
                        : "Total Score: " + engine.getScore() + "  |  Best: " + engine.getTotalScore();
                String defaultInfo = isReplay
                        ? "Playback completed cleanly"
                        : "Play again to beat your high score!";
                Color defaultInfoColor = isReplay ? TITLE_GREEN : MUTED_TEXT;
                String hint = isReplay
                        ? "R: Restart  •  L: Replay List  •  ESC: Exit"
                        : "Press Enter / Space to play from Level 1";

                drawCentered(g2, title, cx, cy + 54, FONT_TITLE, WARN_YELLOW);
                drawCentered(g2, sub, cx, cy + 86, FONT_SUB, Color.LIGHT_GRAY);
                drawCentered(g2, stats, cx, cy + 118, FONT_STATS, Color.WHITE);
                drawInfoOrReplayAlert(g2, engine, cx, infoY, defaultInfo, defaultInfoColor);
                drawCentered(g2, hint, cx, hintY, FONT_HINT, MUTED_TEXT);
                break;
            }

            default:
                break;
        }
    }

    private void drawInfoOrReplayAlert(Graphics2D g2,
                                       GameEngine engine,
                                       int centerX,
                                       int baselineY,
                                       String defaultInfo,
                                       Color defaultColor) {
        String text = defaultInfo;
        Color color = defaultColor;

        if (engine.getMode() == GameModeSystem.REPLAY) {
            String desync = engine.getReplayDesyncMessage();
            String warning = engine.getReplayWarning();

            // Priority: severe desync error (red) overrides compatibility warning (yellow)
            if (hasText(desync)) {
                text = desync;
                color = ERROR_RED;
            } else if (hasText(warning)) {
                text = "Warning: " + warning;
                color = WARN_YELLOW;
            }
        }

        int maxTextWidth = GameConfig.CARD_WIDTH - 32;
        String safeText = fitTextToWidth(g2, text, FONT_INFO, maxTextWidth);
        drawCentered(g2, safeText, centerX, baselineY, FONT_INFO, color);
    }

    private String fitTextToWidth(Graphics2D g2, String text, Font font, int maxWidth) {
        FontMetrics fm = g2.getFontMetrics(font);
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellipsisWidth = fm.stringWidth(ellipsis);
        if (ellipsisWidth >= maxWidth) {
            return ellipsis;
        }
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end)) + ellipsisWidth > maxWidth) {
            end--;
        }
        return text.substring(0, end).trim() + ellipsis;
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baselineY, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, centerX - fm.stringWidth(text) / 2, baselineY);
    }
}
