package frontend.ui;

import frontend.style.Style;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.plaf.basic.BasicButtonUI;

// 아이콘·제목·설명·행동을 같은 위치에 표시하는 실제 메뉴 버튼
// 나중에 모드별 안내가 늘어나면 설명 데이터와 그리기를 나눠도 괜찮을 것 같음
public final class ModeCard extends JButton {
    public enum BlockIcon {
        T(1, Style.ACCENT, new int[][] {{0, 0}, {1, 0}, {2, 0}, {1, 1}}),
        S(2, Style.GREEN, new int[][] {{1, 0}, {2, 0}, {0, 1}, {1, 1}}),
        Z(3, Style.PINK, new int[][] {{0, 0}, {1, 0}, {1, 1}, {2, 1}});

        private final int number;
        private final Color color;
        private final int[][] cells;

        BlockIcon(int number, Color color, int[][] cells) {
            this.number = number;
            this.color = color;
            this.cells = cells;
        }
    }

    private final String title;
    private final String[] description;
    private final String action;
    private final String disabledAction;
    private final Color surface;
    private final Color ink;
    private final BlockIcon blockIcon;

    public ModeCard(String title, String[] description, String action, String disabledAction,
                    Color surface, Color ink, BlockIcon blockIcon) {
        super(title);
        this.title = title;
        this.description = description.clone();
        this.action = action;
        this.disabledAction = disabledAction;
        this.surface = surface;
        this.ink = ink;
        this.blockIcon = blockIcon;
        setUI(new BasicButtonUI());
        setOpaque(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorder(BorderFactory.createEmptyBorder());
        setRolloverEnabled(true);
        setFont(Style.BUTTON_FONT);
        setForeground(ink);
        setBackground(surface);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(260, 260));
        setMinimumSize(new Dimension(200, 210));
        // 포커스된 카드는 Enter로 실행하며, 하위 화면의 기본 뒤로가기 버튼보다 우선합니다.
        getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("pressed ENTER"), "pressed");
        getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("released ENTER"), "released");
        getModel().addChangeListener(e -> repaint());
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { repaint(); }
            @Override public void focusLost(FocusEvent e) { repaint(); }
        });
        getAccessibleContext().setAccessibleName(title);
        updateAccessibleDescription();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        if (title != null)
            updateAccessibleDescription();
    }

    private void updateAccessibleDescription() {
        StringBuilder text = new StringBuilder();
        for (String line : description) text.append(line).append(". ");
        text.append(isEnabled() ? action : disabledAction);
        getAccessibleContext().setAccessibleDescription(text.toString());
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean active = isEnabled();
            boolean hover = active && getModel().isRollover();
            boolean pressed = active && getModel().isArmed() && getModel().isPressed();
            Color text = active ? ink : mix(ink, surface, .30f);
            // 배경
            paintFrame(g, active, hover, pressed);

            // 낮은 카드에서는 블록과 제목을 한 줄로 배치해 설명·행동 영역과 겹치지 않게 표시
            // 기본 크기에서는 기존 세로 배치와 여백을 그대로 사용
            boolean compact = getHeight() <= 250;
            int inset = compact ? 18 : 24;
            int unit = 28;
            if (compact) {
                unit = getHeight() <= 145 ? 14 : 18;
            }
            int blockY = (compact ? 14 : 26) + (pressed ? 1 : 0);
            // 블록 그리기
            drawBlocks(g, inset, blockY, unit, active ? blockIcon.color : mix(blockIcon.color, surface, .24f));

            int lineY = blockY + unit * 2 + (compact ? 21 : 67);
            // 제목 그리기
            paintTitle(g, compact, text, blockY, unit, inset, active && (hover || hasFocus()));

            // 작은 번호는 모드 순서를 표시하고 선택 상태를 대신하지 않음
            // 작은 번호 그리기
            paintNumber(g, inset, compact);
            // 설명 문구 그리기
            paintDescription(g, active, inset, lineY, compact);
            // 하단 행동텍스트 영역 그리기
            int actionY = getHeight() - (compact ? 18 : 28);
            paintActionArea(g, compact, active, inset, hover, actionY);
            // 행동 문구 그리기
            paintCaption(g, active, text, compact, inset, actionY);
            // 화살표 그리기
            paintArrow(g, active, inset, actionY);
        } finally {
            g.dispose();
        }
    }
    private Color backgroundColor(boolean hover, boolean pressed) {
        if (pressed) {
            return mix(surface, ink, .06f);
        }
        if (hover) {
            return mix(surface, ink, .025f);
        }
        return surface;
    }

    private Color borderColor(boolean focused, boolean hover) {
        if (focused) {
            return Style.ACCENT;
        }
        if (hover) {
            return mix(Style.BORDER, Style.ACCENT, .6f);
        }
        return Style.BORDER;
    }

    private void paintFrame(Graphics2D g, boolean active, boolean hover, boolean pressed) {
        boolean focused = active && hasFocus();
        // 배경
        g.setColor(backgroundColor(hover, pressed));
        g.fillRect(1, 1, getWidth() - 2, getHeight() - 2);
        // 맨 위 색 띠
        g.setColor(active ? blockIcon.color : mix(blockIcon.color, surface, .65f));
        g.fillRect(1, 1, getWidth() - 2, 3);
        // 카드 테두리
        g.setColor(borderColor(focused, hover));
        g.setStroke(new BasicStroke(focused ? 2f : 1f));
        g.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
    }

    // 제목 그리기
    private void paintTitle(Graphics2D g, boolean compact, Color text, int blockY, int unit, int inset, boolean highlighted) {
        Font titleFont = Style.BUTTON_FONT.deriveFont(Font.BOLD, compact ? 21f : 25f);
        g.setFont(titleFont);
        g.setColor(text);
        int titleY;
        if (compact) {
            FontMetrics titleMetrics = g.getFontMetrics();
            titleY = blockY + unit + (titleMetrics.getAscent() - titleMetrics.getDescent()) / 2;
            int titleX = inset + unit * 3 + 12;
            drawFitted(g, title, titleX, titleY, getWidth() - titleX - inset);
        } else {
            titleY = blockY + unit * 2 + 39;
            g.drawString(title, inset, titleY);
        }
        if (highlighted) {
            g.setColor(Style.ACCENT);
            int cursorY = titleY - g.getFontMetrics(titleFont).getAscent() / 2 - 4;
            int[] widths = { 2, 4, 6, 8, 6, 4, 2 };
            for (int i = 0; i < widths.length; i++)
                g.fillRect(6, cursorY + i * 2, widths[i], 2);
        }
    }
    // 설명 문구 그리기
    private void paintDescription(Graphics2D g, boolean active, int inset, int lineY, boolean compact) {
        g.setFont(Style.BODY_FONT.deriveFont(13f));
        g.setColor(mix(ink, surface, active ? .25f : .38f));
        int y = lineY;
        for (String line : description) {
            drawFitted(g, line, inset, y, getWidth() - inset * 2);
            y += compact ? 18 : 20;
        }
    }

    // 하단 행동텍스트 영역 그리기
    private void paintActionArea(Graphics2D g, boolean compact, boolean active, int inset, boolean hover, int actionY) {
        int actionHeight = compact ? 32 : 40;
        float strength = hover || hasFocus() ? .26f : .13f; // 중첩 삼항 연산자는 따로 분리
        g.setColor(active ? mix(surface, blockIcon.color, strength) : surface);
        g.fillRect(inset - 8, actionY - actionHeight + 15, getWidth() - 2 * inset + 16, actionHeight);
    }

    // 행동 문구 그리기
    private void paintCaption(Graphics2D g, boolean active, Color text, boolean compact, int inset, int actionY) {
        g.setColor(active ? blockIcon.color : text);
        g.setFont(Style.BUTTON_FONT.deriveFont(compact ? 13f : 14f));
        String caption = active ? action : disabledAction;
        drawFitted(g, caption, inset, actionY, getWidth() - inset * 2 - 30);
    }

    private void paintArrow(Graphics2D g, boolean active, int inset, int actionY) {
        if (active) {
            int x = getWidth() - inset - 8;
            int y = actionY - 5;
            g.setStroke(new BasicStroke(1.5f));
            g.drawLine(x - 12, y, x + 2, y);
            g.drawLine(x - 3, y - 5, x + 2, y);
            g.drawLine(x - 3, y + 5, x + 2, y);
        }
    }

    private void paintNumber(Graphics2D g, int inset, boolean compact) {
        g.setFont(Style.MONO_FONT.deriveFont(12f));
        g.setColor(Style.MUTED_TEXT);
        String number = String.format("%02d", blockIcon.number);
        g.drawString(number, getWidth() - inset - g.getFontMetrics().stringWidth(number), compact ? 14 : 38);
    }

    // 실제 4칸 블록을 표시하고 한쪽 면만 살짝 어둡게 그려 깊이 표현
    private void drawBlocks(Graphics2D g, int x, int y, int unit, Color color) {
        int size = unit - 3;
        for (int[] cell : blockIcon.cells) {
            int bx = x + cell[0] * unit;
            int by = y + cell[1] * unit;
            g.setColor(mix(color, Color.BLACK, .18f));
            g.fillRect(bx, by, size, size);
            g.setColor(color);
            g.fillRect(bx, by, size - 3, size - 2);
        }
    }

    // 작은 화면에서도 문구를 생략하지 않고 가용 폭을 실측해 크기 조절
    private void drawFitted(Graphics2D g, String text, int x, int y, int width) {
        Font original = g.getFont();
        Font fitted = original;
        float size = original.getSize2D();
        while (size > 10.5f && g.getFontMetrics(fitted).stringWidth(text) > width) {
            size = Math.max(10.5f, size - .5f);
            fitted = original.deriveFont(size);
        }
        g.setFont(fitted);
        g.drawString(text, x, y);
        g.setFont(original);
    }

    private static Color mix(Color from, Color to, float amount) {
        return new Color(Math.round(from.getRed() * (1 - amount) + to.getRed() * amount),
                Math.round(from.getGreen() * (1 - amount) + to.getGreen() * amount),
                Math.round(from.getBlue() * (1 - amount) + to.getBlue() * amount));
    }
}

