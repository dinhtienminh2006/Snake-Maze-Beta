package GameMain;
import javax.swing.*;
import Enum.GameState;
import Enum.Direction;
import Leveling.AppleSpawner;
import ReplaySystem.GameModeSystem;
import ReplaySystem.ReplayData;
import ReplaySystem.ReplayManagerDialog;
import ReplaySystem.ReplayRepository;
import UI.LevelSelectDialog;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.ActionEvent;

import static UI.ColorConstant.*;

public class GamePanel extends JPanel {
    //private final GameEngine engine;
    private final GameRender render;

    private final GameButton primaryButton;
    private final GameButton secondaryButton;
    private GameState states = null;

    private final GameButton replayButton;
    private final GameButton managerButton;

    private final GameEngine mainEngine;
    private final ReplayRepository replayRepository;
    private GameEngine replayEngine; // null khi đang ở chế độ chơi thường

    private GameModeSystem displayedMode = null;
    private GameState displayedState = null;
    private boolean displayedHasLastReplay = false;

    private final Timer gameTimer;
    private long lastFrameTimeNanos;
    private long lastFPSUpdateNanos;
    private int frameCount = 0;
    private int currentFps = 0;

    public GamePanel(GameEngine engine, GameRender render, ReplayRepository replayRepository) {
        this.mainEngine = engine;
        this.render = render;
        this.replayRepository = replayRepository;

        this.replayButton = new GameButton("Watch Replay", new Color(37, 99, 235), new Color(59, 130, 246), Color.WHITE);
        this.replayButton.setFocusable(false);
        this.replayButton.setVisible(false);
        this.replayButton.addActionListener(e -> handleReplayButton());
        add(this.replayButton);

        this.managerButton = new GameButton("Replay List", new Color(51, 65, 85), new Color(71, 85, 105), Color.WHITE);
        this.managerButton.setFocusable(false);
        this.managerButton.setVisible(false);
        this.managerButton.addActionListener(e -> handleManagerButton());
        add(this.managerButton);

        setPreferredSize((new Dimension(GameConfig.BOARD_WIDTH, GameConfig.BOARD_HEIGHT + GameConfig.HUD_HEIGHT)));
        setBackground(BACKGROUND_GAME_COLOR);
        setLayout(null);
        setDoubleBuffered(true);

        primaryButton = new GameButton("Start", BASE_COLOR_OF_PRIMARYBUTTON, HOVER_COLOR_OF_PRIMARYBUTTON, PRESS_COLOR_OF_PRIMARYBUTTON);
        secondaryButton = new GameButton("Play level 1", BASE_COLOR_OF_SECONDBUTTON, HOVER_COLOR_OF_SECONDBUTTON, PRESS_COLOR_OF_SECONDBUTON);

        primaryButton.addActionListener(e -> handlePrimaryButton());
        secondaryButton.addActionListener(e -> handleSecondaryButton());

        add(primaryButton);
        add(secondaryButton);

        setupKeybind();
        syncButtonIfStateChanged();
        resetFrameClock();

        long now = System.nanoTime();
        lastFrameTimeNanos = now;
        lastFPSUpdateNanos = now;
        gameTimer = new Timer(16, e -> onFrameTick());
        gameTimer.start();
    }

    private void setupKeybind() {
        InputMap inputM = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionM = getActionMap();

        bindDirection(inputM, actionM, KeyEvent.VK_UP, "UP", Direction.UP);
        bindDirection(inputM, actionM, KeyEvent.VK_W, "W", Direction.UP);
        bindDirection(inputM, actionM, KeyEvent.VK_DOWN, "DOWN", Direction.DOWN);
        bindDirection(inputM, actionM, KeyEvent.VK_S, "S", Direction.DOWN);
        bindDirection(inputM, actionM, KeyEvent.VK_LEFT, "LEFT", Direction.LEFT);
        bindDirection(inputM, actionM, KeyEvent.VK_A, "A", Direction.LEFT);
        bindDirection(inputM, actionM, KeyEvent.VK_RIGHT, "RIGHT", Direction.RIGHT);
        bindDirection(inputM, actionM, KeyEvent.VK_D, "D", Direction.RIGHT);

        bindAction(inputM, actionM, KeyEvent.VK_P, "PAUSE_P", () -> {
            getActiveEngine().togglePause();
            resetFrameClock();
            syncButtonIfStateChanged();
            repaint();
        });
        bindAction(inputM, actionM, KeyEvent.VK_ESCAPE, "PAUSE_ESC", () -> {
            if (isViewingReplay()) {
                exitReplayMode();
            } else {
                mainEngine.togglePause();
                resetFrameClock();
                syncButtonIfStateChanged();
                repaint();
            }
        });

        bindAction(inputM, actionM, KeyEvent.VK_SPACE, "SPACE", () -> {
            if (isViewingReplay()) {
                replayEngine.togglePause();
                resetFrameClock();
                syncButtonIfStateChanged();
                repaint();
            } else {
                handleConfirmKey();
            }
        });
        bindAction(inputM, actionM, KeyEvent.VK_ENTER, "ENTER", () -> {
            if (!isViewingReplay()) {
                handleConfirmKey();
            }
        });


        //1-4 (top row and numpad): adjust replay playback speed
        bindSpeedKey(inputM, actionM, "SPEED_05X", KeyEvent.VK_1, KeyEvent.VK_NUMPAD1, 0.5);
        bindSpeedKey(inputM, actionM, "SPEED_1X", KeyEvent.VK_2, KeyEvent.VK_NUMPAD2, 1.0);
        bindSpeedKey(inputM, actionM, "SPEED_2X", KeyEvent.VK_3, KeyEvent.VK_NUMPAD3, 2.0);
        bindSpeedKey(inputM, actionM, "SPEED_4X", KeyEvent.VK_4, KeyEvent.VK_NUMPAD4, 4.0);


        //R: restart current replay from tick 0
        bindAction(inputM, actionM, KeyEvent.VK_R, "REPLAY_RESTART", () -> {
            if (isViewingReplay()) {
                replayEngine.restartReplay();
                resetFrameClock();
                syncButtonIfStateChanged();
                repaint();
            }
        });

        //L: open replay manager
        bindAction(inputM, actionM, KeyEvent.VK_L, "REPLAY_LIST", () -> {
            if (isViewingReplay() || mainEngine.getState() != GameState.PLAYING) {
                openReplayManager();
            }
        });
    }

    private void bindDirection(InputMap im, ActionMap am, int keyCode, String name, Direction dir) {
        bindAction(im, am, keyCode, "DIR_" + name, () -> {
            if (!isViewingReplay()) {
                mainEngine.queueDirection(dir);
            }
        });
    }

    private void bindAction(InputMap im, ActionMap am, int keyCode, String keyName, Runnable action) {
        im.put(KeyStroke.getKeyStroke(keyCode, 0), keyName);
        am.put(keyName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private void bindSpeedKey(InputMap inputMap, ActionMap actionMap, String actionName,
                              int mainKey, int numpadKey, double speedMultiplier) {
        inputMap.put(KeyStroke.getKeyStroke(mainKey, 0), actionName);
        inputMap.put(KeyStroke.getKeyStroke(numpadKey, 0), actionName);
        actionMap.put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isViewingReplay()) {
                    replayEngine.setReplaySpeedMultiplier(speedMultiplier);
                    repaint();
                }
            }
        });
    }

    private void handleConfirmKey() {
        //Block normal confirm shortcut while viewing a replay
        if (isViewingReplay()) {
            return;
        }
        if (mainEngine.getState() != GameState.PLAYING) {
            handlePrimaryAction();
        }
    }

    private void handlePrimaryAction() {
        switch (mainEngine.getState()) {
            case START:
                openLevelSelect();
                return;
            case PAUSED:
                mainEngine.startOrResume();
                break;
            case LEVEL_CLEAR:
                mainEngine.nextLevel();
                break;
            case GAME_OVER:
                mainEngine.retryCurrentLevel();
                break;
            case VICTORY:
                mainEngine.restartFromFirstLevel();
                break;
            default:
                return;
        }
        resetFrameClock();
        syncButtonIfStateChanged();
        repaint();
    }

    private void resetFrameClock() {
        lastFrameTimeNanos = System.nanoTime();
    }

    private void onFrameTick() {
        long now = System.nanoTime();
        double dt = (now - lastFrameTimeNanos) / 1_000_000_000.0;
        lastFrameTimeNanos = now;

        GameEngine active = getActiveEngine();
        active.update(dt);
        syncButtonIfStateChanged();
        repaint();
    }

    private void watchLastReplay() {
        ReplayData last = mainEngine.getLastReplay();
        if (last != null) {
            enterReplayMode(last);
        }
    }

    private void openReplayManager() {
        //Paused if we are seeing the infront replay
        if (isViewingReplay() && replayEngine.getState() == GameState.PLAYING) {
            replayEngine.togglePause();
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        ReplayManagerDialog dialog = new ReplayManagerDialog(
                owner, replayRepository, mainEngine.getLevels(), mainEngine.getRulesVersion());
        dialog.setVisible(true);

        resetFrameClock();
        requestFocusInWindow();

        ReplayData chosen = dialog.getSelectedReplay();
        if (chosen != null) {
            enterReplayMode(chosen);
        } else {
            syncButtonIfStateChanged();
            repaint();
        }
    }

    private void enterReplayMode(ReplayData data) {
        GameEngine engineForReplay = new GameEngine(mainEngine.getLevels(), new AppleSpawner(), null);
        engineForReplay.startReplay(data);
        this.replayEngine = engineForReplay;
        resetFrameClock();
        syncButtonIfStateChanged();
        repaint();
    }

    private void exitReplayMode() {
        this.replayEngine = null;
        resetFrameClock();
        syncButtonIfStateChanged();
        repaint();
    }

    private void handlePrimaryButton() {
        GameEngine active = getActiveEngine();
        if (isViewingReplay()) {
            if (active.getState() == GameState.PAUSED) {
                active.startOrResume();
            } else if (active.getState() != GameState.PLAYING) {
                active.restartReplay();
            } else {
                return;
            }
            resetFrameClock();
            syncButtonIfStateChanged();
            repaint();
        } else {
            handlePrimaryAction();
        }
    }
    private void handleSecondaryButton() {
        if (isViewingReplay()) {
            openReplayManager();
            return;
        }
        switch (mainEngine.getState()) {
            case START:
                storyModeComingSoon();
                break;
            case GAME_OVER:
                mainEngine.restartFromFirstLevel();
                resetFrameClock();
                syncButtonIfStateChanged();
                repaint();
                break;
            default:
                break;
        }
    }

    private void handleReplayButton() {
        if (isViewingReplay()) {
            if (replayEngine.getState() == GameState.PAUSED) {
                replayEngine.restartReplay();
            } else {
                exitReplayMode();
            }
        } else {
            watchLastReplay();
        }
        resetFrameClock();
        syncButtonIfStateChanged();
        repaint();
    }

    private void handleManagerButton() {
        if (isViewingReplay() && replayEngine.getState() == GameState.PAUSED) {
            exitReplayMode();
        } else {
            openReplayManager();
        }
    }

    private void syncButtonIfStateChanged() {
        GameEngine active = getActiveEngine();
        GameModeSystem currentMode = active.getMode();
        GameState currentState = active.getState();
        boolean hasLast = mainEngine.getLastReplay() != null;

        if (currentMode == displayedMode && currentState == displayedState && hasLast == displayedHasLastReplay) {
            return;
        }
        displayedMode = currentMode;
        displayedState = currentState;
        displayedHasLastReplay = hasLast;

        int cx = GameConfig.BOARD_WIDTH / 2;
        int cy = GameConfig.CARD_Y;
        int row1Y = cy + 160;
        int row2Y = cy + 204;
        int h1 = 36;
        int h2 = 34;
        int singleX = cx - 105;
        int leftX = cx - 176;
        int rightX = cx + 6;

        primaryButton.setVisible(false);
        secondaryButton.setVisible(false);
        replayButton.setVisible(false);
        managerButton.setVisible(false);

        if (currentMode == GameModeSystem.REPLAY) {
            switch (currentState) {
                case PAUSED:
                    showBtn(primaryButton, "Continue", singleX, row1Y, 210, h1);
                    showBtn(replayButton, "Watch Again", leftX, row2Y, 170, h2);
                    showBtn(managerButton, "Quit", rightX, row2Y, 170, h2);
                    break;
                case GAME_OVER:
                case LEVEL_CLEAR:
                case VICTORY:
                    showBtn(primaryButton, "Watch Again", leftX, row1Y, 170, h1);
                    showBtn(secondaryButton, "DS Replay", rightX, row1Y, 170, h1);
                    showBtn(replayButton, "Quit", singleX, row2Y, 210, h2);
                    break;
                default:
                    break;
            }
            return;
        }

        switch (currentState) {
            case START:
                showBtn(primaryButton, "Normal Level", leftX, row1Y, 170, h1);
                showBtn(managerButton, "Replay List", singleX, row2Y, 210, h2);
                showBtn(secondaryButton, "Story Mode", rightX, row1Y, 170, h1);
                break;
            case PAUSED:
                showBtn(primaryButton, "Tiếp tục", singleX, row1Y, 210, h1);
                showBtn(managerButton, "DS Replay", singleX, row2Y, 210, h2);
                break;
            case LEVEL_CLEAR:
                showBtn(primaryButton, "Màn tiếp theo", singleX, row1Y, 210, h1);
                if (hasLast) {
                    showBtn(replayButton, "Xem lại", leftX, row2Y, 170, h2);
                    showBtn(managerButton, "DS Replay", rightX, row2Y, 170, h2);
                } else {
                    showBtn(managerButton, "DS Replay", singleX, row2Y, 210, h2);
                }
                break;
            case GAME_OVER:
                showBtn(primaryButton, "Chơi lại màn này", leftX, row1Y, 170, h1);
                showBtn(secondaryButton, "Chơi từ màn 1", rightX, row1Y, 170, h1);
                if (hasLast) {
                    showBtn(replayButton, "Xem lại", leftX, row2Y, 170, h2);
                    showBtn(managerButton, "DS Replay", rightX, row2Y, 170, h2);
                } else {
                    showBtn(managerButton, "DS Replay", singleX, row2Y, 210, h2);
                }
                break;
            case VICTORY:
                showBtn(primaryButton, "Chơi từ màn 1", singleX, row1Y, 210, h1);
                if (hasLast) {
                    showBtn(replayButton, "Xem lại", leftX, row2Y, 170, h2);
                    showBtn(managerButton, "DS Replay", rightX, row2Y, 170, h2);
                } else {
                    showBtn(managerButton, "DS Replay", singleX, row2Y, 210, h2);
                }
                break;
            default:
                break;
        }
    }

    private void showBtn(GameButton button, String text, int x, int y, int w, int h){
        button.setText(text);
        button.setBounds(x, y, w, h);
        button.setVisible(true);
    }

    private void openLevelSelect(){
        Window user = SwingUtilities.getWindowAncestor(this);
        LevelSelectDialog dialog = new LevelSelectDialog(user, mainEngine.getLevels());
        dialog.setVisible(true);

        resetFrameClock();
        requestFocusInWindow();

        int chooseLevel = dialog.getSelectedLevelIndex();
        if (chooseLevel >= 0){
            mainEngine.startLevel(chooseLevel);
        }
        syncButtonIfStateChanged();
        repaint();
    }

    private void storyModeComingSoon(){
        Window user = SwingUtilities.getWindowAncestor(this);
        JOptionPane.showMessageDialog(user, "Story Mode currently in developing", "Story Mode", JOptionPane.INFORMATION_MESSAGE);
        resetFrameClock();
        requestFocusInWindow();
    }

    private void updateFpsCounter() {
        frameCount++;
        long now = System.nanoTime();
        long elapsed = now - lastFPSUpdateNanos;
        if (elapsed >= 500_000_000L) {
            currentFps = (int) Math.round(frameCount * 1_000_000_000.0 / elapsed);
            frameCount = 0;
            lastFPSUpdateNanos = now;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        updateFpsCounter();

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            render.render(g2, getActiveEngine(), currentFps);
        } finally {
            g2.dispose();
        }
        Toolkit.getDefaultToolkit().sync();
    }

    private GameEngine getActiveEngine(){
        return replayEngine != null ? replayEngine : mainEngine;
    }

    private boolean isViewingReplay(){
        return replayEngine != null;
    }
}

