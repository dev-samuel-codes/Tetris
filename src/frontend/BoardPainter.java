package frontend;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import frontend.engine.GameEngine;
import frontend.style.Style;

// 게임판(격자, 블록, 고스트, 이펙트, 오버레이) 그리기 기능 클래스
// Board의 paintComponent()와 draw 메서드들을 분리
final class BoardPainter {
    private static final int BOARD_WIDTH = Board.BOARD_WIDTH;
    private static final int BOARD_HEIGHT = Board.BOARD_HEIGHT;

    private final GameEngine engine;
    private final BoardEffects effects;

    BoardPainter(GameEngine engine, BoardEffects effects) {
        this.engine = engine;
        this.effects = effects;
    }

    // Board의 paintComponent()에 있던 그리기 순서를 그대로 옮김
    void paint(Graphics2D graphics, int left, int top, int size, int currentLevel) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawGrid(graphics, left, top, size);
        drawPieces(graphics, left, top, size);

        // 줄 삭제 순간 흰색 플래시 표시
        if (effects.flashRow() >= 0) {
            graphics.setColor(new java.awt.Color(255, 255, 255, 180));
            int screenY = top + (BOARD_HEIGHT - 1 - effects.flashRow()) * size;
            graphics.fillRect(left, screenY, BOARD_WIDTH * size, size);
        }
        if (engine.isFogActive()) {
            drawFog(graphics, left, top, size);
        }

        if (!effects.battleMessage().isEmpty()) {
            drawBattleMessage(graphics, left, top, size);
        }
        if (effects.comboShown() >= 2) {
            drawComboEffect(graphics, left, top, size);
        }
        if (engine.isPaused()) {
            drawOverlay(graphics, left, top, size, "PAUSED", GameSettings.keyName(GameSettings.getPauseKey()) + " / ESC · 계속하기");
        } else if (!engine.isStarted()) {
            drawOverlay(graphics, left, top, size, "GAME OVER", "결과 창에서 다시 도전하세요");
        } else if (!effects.levelMessage().isEmpty()) {
            drawLevelNotice(graphics, left, top, size, currentLevel);
        }
    }

    // 콤보 이펙트
    private void drawComboEffect(Graphics2D g, int left, int top, int size) {
        float t = effects.comboProgress(); // 콤보 이미지 지속시간
        float alpha = t < 0.6f ? 1f : 1f - (t - 0.6f) / 0.4f;      // 서서히 사라지게

        // 콤보별 색상 주황,금,보라
        int comboShown = effects.comboShown();
        Color color = comboShown >= 4 ? Style.PINK : comboShown == 3 ? Style.GOLD : Style.ACCENT;

        Graphics2D effect = (Graphics2D) g.create();
        try {
            effect.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, alpha)));
            effect.setFont(Style.DISPLAY_FONT.deriveFont(size * 1.1f));
            String text = "COMBO x" + comboShown;
            int centerX = left + BOARD_WIDTH * size / 2;
            int baselineY = top + BOARD_HEIGHT * size / 2;

            effect.setColor(Style.BOARD_BACKGROUND);
            drawCentered(effect, text, centerX + 2, baselineY + 2);
            effect.setColor(color);
            drawCentered(effect, text, centerX, baselineY);
        } finally {
            effect.dispose();
        }
    }

    // 안개 아이템 : 보드 위쪽 가림, 경계는 1칸마다 흐리게 품
    private static final int FOG_ROWS = 8;
    private void drawFog(Graphics2D g, int left, int top, int size) {
        int width = BOARD_WIDTH * size;
        int fogHeight = FOG_ROWS * size;
        Color fog = new Color(0x5A, 0x60, 0x6E);
        int fogAlpha = 225;

        // 위쪽 : 거의 안보임
        g.setColor(new Color(fog.getRed(), fog.getGreen(), fog.getBlue(), fogAlpha));
        g.fillRect(left, top, width, fogHeight - size);

        // 마지막 : 그라데이션
        g.setPaint(new GradientPaint(left, top + fogHeight - size,
                new Color(fog.getRed(), fog.getGreen(), fog.getBlue(), fogAlpha),
                left, top + fogHeight,
                new Color(fog.getRed(), fog.getGreen(), fog.getBlue(), 0)));
        g.fillRect(left, top + fogHeight - size, width, size);

        // 먹구름 글자를 가운데 표시
        String text = "먹구름";
        g.setFont(Style.BUTTON_FONT.deriveFont((float) Math.max(10, size * .7)));
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(Style.MUTED_TEXT);
        g.drawString(text, left + (width - metrics.stringWidth(text)) / 2,
                top + fogHeight / 2 + metrics.getAscent() / 2);
    }

    private void drawGrid(Graphics2D g, int left, int top, int size) {
        int width = BOARD_WIDTH * size;
        int height = BOARD_HEIGHT * size;
        g.setColor(Style.BOARD_BACKGROUND);
        g.fillRect(left, top, width, height);
        g.setColor(Style.BOARD_GRID);
        for (int x = 1; x < BOARD_WIDTH; x++)
            g.drawLine(left + x * size, top, left + x * size, top + height - 1);
        for (int y = 1; y < BOARD_HEIGHT; y++)
            g.drawLine(left, top + y * size, left + width - 1, top + y * size);
        g.setColor(Style.BOARD_BORDER);
        g.drawRect(left, top, width - 1, height - 1);
    }

    private void drawPieces(Graphics2D g, int left, int top, int size) {
        // 현재 블록이 착지할 위치를 반투명하게 표시 (안개아이템 시 제외)
        if (!engine.isFogActive() && engine.getCurrentShape() != Tetrominoes.NO_SHAPE) {
            drawGhostPiece(g, left, top, size);
        }

        for (int i = 0; i < BOARD_HEIGHT; ++i) {
            for (int j = 0; j < BOARD_WIDTH; ++j) {
                Tetrominoes shape = engine.shapeAt(j, BOARD_HEIGHT - i - 1);
                if (shape != Tetrominoes.NO_SHAPE) {
                    BlockPainter.drawSquare(g, left + j * size, top + i * size, size,
                            shape, engine.getItemTypeAt(j, BOARD_HEIGHT - i - 1));
                }
            }
        }

        if (engine.getCurrentShape() != Tetrominoes.NO_SHAPE) {
            for (int i = 0; i < 4; ++i) {
                int x = engine.getCurrentX() + engine.getPieceX(i);
                int y = engine.getCurrentY() - engine.getPieceY(i);
                BlockPainter.drawSquare(g, left + x * size, top + (BOARD_HEIGHT - y - 1) * size,
                        size, engine.getCurrentShape(),
                        engine.isCurrentPieceItem() && i == engine.getCurrentItemCellIndex()
                                ? engine.getCurrentItemType() : null);
            }
        }
    }

    // 현재 블록이 착지할 위치에 고스트 피스 표시
    private void drawGhostPiece(Graphics2D g, int left, int top, int size) {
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
                        left + x * size,
                        top + (BOARD_HEIGHT - y - 1) * size,
                        size,
                        engine.getCurrentShape());
            }
        } finally {
            ghostGraphics.dispose();
        }
    }

    private void drawBattleMessage(Graphics2D g, int left, int top, int size) {
        int centerX = left + BOARD_WIDTH * size / 2;
        int centerY = top + BOARD_HEIGHT * size / 2;

        g.setFont(Style.DISPLAY_FONT.deriveFont((float) (size * 1.1)));
        g.setColor(Style.GOLD);

        String battleMessage = effects.battleMessage();
        int textWidth = g.getFontMetrics().stringWidth(battleMessage);
        g.drawString(battleMessage, centerX - textWidth / 2, centerY);
    }

    private void drawOverlay(Graphics2D g, int left, int top, int size, String title, String description) {
        g.setColor(Style.OVERLAY);
        g.fillRect(left, top, BOARD_WIDTH * size, BOARD_HEIGHT * size);
        int centerX = left + BOARD_WIDTH * size / 2;
        int centerY = top + BOARD_HEIGHT * size / 2;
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

    private void drawLevelNotice(Graphics2D g, int left, int top, int size, int currentLevel) {
        int centerX = left + BOARD_WIDTH * size / 2;
        g.setColor(Style.OVERLAY);
        g.fillRect(left + size / 2, top + size, size * 9, size * 3);
        g.setColor(Style.BORDER);
        g.drawRect(left + size / 2, top + size, size * 9, size * 3);
        g.setFont(Style.MONO_FONT.deriveFont(size * 0.62f));
        g.setColor(Style.ACCENT);
        drawCentered(g, "LEVEL " + currentLevel, centerX, top + (int) (2.15 * size));
        g.setFont(Style.BODY_FONT.deriveFont(size * 0.43f));
        g.setColor(Style.TEXT);
        String description = "블록이 더 빠르게 떨어집니다";
        drawCentered(g, description, centerX, top + (int) (3.15 * size));
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, centerX - fm.stringWidth(text) / 2, baselineY);
    }
}