package ReplaySystem;

import Enum.GameState;
import Leveling.LevelMap;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ReplayManagerDialog extends JDialog {
    private static final Color BG_DARK = new Color(18, 22, 28);
    private static final Color BG_PANEL = new Color(24, 30, 40);
    private static final Color ROW_ALT = new Color(30, 38, 50);
    private static final Color ACCENT_GREEN = new Color(16, 185, 129);
    private static final Color TEXT_LIGHT = new Color(226, 232, 240);
    private static final Color TEXT_MUTED = new Color(148, 163, 184);
    private static final Color COLOR_WARN = new Color(250, 204, 21);
    private static final Color COLOR_ERR = new Color(248, 113, 113);
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ReplayRepository repository;
    private final List<LevelMap> levels;
    private final String currentRulesVersion;

    private final JComboBox<LevelFilterItem> levelFilterBox = new JComboBox<>();
    private final JComboBox<String> sortBox = new JComboBox<>(new String[]{
            "Newest", "Highest score of level", "Lowest tick"
    });
    private final ReplayTableModel tableModel = new ReplayTableModel();
    private final JTable table = new JTable(tableModel);
    private final JLabel statusLabel = new JLabel();

    private final JButton playButton = new JButton("Rewatch");
    private final JButton renameButton = new JButton("Change name");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton clearFilteredButton = new JButton("Delete filtered session");
    private final JButton closeButton = new JButton("Close");

    private List<ReplayInformation> allSummaries = new ArrayList<>();
    private List<ReplayInformation> visibleSummaries = new ArrayList<>();
    private boolean updatingFilter = false;
    private ReplayData selectedReplay;

    public ReplayManagerDialog(Window owner,
                               ReplayRepository repository,
                               List<LevelMap> levels,
                               String currentRulesVersion) {
        super(owner, "MANAGEMENT REPLAY", ModalityType.APPLICATION_MODAL);
        this.repository = repository;
        this.levels = levels;
        this.currentRulesVersion = currentRulesVersion;

        setSize(820, 470);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(0, 8));
        getContentPane().setBackground(BG_DARK);

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildTablePanel(), BorderLayout.CENTER);
        add(buildBottomBar(), BorderLayout.SOUTH);

        bindShortcuts();
        loadFromRepository(null);
    }

    public ReplayData getSelectedReplay() {
        return selectedReplay;
    }

    private JPanel buildTopBar() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        top.setBackground(BG_PANEL);
        top.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(45, 55, 72)));

        JLabel filterLbl = new JLabel("Choose level:");
        filterLbl.setForeground(TEXT_LIGHT);
        JLabel sortLbl = new JLabel("Sorting:");
        sortLbl.setForeground(TEXT_LIGHT);

        levelFilterBox.addActionListener(e -> {
            if (!updatingFilter) {
                applyFilterAndSort(null);
            }
        });
        sortBox.addActionListener(e -> applyFilterAndSort(getSelectedSummaryId()));

        top.add(filterLbl);
        top.add(levelFilterBox);
        top.add(sortLbl);
        top.add(sortBox);
        return top;
    }

    private JScrollPane buildTablePanel() {
        table.setBackground(BG_DARK);
        table.setForeground(TEXT_LIGHT);
        table.setSelectionBackground(new Color(16, 185, 129, 95));
        table.setSelectionForeground(Color.WHITE);
        table.setRowHeight(28);
        table.setGridColor(new Color(40, 48, 62));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        table.getTableHeader().setBackground(BG_PANEL);
        table.getTableHeader().setForeground(TEXT_LIGHT);
        table.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        table.getTableHeader().setReorderingAllowed(false);

        int[] widths = {180, 125, 105, 65, 95, 120, 95};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        table.setDefaultRenderer(Object.class, new ReplayCellRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtonStates();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    playSelected();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(BG_DARK);
        scroll.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        return scroll;
    }

    private JPanel buildBottomBar() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(BG_PANEL);
        bottom.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        statusLabel.setForeground(TEXT_MUTED);
        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        playButton.setBackground(ACCENT_GREEN);
        playButton.setForeground(Color.WHITE);
        playButton.addActionListener(e -> playSelected());
        renameButton.addActionListener(e -> renameSelected());
        deleteButton.addActionListener(e -> deleteSelected());
        clearFilteredButton.addActionListener(e -> deleteVisibleReplays());
        closeButton.addActionListener(e -> dispose());

        buttons.add(playButton);
        buttons.add(renameButton);
        buttons.add(deleteButton);
        buttons.add(clearFilteredButton);
        buttons.add(closeButton);

        bottom.add(statusLabel, BorderLayout.WEST);
        bottom.add(buttons, BorderLayout.EAST);
        return bottom;
    }

    private void bindShortcuts() {
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        table.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "PLAY_SELECTED");
        table.getActionMap().put("PLAY_SELECTED", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                playSelected();
            }
        });
    }

    private void loadFromRepository(String preserveId) {
        int prevFilterLevel = getSelectedFilterLevel();
        try {
            allSummaries = repository.listAll();
        } catch (IOException e) {
            allSummaries = new ArrayList<>();
            JOptionPane.showMessageDialog(this,
                    "Cannot read the replay folderr:\n" + e.getMessage(),
                    "Error Log!", JOptionPane.ERROR_MESSAGE);
        }
        rebuildLevelFilter(prevFilterLevel);
        applyFilterAndSort(preserveId);
    }

    private void rebuildLevelFilter(int prevFilterLevel) {
        updatingFilter = true;
        try {
            Map<Integer, Integer> counts = new HashMap<>();
            for (ReplayInformation s : allSummaries) {
                counts.put(s.getLevelIdx(), counts.getOrDefault(s.getLevelIdx(), 0) + 1);
            }

            levelFilterBox.removeAllItems();
            LevelFilterItem toSelect = new LevelFilterItem(-1, "ALL LEVELS (" + allSummaries.size() + ")");
            levelFilterBox.addItem(toSelect);

            for (int i = 0; i < levels.size(); i++) {
                int count = counts.getOrDefault(i, 0);
                String text = "Level " + (i + 1) + " — " + levels.get(i).getMapName() + " (" + count + ")";
                LevelFilterItem item = new LevelFilterItem(i, text);
                levelFilterBox.addItem(item);
                if (i == prevFilterLevel) {
                    toSelect = item;
                }
            }
            levelFilterBox.setSelectedItem(toSelect);
        } finally {
            updatingFilter = false;
        }
    }

    private void applyFilterAndSort(String preserveId) {
        int filterLevel = getSelectedFilterLevel();
        List<ReplayInformation> filtered = new ArrayList<>();
        for (ReplayInformation s : allSummaries) {
            if (filterLevel == -1 || s.getLevelIdx() == filterLevel) {
                filtered.add(s);
            }
        }

        int sortIdx = sortBox.getSelectedIndex();
        if (sortIdx == 1) {
            filtered.sort(Comparator.comparingInt(ReplayInformation::getLevelScore).reversed()
                    .thenComparing(ReplayInformation::getCreatedAt, Comparator.reverseOrder()));
        } else if (sortIdx == 2) {
            filtered.sort(Comparator.comparingInt(ReplayInformation::getFinalTick));
        } else {
            filtered.sort(Comparator.comparing(ReplayInformation::getCreatedAt).reversed());
        }

        visibleSummaries = filtered;
        tableModel.fireTableDataChanged();

        if (preserveId != null) {
            for (int i = 0; i < visibleSummaries.size(); i++) {
                if (preserveId.equals(visibleSummaries.get(i).getId())) {
                    table.setRowSelectionInterval(i, i);
                    break;
                }
            }
        } else if (!visibleSummaries.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        }

        statusLabel.setText("Displayed: " + visibleSummaries.size() + "/" + allSummaries.size()
                + " Version • Folder: " + repository.getStorageDir().getFileName());
        updateButtonStates();
    }

    private void playSelected() {
        ReplayInformation summary = getSelectedSummary();
        if (summary == null) {
            return;
        }
        if (summary.getFormatVersion() != ReplayData.CURRENT_FORMAT_VERSION
                || summary.getLevelIdx() < 0
                || summary.getLevelIdx() >= levels.size()) {
            JOptionPane.showMessageDialog(this,
                    "This replay have different kind of format or the level DNE.",
                    "Cannot replay", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!isCompatible(summary)) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Bản đồ hoặc luật chơi hiện tại đã thay đổi so với lúc lưu bản replay này.\n"
                            + "Phát lại có thể bị lệch (desync). Bạn vẫn muốn xem thử không?",
                    "Cảnh báo tương thích", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            selectedReplay = repository.load(summary.getId());
            dispose();
        } catch (IOException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this,
                    "Cannot load replay data:\n" + e.getMessage(),
                    "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void renameSelected() {
        ReplayInformation summary = getSelectedSummary();
        if (summary == null) {
            return;
        }
        Object input = JOptionPane.showInputDialog(this,
                "Enter new name (maiximum 60 characters)",
                "Rename Replay",
                JOptionPane.PLAIN_MESSAGE,
                null,
                null,
                summary.getLabel());
        if (input == null) {
            return;
        }
        try {
            repository.rename(summary.getId(), input.toString());
            loadFromRepository(summary.getId());
        } catch (IOException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this,
                    "Cannot change name:\n" + e.getMessage(),
                    "ERROR", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelected() {
        ReplayInformation summary = getSelectedSummary();
        if (summary == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete the replay \"" + summary.getLabel() + "\"?",
                "Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            repository.delete(summary.getId());
            loadFromRepository(null);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "Cannot delete file:\n" + e.getMessage(),
                    "ERROR", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteVisibleReplays() {
        if (visibleSummaries.isEmpty()) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete all " + visibleSummaries.size() + " the current display replay?",
                "Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        int failed = 0;
        for (ReplayInformation s : visibleSummaries) {
            try {
                repository.delete(s.getId());
            } catch (IOException e) {
                failed++;
            }
        }
        if (failed > 0) {
            JOptionPane.showMessageDialog(this,
                    "Have " + failed + " file cannot removed.",
                    "Warning", JOptionPane.WARNING_MESSAGE);
        }
        loadFromRepository(null);
    }

    private boolean isCompatible(ReplayInformation summary) {
        if (summary.getFormatVersion() != ReplayData.CURRENT_FORMAT_VERSION
                || summary.getLevelIdx() < 0
                || summary.getLevelIdx() >= levels.size()) {
            return false;
        }
        LevelMap level = levels.get(summary.getLevelIdx());
        return currentRulesVersion.equals(summary.getRuleVersion())
                && level.getMapHash().equals(summary.getMapHash());
    }

    private int getSelectedFilterLevel() {
        LevelFilterItem item = (LevelFilterItem) levelFilterBox.getSelectedItem();
        return item == null ? -1 : item.levelIndex;
    }

    private ReplayInformation getSelectedSummary() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= visibleSummaries.size()) {
            return null;
        }
        return visibleSummaries.get(row);
    }

    private String getSelectedSummaryId() {
        ReplayInformation summary = getSelectedSummary();
        return summary == null ? null : summary.getId();
    }

    private void updateButtonStates() {
        boolean hasRow = getSelectedSummary() != null;
        playButton.setEnabled(hasRow);
        renameButton.setEnabled(hasRow);
        deleteButton.setEnabled(hasRow);
        clearFilteredButton.setEnabled(!visibleSummaries.isEmpty());
    }

    private static String formatEndState(GameState state) {
        switch (state) {
            case LEVEL_CLEAR: return "Congrats! You passed";
            case VICTORY: return "Victory";
            case GAME_OVER: return "Game Over";
            default: return state.name();
        }
    }

    private static final class LevelFilterItem {
        final int levelIndex;
        final String text;

        LevelFilterItem(int levelIndex, String text) {
            this.levelIndex = levelIndex;
            this.text = text;
        }

        @Override
        public String toString() {
            return text;
        }
    }

    private final class ReplayTableModel extends AbstractTableModel {
        private final String[] columns = {
                "Name / Note", "Level", "Points", "Tick", "Result", "Time", "State"
        };

        @Override
        public int getRowCount() { return visibleSummaries.size(); }

        @Override
        public int getColumnCount() { return columns.length; }

        @Override
        public String getColumnName(int column) { return columns[column]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            ReplayInformation s = visibleSummaries.get(rowIndex);
            switch (columnIndex) {
                case 0: return s.getLabel().isEmpty() ? s.getId() : s.getLabel();
                case 1: return "Màn " + (s.getLevelIdx() + 1) + " - " + s.getLevelName();
                case 2:
                    return s.getStartScore() > 0
                            ? ("+" + s.getLevelScore() + " (" + s.getEndScore() + ")")
                            : String.valueOf(s.getEndScore());
                case 3: return s.getFinalTick();
                case 4: return formatEndState(s.getState());
                case 5: return DISPLAY_TIME.format(s.getCreatedAt());
                case 6: return isCompatible(s) ? "OK" : "Lệch phiên bản";
                default: return "";
            }
        }
    }

    private final class ReplayCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component comp = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                comp.setBackground(row % 2 == 0 ? BG_DARK : ROW_ALT);
                ReplayInformation s = visibleSummaries.get(row);
                if (column == 4) {
                    comp.setForeground(s.getState() == GameState.GAME_OVER
                            ? COLOR_ERR
                            : (s.getState() == GameState.VICTORY ? COLOR_WARN : ACCENT_GREEN));
                } else if (column == 6) {
                    comp.setForeground(isCompatible(s) ? ACCENT_GREEN : COLOR_WARN);
                } else {
                    comp.setForeground(TEXT_LIGHT);
                }
            }
            return comp;
        }
    }
}