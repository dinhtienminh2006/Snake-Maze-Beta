import GameMain.GameEngine;
import GameMain.GameRender;
import Leveling.AppleSpawner;
import Leveling.LevelLoading;
import Leveling.LevelProvider;
import GameMain.GamePanel;
import ReplaySystem.FileReplayRepository;
import ReplaySystem.ReplayRepository;

import javax.swing.*;
import java.nio.file.Paths;

public class GameStart{
    public static void main(String[] args){
        SwingUtilities.invokeLater(() -> {
            LevelProvider levelProvider = new LevelLoading();
            AppleSpawner appleSpawner = new AppleSpawner();
            ReplayRepository replayRepo = new FileReplayRepository(Paths.get("replays"));
            GameEngine engine = new GameEngine(levelProvider.loadLevels(), appleSpawner, replayRepo);
            GameRender render = new GameRender();
            GamePanel gamePanel = new GamePanel(engine, render, replayRepo);

            JFrame frame = new JFrame("Snake Game");
            ImageIcon icon = new ImageIcon("snakeLogo.png");
            if (icon.getIconWidth() > 0){
                frame.setIconImage(icon.getImage());
            } else {
                System.err.println("Could not load window icon");
            }
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.add(gamePanel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            gamePanel.requestFocusInWindow();
        });
    }
}