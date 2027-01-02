package GameMain;

import Entity.*;
import Leveling.AppleSpawner;
import Leveling.LevelMap;
import Enum.GameState;
import Entity.Snake;
import ReplaySystem.*;
import UI.FoodClass;

import java.io.IOException;
import java.util.*;
import Enum.Direction;
import createGrid.GridPosition;

public class GameEngine {
    private static final long REVIVE_RNG_SALT = 0x5EED_C4A7_1F2B_9D3AL;

    private final List<LevelMap> levels;
    private final AppleSpawner appleSpawner;
    private final Snake snake;

    private GameState state = GameState.START;
    private int currentLevelIndx = 0;
    private LevelMap currentLevel;
    private FoodClass currentFood;

    private int score = 0;
    private int levelStartScore = 0;
    private int totalScore = 0;
    private int appleInLevel = 0;
    private double currentTickRate = 10.0;
    private double moveAccumulator =  0.0;
    private String gameOverReason = "";         //Lose becuase touch yourself or touch the obstacle

    private boolean willEat = false;

    private Random charm = new Random();
    private boolean reviveEligibleThisLevel = false;
    private boolean reviveSpawnedThisLevel = false;
    private ReviveCharm activeReviveCharm = null;
    private boolean hasReviveCharm = false;
    private int reviveBlinkTicks = 0;

    private final ReplayRepository replayRepository;
    private final Recorder recorder = new Recorder();
    private final ReplayPlayer player = new ReplayPlayer();
    private final Random seedGenerator = new Random();
    private final String ruleVersion = buildRuleVersion();

    private GameModeSystem mode = GameModeSystem.NORMAL;
    private int tickCount = 0;
    private double replaySpeedMultiplier = 1.0;
    private ReplayData lastReplay;
    private ReplayData activeReplay;
    private String replayWarning = "";
    private String replayDesynMess = "";

    public GameEngine(List<LevelMap> levels, AppleSpawner appleSpawner, ReplayRepository replayRepository){
        if (levels == null || levels.isEmpty()){
            throw new IllegalArgumentException("The level list should have some level");
        }
        this.levels = Collections.unmodifiableList(levels);
        this.appleSpawner =  appleSpawner;
        this.replayRepository = replayRepository;
        this.snake = new Snake(GameConfig .MAX_INPUT);
        loadLevel(0, true);
        this.state = GameState.START;
    }

    public static String buildRuleVersion(){
        return String.format(Locale.ROOT,
                "snake-r3|sz=%dx%d|len=%d|inc=%.4f|max=%.4f|gold=%.4f|r=%d|g=%d|revE=%.4f|revS=%.4f|revB=%d",
                GameConfig.GRID_COLS, GameConfig.GRID_ROWS, GameConfig.INITIAL_SNAKE_LENGTH,
                GameConfig.SPEED_INCREMENT, GameConfig.MAX_TICK_RATE,
                AppleSpawner.GOLDEN_APPLE_CHANCE, Apple.SCORE, GoldenApple.SCORE,
                GameConfig.REVIVE_LEVEL_CHANCE,
                GameConfig.REVIVE_SPAWN_CHANCE,
                GameConfig.REVIVE_BLINK_TICKS);
    }

    public void queueDirection(Direction direction){
        if (mode == GameModeSystem.NORMAL && state == GameState.PLAYING){
            snake.queueDirection(direction);
        }
    }

    public void startOrResume(){
        if (state == GameState.START || state == GameState.PAUSED){
            moveAccumulator = 0.0;
            state = GameState.PLAYING;
        }
    }

    public void startLevel(int levelIdx){
        if (levelIdx < 0 || levelIdx >= levels.size()){
            throw new IllegalArgumentException("Invalid level index: " + levelIdx);
        }
        loadLevel(levelIdx, true);
        if (currentFood != null){
            state = GameState.PLAYING;
        }
    }

    public void togglePause(){
        if (state == GameState.PLAYING){
            state = GameState.PAUSED;
        } else if (state == GameState.PAUSED){
            moveAccumulator = 0.0;
            state = GameState.PLAYING;
        }
    }

    public void nextLevel(){
        if (state == GameState.LEVEL_CLEAR){
            loadLevel(currentLevelIndx + 1,  false);
            state = GameState.PLAYING;
        }
    }

    public void retryCurrentLevel(){
        if (state == GameState.GAME_OVER){
            score = levelStartScore;
            loadLevel(currentLevelIndx, false);
            state = GameState.PLAYING;
        }
    }

    public void restartFromFirstLevel(){
        loadLevel(0, true);
        state = GameState.PLAYING;
    }

    public void update(double deltaSeconds){
        if (state != GameState.PLAYING){
            return;
        }
        double clampedDt = Math.min(Math.max(deltaSeconds, 0.0), 0.1);
        if (mode == GameModeSystem.REPLAY){
            clampedDt *= replaySpeedMultiplier;
        }
        moveAccumulator += clampedDt;
        double stepInterval = 1.0 / currentTickRate;

        int stepsThisFrame = 0;
        while (moveAccumulator >= stepInterval && state == GameState.PLAYING && stepsThisFrame < GameConfig.MAX_STEPS_PER_FRAME){
            moveAccumulator -= stepInterval;
            step();
            stepsThisFrame++;
        }
        if (stepsThisFrame >= GameConfig.MAX_STEPS_PER_FRAME){
            moveAccumulator = Math.min(moveAccumulator, stepInterval);
        }
    }

    private void step(){
        //Tick-based blink countdown so replay pause and speed scaling stay deterministic
        if (reviveBlinkTicks > 0){
            reviveBlinkTicks--;
        }

        if (mode == GameModeSystem.NORMAL){
            snake.executeNextDirection();
            recorder.recording(tickCount, snake.getDirection());
        } else {
            Direction replayDir = player.pollDirectionAt(tickCount);
            if (replayDir != null){
                snake.forceDirection((replayDir));
            }
        }

        GridPosition nextHead = snake.computeNextHead(GameConfig.GRID_COLS, GameConfig.GRID_ROWS);
        GridPosition portalExit = currentLevel.getPortalDestination(nextHead);
        if (portalExit != null){
            nextHead = portalExit;
        }

        if (currentLevel.hasObstacleAt(nextHead)){
            tickCount++;
            if (hasReviveCharm){
                triggerRevive();
                return;
            }
            triggerGameOver("You Die");
            return;
        }

        boolean willEat = false;
        if (currentFood != null && currentFood.collidesWith(nextHead)){
            willEat = true;
        }
        if (snake.checkCollideWithSelf(nextHead, willEat)){
            tickCount++;
            if (hasReviveCharm){
                triggerRevive();
                return;
            }
            triggerGameOver("You eat yourself!!!");
            return;
        }

        snake.resetSnake(nextHead, willEat);
        tickCount++;

        if (activeReviveCharm != null && activeReviveCharm.collidesWith(nextHead)){
            hasReviveCharm = true;
            activeReviveCharm = null;
        }

        if (willEat){
            score += currentFood.getScoreValue();
            appleInLevel++;
            if (mode == GameModeSystem.NORMAL && score > totalScore){
                totalScore = score;
            }
            if (appleInLevel >= currentLevel.getTargetApple()){
                triggerLevelCleared();
                return;
            }
            currentTickRate = Math.min(GameConfig.MAX_TICK_RATE, currentLevel.getBaseSpeed() + appleInLevel * GameConfig.SPEED_INCREMENT);
            spawnNextFood();
            if (state == GameState.PLAYING){    //Roll 0.5% revive charm spawn after each eaten apple
                spawnReviveCharm();
            }
        }
    }

    private void loadLevel(int index, boolean resetTotalScore){
        mode = GameModeSystem.NORMAL;
        activeReplay = null;
        player.clear();
        replayWarning = "";
        replayDesynMess = "";

        currentLevelIndx = index;
        currentLevel = levels.get(index);
        if (resetTotalScore){
            score = 0;
        }
        levelStartScore = score;
        appleInLevel = 0;
        tickCount = 0;
        currentTickRate = currentLevel.getBaseSpeed();
        moveAccumulator = 0.0;
        gameOverReason = "";

        long seed = seedGenerator.nextLong();
        appleSpawner.reSeed(seed);
        initReviveForLevel(seed); //Reset charm
        recorder.start(currentLevelIndx, currentLevel.getMapName(),currentLevel.getMapHash(),
                ruleVersion, seed, levelStartScore);

        snake.reset(currentLevel.getSpawnHead(), GameConfig.INITIAL_SNAKE_LENGTH, Direction.RIGHT);
        spawnNextFood();
    }

    private void initReviveForLevel(long seed){
        this.charm = new Random(seed ^ REVIVE_RNG_SALT);
        this.reviveEligibleThisLevel = this.charm.nextDouble() < GameConfig.REVIVE_LEVEL_CHANCE;
        this.reviveSpawnedThisLevel = false;
        this.activeReviveCharm = null;
        this.hasReviveCharm = false;
        this.reviveBlinkTicks = 0;
    }

    private void spawnReviveCharm(){
        if (!reviveEligibleThisLevel || reviveSpawnedThisLevel || activeReviveCharm != null || hasReviveCharm){
            return;
        }
        if (charm.nextDouble() >= GameConfig.REVIVE_SPAWN_CHANCE){
            return;
        }
        List<GridPosition> freeCells = currentLevel.getFreeCells();
        List<GridPosition> candidates = new ArrayList<>(freeCells.size());
        for (GridPosition cell : freeCells){
            if (!snake.occupies(cell) && (currentFood == null) || !currentFood.collidesWith(cell)){
                candidates.add(cell);
            }
        }
        if (candidates.isEmpty()){
            return;
        }
        GridPosition chosen = candidates.get(charm.nextInt(candidates.size()));
        activeReviveCharm = new ReviveCharm(chosen);
        reviveSpawnedThisLevel = true;
    }

    private void triggerRevive(){
        hasReviveCharm = false;
        reviveBlinkTicks = GameConfig.REVIVE_BLINK_TICKS;
        snake.reset(currentLevel.getSpawnHead(), GameConfig.INITIAL_SNAKE_LENGTH, Direction.RIGHT);

        if (currentFood != null && isFoodOverlappingSnakeAtSpawn()){
            spawnNextFood();
        }
    }

    private boolean isFoodOverlappingSnakeAtSpawn(){
        GridPosition head = currentLevel.getSpawnHead();
        for (int i = 0; i < GameConfig.INITIAL_SNAKE_LENGTH; i++){
            int sx = head.getX() - Direction.RIGHT.getDirectionX() * i;
            int sy = head.getY() - Direction.RIGHT.getDirectionY() * i;
            if (currentFood.collidesWith(new GridPosition(sx, sy))){
                return true;
            }
        }
        return false;
    }

    private void spawnNextFood(){
        GridPosition charmPos = (activeReviveCharm == null) ? null : activeReviveCharm.getPosition();
        currentFood = appleSpawner.spawn(currentLevel, snake, charmPos);
        if (currentFood == null){
            triggerLevelCleared();
        }
    }

    private void triggerLevelCleared(){
        currentFood = null;
        GameState endState = (currentLevelIndx + 1 >= levels.size()) ? GameState.VICTORY : GameState.LEVEL_CLEAR;
        state = endState;
        finalizeAttempt(endState);
    }

    private void triggerGameOver(String reason){
        gameOverReason = reason;
        state = GameState.GAME_OVER;
        finalizeAttempt(GameState.GAME_OVER);
    }

    private void finalizeAttempt(GameState state){
        if (mode ==  GameModeSystem.NORMAL){
            ReplayData saved = recorder.finish(score, tickCount, state);
            if (saved != null){
                lastReplay = saved;
                if (replayRepository != null){
                    try {
                        replayRepository.save(saved);
                    } catch (IOException e){
                        System.err.println("Cannot save file replay: " + e.getMessage());
                    }
                }
            }
        } else if (activeReplay != null){
            boolean matched = score == activeReplay.getEndScore() && tickCount == activeReplay.getFinalTick() && state == activeReplay.getState();
            if (!matched){
                replayDesynMess = String.format(
                        "DESYNC! Actual (%d pts, %d tick, %s) != Saved (%d pts, %d tick, %s)",
                        score, tickCount, state,
                        activeReplay.getEndScore(), activeReplay.getFinalTick(), activeReplay.getState());
            }
        }
    }

    public void startReplay(ReplayData data){
        if (data == null || data.getLevelIdx() < 0 || data.getLevelIdx() >= levels.size()){
            throw new IllegalArgumentException("Data type of replay is invalid");
        }
        loadReplayInternal(data, 1.0);
    }

    public void restartReplay(){
        if (mode == GameModeSystem.REPLAY && activeReplay != null){
            loadReplayInternal(activeReplay, replaySpeedMultiplier);
        }
    }

    private void loadReplayInternal(ReplayData data, double speedMultiplier){
        this.mode = GameModeSystem.REPLAY;
        this.activeReplay = data;
        this.replaySpeedMultiplier = speedMultiplier;
        this.replayDesynMess = "";
        this.currentLevelIndx = data.getLevelIdx();
        this.currentLevel = levels.get(currentLevelIndx);

        List<String> warnings = new ArrayList<>();
        if (!ruleVersion.equals(data.getRuleVersion())){
            warnings.add("Different gamerule ?");
        }
        if (!currentLevel.getMapHash().equals(data.getMapHash())){
            warnings.add("The map has been change");
        }
        this.replayWarning =  String.join(" . ", warnings);
        this.score = data.getStartScore();
        this.levelStartScore = data.getStartScore();
        this.appleInLevel = 0;
        this.tickCount = 0;
        this.currentTickRate = currentLevel.getBaseSpeed();
        this.moveAccumulator = 0.0;
        this.gameOverReason = "";

        this.appleSpawner.reSeed(data.getRandomSeed());
        initReviveForLevel(data.getRandomSeed());
        this.player.load(data);
        this.snake.reset(currentLevel.getSpawnHead(), GameConfig.INITIAL_SNAKE_LENGTH, Direction.RIGHT);
        spawnNextFood();
        this.state = GameState.PLAYING;
    }

    public GameState getState(){
        return state;
    }

    public LevelMap getCurrentLevel(){
        return currentLevel;
    }

    public int getCurrentLevelIndx(){
        return currentLevelIndx;
    }

    public int getTotalLevels() {
        return levels.size();
    }

    public String getNextLevelName() {
        if (currentLevelIndx + 1 < levels.size()) {
            return levels.get(currentLevelIndx + 1).getMapName();
        }
        return "";
    }

    public Snake getSnake() {
        return snake;
    }

    public FoodClass getCurrentFood() {
        return currentFood;
    }

    public int getScore() {
        return score;
    }

    public int getTotalScore() {
        return totalScore;
    }

    public int getAppleInLevel() {
        return appleInLevel;
    }

    public double getCurrentTickRate() {
        return currentTickRate;
    }

    public String getGameOverReason() {
        return gameOverReason;
    }

    public GameModeSystem getMode(){
        return mode;
    }

    public int getTickCount(){
        return tickCount;
    }

    public int getReplayTargetTick() {
        return activeReplay == null ? 0 : activeReplay.getFinalTick();
    }

    public double getReplaySpeedMultiplier() {
        return replaySpeedMultiplier;
    }

    public void setReplaySpeedMultiplier(double speed) {
        this.replaySpeedMultiplier = speed;
    }

    public ReplayData getLastReplay() {
        return lastReplay;
    }

    public List<LevelMap> getLevels() {
        return levels;
    }

    public ReplayRepository getReplayRepository() {
        return replayRepository;
    }

    public String getRulesVersion() {
        return ruleVersion;
    }

    public String getReplayWarning() {
        return replayWarning;
    }

    public String getReplayDesyncMessage() {
        return replayDesynMess;
    }

    public ReviveCharm getActiveReviveCharm(){
        return activeReviveCharm;
    }

    public boolean isHasReviveCharm() {
        return hasReviveCharm;
    }

    public int getReviveBlinkTicks() {
        return reviveBlinkTicks;
    }

}
