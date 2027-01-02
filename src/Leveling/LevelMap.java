package Leveling;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.zip.CRC32;

import Entity.PortalFlash;
import UI.*;
import createGrid.GridPosition;
import GameMain.GameConfig;
import Enum.*;

public final class LevelMap {
    private final String mapName;
    private final Set<GridPosition> obstaclePositions;
    private final List<Obstacle> obstacles;
    private final List<GridPosition> freeCells;
    private final GridPosition spawnHead;
    private final double baseSpeed;
    private final int targetApple;
    private final Color obstacleColor;
    private final String mapHash;
    private final List<PortalFlash> portal;
    private final Set<GridPosition> portalPosition;
    private final Map<GridPosition, GridPosition> portalLookUp;

    public LevelMap(String mapName, Set<GridPosition> rawObstacles, GridPosition spawnHead,
                    double baseSpeed, int targetApple, Color obstacleColor){
        this(mapName, rawObstacles, spawnHead, baseSpeed, targetApple, obstacleColor, Collections.emptyList());
    }

    public LevelMap(String mapName, Set<GridPosition> rawObstacles, GridPosition spawnHead,
                    double baseSpeed, int targetApple, Color obstacleColor, List<PortalFlash> rawPortal){
        if (targetApple <= 0 || baseSpeed <= 0){
            throw new IllegalArgumentException("target apple and base speed  must > 0");
        }
        this.mapName = Objects.requireNonNull(mapName, "name must not be null");
        this.spawnHead = Objects.requireNonNull(spawnHead, "must be not null");
        this.obstacleColor = Objects.requireNonNull(obstacleColor, "obstacleColor must not be null");
        this.baseSpeed = baseSpeed;
        this.targetApple = targetApple;

        Set<GridPosition> validObstacles = new HashSet<>();
        List<Obstacle> obstacleObjects = new ArrayList<>();
        for (GridPosition pos : rawObstacles){
            if (isInBound(pos) && validObstacles.add(pos)){
                obstacleObjects.add(new Obstacle(pos, obstacleColor));
            }
        }

        List<PortalFlash> validPortal = new ArrayList<>();
        Set<GridPosition> allPortalCells = new HashSet<>();
        Map<GridPosition, GridPosition> lookup = new HashMap<>();
        if (rawPortal != null){
            for (PortalFlash portal : rawPortal){
                GridPosition a = portal.getNodeA();
                GridPosition b = portal.getNodeB();

                lookup.put(a, b);
                if (portal.isBidirectional()){
                    lookup.put(b, a);
                }
                validPortal.add(portal);
            }
        }

        List<GridPosition> openCells = new ArrayList<>();
        for (int y  = 0; y < GameConfig.GRID_ROWS; y++){
            for (int x = 0; x < GameConfig.GRID_COLS; x++){
                GridPosition cell = new GridPosition(x, y);
                if (!validObstacles.contains(cell)){
                    openCells.add(cell);
                }
            }
        }
        this.obstaclePositions = Collections.unmodifiableSet(validObstacles);
        this.obstacles = Collections.unmodifiableList(obstacleObjects);
        this.freeCells = Collections.unmodifiableList(openCells);
        this.portal = Collections.unmodifiableList(validPortal);
        this.portalPosition = Collections.unmodifiableSet(allPortalCells);
        this.portalLookUp = Collections.unmodifiableMap(lookup);
        validateSpawn();
        this.mapHash = computeMapHash();
    }

    private String computeMapHash() {
        CRC32 crc = new CRC32();
        String meta = GameConfig.GRID_COLS + "x" + GameConfig.GRID_ROWS + "|"
                + GameConfig.INITIAL_SNAKE_LENGTH + "|"
                + spawnHead.getX() + "," + spawnHead.getY() + "|"
                + baseSpeed + "|" + targetApple + "|";
        crc.update(meta.getBytes(StandardCharsets.UTF_8));
        for (int y = 0; y < GameConfig.GRID_ROWS; y++) {
            for (int x = 0; x < GameConfig.GRID_COLS; x++) {
                crc.update(obstaclePositions.contains(new GridPosition(x, y)) ? 1 : 0);
            }
        }
        //Include portals and directionality so replay detects any portal layout change
        StringBuilder portalMeta = new StringBuilder();
        portalMeta.append("|p=").append(portal.size());
        for (PortalFlash p : portal) {
            portalMeta.append(';')
                    .append(p.getNodeA().getX()).append(',').append(p.getNodeA().getY())
                    .append(p.isBidirectional() ? "<->" : "->")
                    .append(p.getNodeB().getX()).append(',').append(p.getNodeB().getY());
        }
        crc.update(portalMeta.toString().getBytes(StandardCharsets.UTF_8));
        return String.format("%08x", crc.getValue());
    }

    private boolean isInBound(GridPosition pos){
        return pos.getX() >= 0 && pos.getX() < GameConfig.GRID_COLS
                && pos.getY() >= 0 && pos.getY() < GameConfig.GRID_ROWS;
    }

    private void validateSpawn(){
        for (int i = 0; i < GameConfig.INITIAL_SNAKE_LENGTH; i++){
            GridPosition seg = new GridPosition(spawnHead.getX() - i, spawnHead.getY());
            if (!isInBound(seg)){
                throw new IllegalStateException("Spawn outside the bounds");
            }
            if (obstaclePositions.contains(seg)){
                throw new IllegalStateException("Spawn duplicated at" + mapName);
            }
            GridPosition ahead = spawnHead.moveWrapped(Direction.RIGHT, GameConfig.GRID_COLS, GameConfig.GRID_ROWS);
            if (obstaclePositions.contains(ahead)){
                throw  new IllegalStateException("The tile infront have been blocked at" + mapName);
            }
        }
    }

    public String getMapName(){
        return mapName;
    }

    public List<Obstacle> getObstacles(){
        return obstacles;
    }

    public List<GridPosition> getFreeCells() {
        return freeCells;
    }

    public GridPosition getSpawnHead() {
        return spawnHead;
    }

    public double getBaseSpeed() {
        return baseSpeed;
    }

    public int getTargetApple() {
        return targetApple;
    }

    public Color getObstacleColor() {
        return obstacleColor;
    }

    public boolean hasObstacleAt(GridPosition pos) {
        return obstaclePositions.contains(pos);
    }

    public String getMapHash(){
        return mapHash;
    }

    public List<PortalFlash> getPortal() {
        return portal;
    }

    public GridPosition getPortalDestination(GridPosition pos){
        return portalLookUp.get(pos);
    }
}

