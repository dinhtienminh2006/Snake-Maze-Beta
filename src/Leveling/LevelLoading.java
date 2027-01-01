package Leveling;
import createGrid.GridPosition;

import java.awt.*;
import java.util.List;
import java.util.Set;
import java.util.*;

public final class LevelLoading implements LevelProvider{
    private static void addRect(Set<GridPosition> set, int x, int y, int width, int height){
        for (int dx = 0; dx < width; dx++){
            for (int dy = 0; dy < height; dy++){
                set.add(new GridPosition(x + dx, y + dy));
            }
        }
    }

    @Override
    public List<LevelMap> loadLevels(){
        List<LevelMap> levels = new ArrayList<>();
        //Level 1 obstacle pos
        Set<GridPosition> level1 = new HashSet<>();
        addRect(level1, 2, 4, 3, 3);
        addRect(level1, 19, 4, 2, 2);
        addRect(level1, 4, 10, 28, 1);
        addRect(level1, 9, 14, 2, 2);
        addRect(level1, 25, 14, 2, 2);
        addRect(level1 , 18, 11, 1, 13);

        //Left corner
        addRect(level1, 1, 14, 1, 1);
        addRect(level1, 2, 14, 1, 1);
        addRect(level1, 3, 14, 1, 1);
        addRect(level1, 4, 14, 1, 1);
        addRect(level1, 5, 14, 1, 1);
        addRect(level1, 0, 14, 1, 1);
        addRect(level1, 5, 15, 1, 9);
        addRect(level1, 30, 14, 1, 10);


        levels.add(new LevelMap("Basic Platformer", level1, new GridPosition(6, 3), 10.8, 10, new Color(128, 128, 128)));

        Set<GridPosition> l2 = new HashSet<>();
        addRect(l2, 0, 0, 6, 1);
        addRect(l2, 0, 1, 1, 4);
        addRect(l2, 30, 0, 6, 1);
        addRect(l2, 35, 1, 1, 4);
        addRect(l2, 0, 23, 6, 1);
        addRect(l2, 0, 19, 1, 4);
        addRect(l2, 30, 23, 6, 1);
        addRect(l2, 35, 19, 1, 4);
        addRect(l2, 12, 7, 12, 1);
        addRect(l2, 12, 16, 12, 1);
        addRect(l2, 9, 5, 1, 5);
        addRect(l2, 26, 14, 1, 5);
        levels.add(new LevelMap("Dead Corner", l2, new GridPosition(6, 12), 11.0, 50, new Color(107, 123, 153)));

        Set<GridPosition> l3 = new HashSet<>();
        addRect(l3, 20, 15, 2, 2);
        levels.add(new LevelMap("Slient City", l3, new GridPosition(6, 12), 11.0, 30, new Color(128, 33, 57)));
        return levels;
    }
}
