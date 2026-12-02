package frontend;

import frontend.ai.ClassicAiAssist;
import frontend.engine.GameEngine;

import javax.swing.*;

// 게임 상태 표시 기능 (아래 상태바, 사이드 패널)
// Board의 updateStatusBar(), updateSidePanel()이 직접 하던 표시 기능 분리
final class BoardHud {
    private final JLabel statusbar;
    private final SidePanel sidePanel;
    private final GameEngine engine;
    private final ClassicAiAssist aiAssist;

    BoardHud(JLabel statusbar, SidePanel sidePanel, GameEngine engine, ClassicAiAssist aiAssist) {
        this.statusbar = statusbar;
        this.sidePanel = sidePanel;
        this.engine = engine;
        this.aiAssist = aiAssist;
    }

    // 상황에 맞는 문구를 골라 상태바에 표시
    // 우선순위: 게임 종료 > 일시정지 > AI 진행 중 > AI 실패 > 최근 아이템 > 제거한 줄
    void updateStatusBar(int linesRemoved, String scoreSaveStatus, String pauseReason) {
        if (!engine.isStarted()) {
            statusbar.setText(scoreSaveStatus.isEmpty() ? "게임 종료" : scoreSaveStatus);
        } else if (engine.isPaused()) {
            statusbar.setText("일시정지 · " + pauseReason);
        } else if (aiAssist.isBusy()) {
            statusbar.setText(aiAssist.getMessage());
        } else if (!aiAssist.isUsed() && !aiAssist.getMessage().isEmpty()) {
            statusbar.setText("AI 도움 실패 · 버튼에 마우스를 올려 확인해 주세요");
        } else if (engine.isItemMode() && !engine.getLastItemName().isEmpty()) {
            statusbar.setText("최근 아이템: " + engine.getLastItemName());
        } else {
            statusbar.setText("제거한 줄: " + linesRemoved);
        }
    }

    // 점수, 줄 수, 레벨, 아이템, 다음 블록 사이드 패널에 표시
    void updateSidePanel(int linesRemoved, int level) {
        sidePanel.setScore(engine.getScore());
        sidePanel.setLinesRemoved(linesRemoved);
        sidePanel.setLevel(level);
        sidePanel.setItemStatus(engine.getLastItemType());
        sidePanel.setItemMode(engine.isItemMode());
        sidePanel.setNextShape(engine.getNextShape());
    }

    // 점수 저장 결과를 상태바에 표시
    void showSaveResult(String status, String detail) {
        statusbar.setText(status);
        statusbar.setToolTipText(detail);
    }

    // 경과 시간을 사이드 패널에 표시
    void showElapsedSeconds(int seconds) {
        sidePanel.setElapsedSeconds(seconds);
    }

    // 새 게임을 시작할 때 표시 초기화
    void reset() {
        statusbar.setToolTipText(null);
        sidePanel.setElapsedSeconds(0);
    }
}