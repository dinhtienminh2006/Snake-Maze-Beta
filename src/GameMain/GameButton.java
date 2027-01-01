package GameMain;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;

public class GameButton extends JButton{
    private final Color baseColor;
    private final Color hoverColor;
    private final Color pressColor;
    private boolean hovered;
    private boolean pressed;

    public GameButton(String text, Color baseColor, Color hoverColor, Color pressColor){
        super(text);
        this.baseColor = baseColor;
        this.hoverColor = hoverColor;
        this.pressColor = pressColor;

        setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        setForeground(Color.white);
        setFocusPainted(false);
        setFocusable(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor((Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e){
                hovered = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e){
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e){
                pressed = false;
                repaint();
            }
        });
    }
    @Override
    public void setVisible (boolean visible){
        if (!visible){
            hovered = false;
            pressed = false;
        }
        super.setVisible(visible);
    }

    @Override
    protected void paintComponent(Graphics g){
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = pressed ? pressColor : (hovered ? hoverColor : baseColor);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

            g2.setColor(new Color(255, 255, 255, 45));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

            g2.setFont(getFont());
            g2.setColor(getForeground());
            FontMetrics fm = g2.getFontMetrics();
            int tx = (getWidth() - fm.stringWidth(getText())) / 2;
            int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), tx, ty);
        } finally {
            g2.dispose();
        }
    }
}
