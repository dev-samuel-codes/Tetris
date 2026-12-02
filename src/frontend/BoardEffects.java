package frontend;

import javax.swing.Timer;

import frontend.engine.GameEngine;

// Board에 있던 이펙트 필드 12개와 타이머 4개 분리
final class BoardEffects {
    private static final int COMBO_EFFECT_MS = 900;

    private final GameEngine engine;
    private final Runnable repaint;

    private final Timer levelTimer;
    private final Timer lineFlashTimer;
    private final Timer battleMessageTimer;
    private final Timer comboTimer;

    private String levelMessage = "";
    private String battleMessage = "";
    private int flashRow = -1;
    private int previousLinesRemoved = 0;
    private int previousCombo = 0;
    private int comboShown = 0;
    private long comboStartTime = 0;

    BoardEffects(GameEngine engine, Runnable repaint) {
        this.engine = engine;
        this.repaint = repaint;
        levelTimer = oneShotTimer(1500, () -> levelMessage = "");
        lineFlashTimer = oneShotTimer(120, () -> flashRow = -1);
        battleMessageTimer = oneShotTimer(3000, () -> battleMessage = "");
        // 콤보 이펙트는 16ms마다 다시 그리고, 시간이 지나면 멈춤
        comboTimer = new Timer(16, e -> {
            if (System.currentTimeMillis() - comboStartTime >= COMBO_EFFECT_MS) {
                comboShown = 0;
                ((Timer) e.getSource()).stop();
            }
            repaint.run();
        });
    }

    // 일정 시간 뒤 한 번만 실행돼 효과를 지우고 다시 그리는 타이머
    // (Board 생성자에 똑같은 패턴으로 3번 반복되던 코드를 하나로 모음)
    private Timer oneShotTimer(int delayMs, Runnable clear) {
        Timer timer = new Timer(delayMs, e -> {
            clear.run();
            repaint.run();
        });
        timer.setRepeats(false);
        return timer;
    }

    // 줄이 새로 지워졌으면 소리를 내고 그 줄을 잠깐 번쩍이게 함
    void updateLineClear(int linesRemoved) {
        if (linesRemoved > previousLinesRemoved) {
            SoundManager.playLineClear();
            flashRow = engine.getLastClearedRow();
            lineFlashTimer.restart();
        }
        previousLinesRemoved = linesRemoved;
    }

    // 콤보가 2 이상 -> 콤보 이펙트 시작
    void updateCombo() {
        int combo = engine.getCombo();
        if (combo >= 2 && combo > previousCombo) {
            comboShown = combo;
            comboStartTime = System.currentTimeMillis();
            comboTimer.restart();
        }
        previousCombo = combo;
    }

    // "LEVEL n" 알림 표시
    void showLevel(int level) {
        levelMessage = "LEVEL " + level;
        levelTimer.restart();
    }

    // 대전 메시지 표시
    void showBattleMessage(String message) {
        battleMessage = message;
        battleMessageTimer.restart();
    }

    // 새 게임 시작 시 이펙트 기록 초기화
    void reset() {
        previousLinesRemoved = 0;
        battleMessage = "";
        previousCombo = 0;
        comboShown = 0;
    }

    // 게임 정지 시 이펙트 타이머를 멈춤, 표시 중인 효과 지움
    void stop() {
        comboTimer.stop();
        levelTimer.stop();
        battleMessageTimer.stop();
        levelMessage = "";
        lineFlashTimer.stop();
        flashRow = -1;
    }

    // 그리기용 값 (Board의 그리기 메서드가 읽음)
    String levelMessage() { return levelMessage; }
    String battleMessage() { return battleMessage; }
    int flashRow() { return flashRow; }
    int comboShown() { return comboShown; }

    // 콤보 이펙트 진행률 (0 ~ 1)
    float comboProgress() {
        long elapsed = System.currentTimeMillis() - comboStartTime;
        return Math.min(1f, elapsed / (float) COMBO_EFFECT_MS);
    }
}