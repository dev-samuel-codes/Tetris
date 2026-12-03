package frontend;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import frontend.engine.GameEngine;
import frontend.style.Style;

// 게임판(격자, 블록, 고스트, 이펙트, 오버레이)을 그리는 클래스
// Board의 paintComponent()와 draw 메서드들 분리
final class BoardPainter {
    private static final int BOARD_WIDTH = Board.BOARD_WIDTH;
    private static final int BOARD_HEIGHT = Board.BOARD_HEIGHT;

    private final GameEngine engine;
    private final BoardEffects effects;

    BoardPainter(GameEngine engine, BoardEffects effects) {
        this.engine = engine;
        this.effects = effects;
    }

    void paint(Graphics2D graphics, BoardLayout layout, int currentLevel) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawGrid(graphics, layout);
        drawPieces(graphics, layout);

        // 줄 삭제 순간 흰색 플래시 표시
        if (effects.flashRow() >= 0) {
            graphics.setColor(new java.awt.Color(255, 255, 255, 180));
            graphics.fillRect(layout.left, layout.cellY(effects.flashRow()), layout.width(), layout.size);
        }
        if (engine.isFogActive()) {
            drawFog(graphics, layout);
        }

        if (!effects.battleMessage().isEmpty()) {
            drawBattleMessage(graphics, layout);
        }
        if (effects.comboShown() >= 2) {
            drawComboEffect(graphics, layout);
        }
        if (engine.isPaused()) {
            drawOverlay(graphics, layout, "PAUSED", GameSettings.keyName(GameSettings.getPauseKey()) + " / ESC · 계속하기");
        } else if (!engine.isStarted()) {
            drawOverlay(graphics, layout, "GAME OVER", "결과 창에서 다시 도전하세요");
        } else if (!effects.levelMessage().isEmpty()) {
            drawLevelNotice(graphics, layout, currentLevel);
        }
    }

    // 콤보 이펙트
    private void drawComboEffect(Graphics2D g, BoardLayout layout) {
        float t = effects.comboProgress(); // 콤보 이미지 지속시간
        float alpha = t < 0.6f ? 1f : 1f - (t - 0.6f) / 0.4f;      // 서서히 사라지게

        // 콤보별 색상 주황,금,보라
        int comboShown = effects.comboShown();
        Color color = comboColor(comboShown);

        Graphics2D effect = (Graphics2D) g.create();
        try {
            effect.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, alpha)));
            effect.setFont(Style.DISPLAY_FONT.deriveFont(layout.size * 1.1f));
            String text = "COMBO x" + comboShown;
            int centerX = layout.centerX();
            int baselineY = layout.centerY();

            effect.setColor(Style.BOARD_BACKGROUND);
            drawCentered(effect, text, centerX + 2, baselineY + 2);
            effect.setColor(color);
            drawCentered(effect, text, centerX, baselineY);
        } finally {
            effect.dispose();
        }
    }

    private Color comboColor(int combo) {
        if (combo >= 4) {
            return Style.PINK;
        }
        return combo == 3 ? Style.GOLD : Style.ACCENT;
    }

    // 안개 아이템 : 보드 위쪽 가림, 경계는 1칸마다 흐리게 품
    private static final int FOG_ROWS = 8;
    private void drawFog(Graphics2D g, BoardLayout layout) {
        int left = layout.left;
        int top = layout.top;
        int size = layout.size;
        int width = layout.width();
        int fogHeight = FOG_ROWS * size;
        int gradientBottom = top + fogHeight;
        int gradientTop = gradientBottom - size;
        Color fog = new Color(0x5A, 0x60, 0x6E, 225);

        // 위쪽 : 거의 안보임
        g.setColor(fog);
        g.fillRect(left, top, width, fogHeight - size);

        // 마지막 : 그라데이션
        g.setPaint(new GradientPaint((float) left, (float) gradientTop, fog,
                (float) left, (float) gradientBottom,
                new Color(fog.getRed(), fog.getGreen(), fog.getBlue(), 0)));
        g.fillRect(left, gradientTop, width, size);

        // 먹구름 글자를 가운데 표시
        String text = "먹구름";
        g.setFont(Style.BUTTON_FONT.deriveFont((float) Math.max(10, size * .7)));
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(Style.MUTED_TEXT);
        g.drawString(text, left + (width - metrics.stringWidth(text)) / 2,
                top + fogHeight / 2 + metrics.getAscent() / 2);
    }

    private void drawGrid(Graphics2D g, BoardLayout layout) {
        int width = layout.width();
        int height = layout.height();
        g.setColor(Style.BOARD_BACKGROUND);
        g.fillRect(layout.left, layout.top, width, height);
        g.setColor(Style.BOARD_GRID);
        for (int x = 1; x < BOARD_WIDTH; x++)
            g.drawLine(layout.cellX(x), layout.top, layout.cellX(x), layout.top + height - 1);
        for (int y = 1; y < BOARD_HEIGHT; y++)
            g.drawLine(layout.left, layout.top + y * layout.size, layout.left + width - 1, layout.top + y * layout.size);
        g.setColor(Style.BOARD_BORDER);
        g.drawRect(layout.left, layout.top, width - 1, height - 1);
    }

    private void drawPieces(Graphics2D g, BoardLayout layout) {
        // 현재 블록이 착지할 위치를 반투명하게 표시 (안개아이템 시 제외)
        if (!engine.isFogActive() && engine.getCurrentShape() != Tetrominoes.NO_SHAPE) {
            drawGhostPiece(g, layout);
        }

        for (int i = 0; i < BOARD_HEIGHT; ++i) {
            int row = BOARD_HEIGHT - i - 1;
            for (int col = 0; col < BOARD_WIDTH; ++col) {
                Tetrominoes shape = engine.shapeAt(col, row);
                if (shape != Tetrominoes.NO_SHAPE) {
                    BlockPainter.drawSquare(g, layout.cellX(col), layout.cellY(row), layout.size,
                            shape, engine.getItemTypeAt(col, row));
                }
            }
        }

        if (engine.getCurrentShape() != Tetrominoes.NO_SHAPE) {
            for (int i = 0; i < 4; ++i) {
                int x = engine.getCurrentX() + engine.getPieceX(i);
                int y = engine.getCurrentY() - engine.getPieceY(i);
                BlockPainter.drawSquare(g, layout.cellX(x), layout.cellY(y),
                        layout.size, engine.getCurrentShape(),
                        engine.isCurrentPieceItem() && i == engine.getCurrentItemCellIndex()
                                ? engine.getCurrentItemType() : null);
            }
        }
    }

    // 현재 블록이 착지할 위치에 고스트 피스 표시
    private void drawGhostPiece(Graphics2D g, BoardLayout layout) {
        int ghostY = engine.getGhostY();
        Graphics2D ghostGraphics = (Graphics2D) g.create();
        try {
            ghostGraphics.setComposite(
                    AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));

            for (int i = 0; i < 4; i++) {
                int x = engine.getCurrentX() + engine.getPieceX(i);
                int y = ghostY - engine.getPieceY(i);

                BlockPainter.drawSquare(
                        ghostGraphics,
                        layout.cellX(x),
                        layout.cellY(y),
                        layout.size,
                        engine.getCurrentShape());
            }
        } finally {
            ghostGraphics.dispose();
        }
    }

    private void drawBattleMessage(Graphics2D g, BoardLayout layout) {
        g.setFont(Style.DISPLAY_FONT.deriveFont((float) (layout.size * 1.1)));
        g.setColor(Style.GOLD);

        String battleMessage = effects.battleMessage();
        int textWidth = g.getFontMetrics().stringWidth(battleMessage);
        g.drawString(battleMessage, layout.centerX() - textWidth / 2, layout.centerY());
    }

    private void drawOverlay(Graphics2D g, BoardLayout layout, String title, String description) {
        int left = layout.left;
        int size = layout.size;
        g.setColor(Style.OVERLAY);
        g.fillRect(left, layout.top, layout.width(), layout.height());
        int centerX = layout.centerX();
        int centerY = layout.centerY();
        int panelX = left + size / 2;
        int panelY = centerY - size * 4;
        g.setColor(Style.PANEL);
        g.fillRect(panelX, panelY, size * 9, size * 7);
        g.setColor(Style.BORDER);
        g.drawRect(panelX, panelY, size * 9 - 1, size * 7 - 1);
        g.setColor(Style.ACCENT);
        int iconY = centerY - size * 3;
        if (engine.isPaused()) {
            g.fillRect(centerX - size / 2, iconY, size / 3, size);
            g.fillRect(centerX + size / 6, iconY, size / 3, size);
        } else {
            g.fillRect(centerX - size / 2, iconY, size, size);
        }

        g.setFont(Style.DISPLAY_FONT.deriveFont(size * 0.95f));
        g.setColor(Style.TEXT);
        drawCentered(g, title, centerX, centerY);
        g.setFont(Style.BODY_FONT.deriveFont(size * 0.45f));
        g.setColor(Style.MUTED_TEXT);
        drawCentered(g, description, centerX, centerY + (int) (size * 1.2));
        if (!engine.isStarted()) {
            g.setFont(Style.SCORE_FONT.deriveFont(size * 0.48f));
            g.setColor(Style.ACCENT);
            drawCentered(g, "최종 점수  " + java.text.NumberFormat.getIntegerInstance().format(engine.getScore()),
                    centerX, centerY + (int) (size * 2.2));
        }
    }

    private void drawLevelNotice(Graphics2D g, BoardLayout layout, int currentLevel) {
        int left = layout.left;
        int top = layout.top;
        int size = layout.size;
        int centerX = layout.centerX();
        g.setColor(Style.OVERLAY);
        g.fillRect(left + size / 2, top + size, size * 9, size * 3);
        g.setColor(Style.BORDER);
        g.drawRect(left + size / 2, top + size, size * 9, size * 3);
        g.setFont(Style.MONO_FONT.deriveFont(size * 0.62f));
        g.setColor(Style.ACCENT);
        double titleOffsetInCells = 2.15;
        drawCentered(g, "LEVEL " + currentLevel, centerX, top + (int) (titleOffsetInCells * size));
        g.setFont(Style.BODY_FONT.deriveFont(size * 0.43f));
        g.setColor(Style.TEXT);
        String description = "블록이 더 빠르게 떨어집니다";
        drawCentered(g, description, centerX, top + (int) ((titleOffsetInCells + 1) * size));
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, centerX - fm.stringWidth(text) / 2, baselineY);
    }
}
