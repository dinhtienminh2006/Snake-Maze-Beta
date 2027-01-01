package UI;

import Leveling.LevelMap;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class LevelSelectDialog extends JDialog {
    private static final Color DIALOG_BACKGROUND = new Color(15,  23, 42);
    private static final Color PANEL_BACKGROUND = new Color(30, 41, 59);
    private static final Color ALT_ROW_BACKGROUND = new Color(24, 34, 50);
    private static final Color HEADER_BACKGROUND = new Color(51, 65, 85);
    private static final Color SELECTION_BACKGROUND = new Color(37, 99, 235);
    private static final Color BORDER_COLOR = new Color(71, 85, 105);
    private static final Color PRIMARY_TEXT = new Color(226, 232, 240);
    private static final Color SECONDARY_TEXT = new Color(148, 163, 184);
    private static final Color PLAY_BTN_BG = new Color(37, 99, 235);
    private static final Color CANCEL_BTN_BG = new Color(51, 65, 85);

    private final List<LevelMap> levels;
    private final JTable levelTable;
    private final JButton playButton;
    private int selectedLevelIdx = -1;

    public LevelSelectDialog(Window user, List<LevelMap> levels){
        super(user, "Select Level", ModalityType.APPLICATION_MODAL);
        this.levels = (levels == null) ? Collections.emptyList() : levels;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(540,  380);
        setMinimumSize(new Dimension(480, 320));
        setLayout(new BorderLayout(0, 12));
        getContentPane().setBackground(DIALOG_BACKGROUND);

        JPanel contentPanel = new JPanel(new BorderLayout(0, 12));
        contentPanel.setBackground(DIALOG_BACKGROUND);
        contentPanel.setBorder(new EmptyBorder(16, 16, 16, 16));
        setContentPane(contentPanel);

        // Header
        JPanel headerPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        headerPanel.setBackground(DIALOG_BACKGROUND);

        JLabel titleLabel = new JLabel("Normal Level");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setForeground(PRIMARY_TEXT);

        JLabel subtitleLabel = new JLabel("Choose a level to start. Double-click or press Enter to play.");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitleLabel.setForeground(SECONDARY_TEXT);

        headerPanel.add(titleLabel);
        headerPanel.add(subtitleLabel);
        contentPanel.add(headerPanel, BorderLayout.NORTH);

        // Read-only table (sorting disabled so row index matches levelIndex 1:1)
        String[] columns = {"#", "Level Name", "Target Apples", "Base Speed"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (int i = 0; i < this.levels.size(); i++) {
            LevelMap level = this.levels.get(i);
            model.addRow(new Object[]{
                    i + 1,
                    level.getMapName(),
                    level.getTargetApple(),
                    String.format(Locale.ROOT, "%.1f t/s", level.getBaseSpeed())
            });
        }

        levelTable = new JTable(model);
        levelTable.setAutoCreateRowSorter(false);
        levelTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        levelTable.setRowSelectionAllowed(true);
        levelTable.setColumnSelectionAllowed(false);
        levelTable.setCellSelectionEnabled(false);
        levelTable.setRowHeight(32);
        levelTable.setShowHorizontalLines(true);
        levelTable.setShowVerticalLines(false);
        levelTable.setGridColor(BORDER_COLOR);
        levelTable.setBackground(PANEL_BACKGROUND);
        levelTable.setForeground(PRIMARY_TEXT);
        levelTable.setFillsViewportHeight(true);
        levelTable.setFont(new Font("SansSerif", Font.PLAIN, 13));

        configureColumn(0, 50, SwingConstants.CENTER);
        configureColumn(1, 240, SwingConstants.LEFT);
        configureColumn(2, 110, SwingConstants.CENTER);
        configureColumn(3, 110, SwingConstants.CENTER);

        JTableHeader tableHeader = levelTable.getTableHeader();
        tableHeader.setReorderingAllowed(false);
        tableHeader.setPreferredSize(new Dimension(0, 34));
        tableHeader.setDefaultRenderer(new DarkHeaderRenderer());

        // Double-click confirms the clicked row immediately
        levelTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int row = levelTable.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        levelTable.setRowSelectionInterval(row, row);
                        confirmSelection();
                    }
                }
            }
        });

        // Override JTable's default Enter key action (moving to next row) to confirm selection
        InputMap tableInput = levelTable.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap tableAction = levelTable.getActionMap();
        tableInput.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "CONFIRM_LEVEL");
        tableAction.put("CONFIRM_LEVEL", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                confirmSelection();
            }
        });

        JScrollPane scrollPane = new JScrollPane(levelTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        scrollPane.getViewport().setBackground(PANEL_BACKGROUND);
        contentPanel.add(scrollPane, BorderLayout.CENTER);

        // Footer buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonPanel.setBackground(DIALOG_BACKGROUND);

        JButton cancelButton = createActionButton("Cancel", CANCEL_BTN_BG);
        cancelButton.addActionListener(e -> dispose());

        playButton = createActionButton("Play", PLAY_BTN_BG);
        playButton.addActionListener(e -> confirmSelection());

        if (!this.levels.isEmpty()) {
            levelTable.setRowSelectionInterval(0, 0);
            playButton.setEnabled(true);
        } else {
            playButton.setEnabled(false);
        }

        buttonPanel.add(cancelButton);
        buttonPanel.add(playButton);
        contentPanel.add(buttonPanel, BorderLayout.SOUTH);

        // Keyboard shortcuts for dialog
        getRootPane().setDefaultButton(playButton);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "CANCEL_DIALOG");
        getRootPane().getActionMap().put("CANCEL_DIALOG", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        setLocationRelativeTo(user);
    }

    /**
     * Returns the selected 0-based level index, or -1 if the user closed or cancelled the dialog.
     */
    public int getSelectedLevelIndex() {
        return selectedLevelIdx;
    }

    private void confirmSelection() {
        int selectedRow = levelTable.getSelectedRow();
        if (selectedRow >= 0 && selectedRow < levels.size()) {
            selectedLevelIdx = selectedRow;
            dispose();
        }
    }

    private void configureColumn(int colIndex, int preferredWidth, int alignment) {
        levelTable.getColumnModel().getColumn(colIndex).setPreferredWidth(preferredWidth);
        levelTable.getColumnModel().getColumn(colIndex).setCellRenderer(new DarkRowRenderer(alignment));
    }

    private JButton createActionButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setForeground(Color.WHITE);
        button.setBackground(bgColor);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(110, 34));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private static class DarkHeaderRenderer extends DefaultTableCellRenderer {
        DarkHeaderRenderer() {
            setOpaque(true);
            setHorizontalAlignment(SwingConstants.CENTER);
            setBackground(HEADER_BACKGROUND);
            setForeground(PRIMARY_TEXT);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, BORDER_COLOR));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setHorizontalAlignment(column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                    new EmptyBorder(0, 12, 0, 12)
            ));
            return this;
        }
    }

    private static class DarkRowRenderer extends DefaultTableCellRenderer {
        private final int alignment;

        DarkRowRenderer(int alignment) {
            this.alignment = alignment;
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setHorizontalAlignment(alignment);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            if (isSelected) {
                setBackground(SELECTION_BACKGROUND);
                setForeground(Color.WHITE);
            } else {
                setBackground((row % 2 == 0) ? PANEL_BACKGROUND : ALT_ROW_BACKGROUND);
                setForeground(column == 0 ? SECONDARY_TEXT : PRIMARY_TEXT);
            }
            return this;
        }
    }
}