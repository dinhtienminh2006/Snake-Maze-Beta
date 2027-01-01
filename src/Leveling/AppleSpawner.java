package Leveling;
import Entity.Apple;
import Entity.GoldenApple;
import UI.FoodClass;

import java.util.Objects;
import java.util.Random;
import java.util.*;
import Entity.Snake;
import createGrid.GridPosition;

public final class AppleSpawner {
    public static final double GOLDEN_APPLE_CHANCE = 0.20;
    public static final double RETRIEVE_TICKET = 0.10;
    private Random random;

    public AppleSpawner(){
        this(new Random());
    }

    public AppleSpawner(Random random){
        this.random = Objects.requireNonNull(random, "random must not be null");
    }

    public FoodClass spawn(LevelMap level, Snake snake, GridPosition excludedCell){
        List<GridPosition> freeCells = level.getFreeCells();
        List<GridPosition> candidates = new ArrayList<> (freeCells.size());
        for (GridPosition cell : freeCells){
            if (!snake.occupies(cell) && (excludedCell == null || !cell.equals(excludedCell))){
                candidates.add(cell);
            }
        }
        if (candidates.isEmpty()){
            return null;
        }
        GridPosition choosen = candidates.get(random.nextInt(candidates.size()));
        //Upcasting and polymorphism
        return random.nextDouble() < GOLDEN_APPLE_CHANCE ? new GoldenApple(choosen) : new Apple(choosen);

    }

    public FoodClass spawn(LevelMap level, Snake snake){
        return spawn(level, snake, null);
    }

    public void reSeed(long seed){
        this.random = new Random(seed);
    }


}
