package frontend;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import frontend.engine.GameEngine;
import frontend.ai.ClassicAiAssist;
import frontend.style.Style;

// 게임 입력과 타이머를 엔진에 전달하고, 현재 상태를 화면에 표시
public class Board extends JPanel implements ActionListener {

    final static int BOARD_WIDTH = GameEngine.BOARD_WIDTH;
    final static int BOARD_HEIGHT = GameEngine.BOARD_HEIGHT;

    private final transient GameEngine engine = new GameEngine();
    private final Timer timer;
    private final Timer clockTimer;
    private boolean isStopped = false;
    private boolean wasStarted = false;
    private int elapsedSeconds = 0;
    private final JLabel statusbar;      // 테스트가 이름으로 접근해서 남겨 둠
    private final SidePanel sidePanel;   // 테스트가 이름으로 접근해서 남겨 둠
    private final transient BoardHud hud;
    private final transient BoardEffects effects;
    private final transient BoardPainter painter;
    private final String playerNickname;
    private int currentLevel = 1;
    private String scoreSaveStatus = "";
    private boolean defaultKeysEnabled = true;
    private boolean battleMode = false;
    private String pauseReason = "잠시 쉬어 가세요";
    private final Set<Integer> pressedKeys = new HashSet<>();
    private final Map<Integer, Runnable> keyActions = new HashMap<>();
    private final transient ClassicAiAssist aiAssist;
    private boolean wasAiAssistBusy;
    private transient GameOverListener gameOverListener;

    // 게임 종료 인터페이스
    public interface GameOverListener {
        void onGameOver(int score, int linesRemoved, int maxCombo, int elapsedSeconds);
    }

    public Board(JLabel statusbar, SidePanel sidePanel) {
        this(statusbar, sidePanel, false);
    }

    public Board(JLabel statusbar, SidePanel sidePanel, boolean itemMode) {
        setFocusable(true);
        setBackground(Style.BACKGROUND);
        this.sidePanel = sidePanel;
        this.statusbar = statusbar;
        this.engine.setItemMode(itemMode);
        this.playerNickname = ScoreManager.getNickname();
        aiAssist = new ClassicAiAssist(engine, this::updateView);
        hud = new BoardHud(statusbar, sidePanel, engine, aiAssist);
        effects = new BoardEffects(engine, this::repaint);
        painter = new BoardPainter(engine, effects);

        timer = new Timer(400, this);
        clockTimer = new Timer(1000, e -> {
            if (isStopped || !engine.isStarted() || engine.isPaused()
                    || (aiAssist.isBusy() && !aiAssist.isUsed()))
                return;
            elapsedSeconds++;
            hud.showElapsedSeconds(elapsedSeconds);
        });
        addKeyListener(new TAdapter());
        registerKeyActions();
        installKeyBindings();
        getAccessibleContext().setAccessibleName("테트리스 게임판");
        getAccessibleContext().setAccessibleDescription("이동과 회전 키로 블록을 배치하세요. ESC 키는 일시정지와 재개입니다.");
    }

    public void actionPerformed(ActionEvent e) {
        if (isStopped || aiAssist.isBusy())
            return;
        engine.tick();
        updateView();
    }

    int squareSize() {
        int byWidth = getWidth() / BOARD_WIDTH;
        int byHeight = getHeight() / BOARD_HEIGHT;
        return Math.min(byWidth, byHeight);
    }

    int boardLeft() {
        return (getWidth() - BOARD_WIDTH * squareSize()) / 2;
    }

    int boardTop() {
        return (getHeight() - BOARD_HEIGHT * squareSize()) / 2;
    }

    public void disableDefaultKeys() {
        defaultKeysEnabled = false;
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).clear();
        clearPressedKeys();
    }

    public GameEngine getEngine() {
        return engine;
    }

    public void moveLeft() {
        moveHorizontally(true);
    }

    public void moveRight() {
        moveHorizontally(false);
    }

    private void moveHorizontally(boolean left) {
        if (!canPlay())
            return;

        if (left)
            engine.moveLeft();
        else
            engine.moveRight();
        updateView();
    }

    private boolean canPlay() {
        return !isStopped && !aiAssist.isBusy() && engine.isStarted() && !engine.isPaused()
                && engine.getCurrentShape() != Tetrominoes.NO_SHAPE;
    }

    public boolean isRunning() {
        return !isStopped && engine.isStarted();
    }

    // 클래식에서만 한 판에 한 번 사용. AI가 배치하는 동안 직접 조작과 중력을 잠깐 멈춥니다.
    public boolean canUseAiAssist() {
        return !battleMode && !engine.isItemMode() && canPlay() && !aiAssist.isUsed();
    }

    public void startAiAssist() {
        if (!canUseAiAssist()) return;
        clearPressedKeys();
        aiAssist.start();
        updateView();
    }

    public boolean isAiAssistBusy() { return aiAssist.isBusy(); }
    public boolean isAiAssistUsed() { return aiAssist.isUsed(); }
    public String getAiAssistMessage() { return aiAssist.getMessage(); }
    public String getAiAssistButtonText() {
        if (aiAssist.isBusy()) {
            if (!aiAssist.isUsed()) return "AI 준비 중…";
            return String.format(java.util.Locale.ROOT, "AI 도움 · %.1f초", aiAssist.getRemainingMillis() / 1000.0);
        }
        return aiAssist.isUsed() ? "AI 사용 완료" : "AI 도움 · 1회";
    }

    public void rotateLeft() { controlPiece(engine::rotateLeft); }
    public void rotateRight() { controlPiece(engine::rotateRight); }
    public void hardDrop() { controlPiece(engine::dropDown); }
    public void softDrop() { controlPiece(engine::oneLineDown); }

    private void controlPiece(Runnable action) {
        if (!canPlay()) return;
        action.run();
        updateView();
    }

    public void togglePause() {
        setPaused(!engine.isPaused(), "잠시 쉬어 가세요");
    }

    public void setPaused(boolean paused, String reason) {
        if (!isRunning()) return;
        boolean previous = engine.isPaused();
        if (paused) pauseReason = reason;
        if (previous != paused) engine.pause();
        // 포커스 이탈이나 P/ESC로 쉬는 시간은 AI의 5초에 포함하지 않음
        aiAssist.pauseChanged();
        updateView();
        firePropertyChange("paused", previous, engine.isPaused());
    }

    public void clearPressedKeys() {
        pressedKeys.clear();
    }

    private void installKeyBindings() {
        int[] keys = { GameSettings.getLeftKey(), GameSettings.getRightKey(),
                GameSettings.getRotateLeftKey(), GameSettings.getRotateRightKey(),
                GameSettings.getSoftDropKey(), GameSettings.getHardDropKey(),
                GameSettings.getPauseKey(), KeyEvent.VK_ESCAPE };
        for (int key : keys) {
            String press = "game.press." + key;
            String release = "game.release." + key;
            getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key, 0, false), press);
            getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key, 0, true), release);
            getActionMap().put(press, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent event) { handleDefaultKey(key); }
            });
            getActionMap().put(release, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent event) { pressedKeys.remove(key); }
            });
        }
    }

    // Map 사용 -> (조작키,입력) 등록
    private void registerKeyActions() {
        keyActions.put(GameSettings.getLeftKey(), this::moveLeft);
        keyActions.put(GameSettings.getRightKey(), this::moveRight);
        keyActions.put(GameSettings.getRotateLeftKey(), this::rotateLeft);
        keyActions.put(GameSettings.getRotateRightKey(), this::rotateRight);
        keyActions.put(GameSettings.getHardDropKey(), this::hardDrop);
        keyActions.put(GameSettings.getSoftDropKey(), this::softDrop);
    }

    private boolean isPauseKey(int key) {
        return key == GameSettings.getPauseKey() || key == KeyEvent.VK_ESCAPE;
    }

    private boolean isOneShotKey(int key) {
        return isPauseKey(key) || key == GameSettings.getHardDropKey()
                || key == GameSettings.getRotateLeftKey() || key == GameSettings.getRotateRightKey();
    }

    // 입력받은 key 실행
    private boolean handleDefaultKey(int key) {
        if (!defaultKeysEnabled || !isRunning())
            return false;
        if (isOneShotKey(key) && !pressedKeys.add(key))
            return true;
        // 줄 삭제 대기 중에도 일시정지할 수 있습니다.
        if (isPauseKey(key)) {
            togglePause();
            return true;
        }
        if (engine.isPaused())
            return true;
        Runnable action = keyActions.get(key);
        if (action == null)
            return false;
        action.run();
        return true;
    }

    public void start() {
        stop();
        clearPressedKeys();
        effects.reset();
        wasStarted = false;
        currentLevel = 1;
        if (engine.isPaused()) engine.pause();
        elapsedSeconds = 0;
        isStopped = false;
        aiAssist.reset();
        engine.start();
        elapsedSeconds = 0;
        scoreSaveStatus = "";
        hud.reset();
        updateView();
    }

    public void stop() {
        aiAssist.stop();
        isStopped = true;
        clearPressedKeys();
        timer.stop();
        clockTimer.stop();
        effects.stop();
    }

    public void setGameOverListener(GameOverListener listener) {
        this.gameOverListener = listener;
    }

    public void setBattleMode(boolean battleMode) {
        this.battleMode = battleMode;
    }

    private void updateDropSpeed() {
        int newLevel = LevelPolicy.levelFor(engine.getScore());
        timer.setDelay(LevelPolicy.delayFor(newLevel));

        if (newLevel != currentLevel) {
            currentLevel = newLevel;
            effects.showLevel(currentLevel);
        }

        if (battleMode) {
            timer.setDelay(LevelPolicy.BATTLE_DELAY);
            currentLevel = 1;
        }
    }

    private void updateView() {
        updateTimers();
        int currentLinesRemoved = engine.getNumLinesRemoved();
        effects.updateLineClear(currentLinesRemoved);
        effects.updateCombo();
        updateGameOver();
        hud.updateStatusBar(currentLinesRemoved, scoreSaveStatus, pauseReason);
        updateDropSpeed();
        hud.updateSidePanel(currentLinesRemoved, currentLevel);
        if (wasAiAssistBusy && !aiAssist.isBusy()) clearPressedKeys();
        wasAiAssistBusy = aiAssist.isBusy();
        firePropertyChange("aiAssist", null, getAiAssistButtonText());
        repaint();
    }

    private void updateTimers() {
        if (!isStopped && engine.isStarted() && !engine.isPaused()) {
            if (aiAssist.isBusy()) timer.stop();
            else timer.start();
            if (aiAssist.isBusy() && !aiAssist.isUsed()) clockTimer.stop();
            else clockTimer.start();
        } else {
            timer.stop();
            clockTimer.stop();
        }
    }

    private void updateGameOver() {
        if (wasStarted && !engine.isStarted()) {
            aiAssist.stop();
            SoundManager.stopBgm();
            SoundManager.playGameOver();
            // 1PC 대전의 두 보드는 같은 닉네임을 사용하므로 싱글 랭킹에 저장하지 않음
            if (!battleMode) {
                saveGameOverScore();
            }

            // 싱글 게임은 등록된 종료 리스너에 결과 전달
            if (gameOverListener != null && !battleMode) {
                gameOverListener.onGameOver(engine.getScore(), engine.getNumLinesRemoved(),
                        engine.getMaxCombo(), elapsedSeconds);
            }
        }
        wasStarted = engine.isStarted();
    }

    private void saveGameOverScore() {
        scoreSaveStatus = GameScoreSaver.SAVING;
        GameScoreSaver.save(engine.isItemMode(), playerNickname, engine.getScore(), (status, detail) -> {
            if (!isStopped) {
                scoreSaveStatus = status;
                hud.showSaveResult(status, detail);
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        int size = squareSize();
        if (size <= 0)
            return;

        int left = boardLeft();
        int top = boardTop();
        Graphics2D graphics = (Graphics2D) g.create();
        try {
            painter.paint(graphics, left, top, size, currentLevel);
        } finally {
            graphics.dispose();
        }
    }

    public void showBattleMessage(String message) {
        effects.showBattleMessage(message);
        repaint();
    }

    class TAdapter extends KeyAdapter {
        @Override public void keyPressed(KeyEvent event) {
            // 포커스된 Board의 이벤트는 여기서 소비해 키 바인딩과 중복 실행하지 않습니다.
            if (handleDefaultKey(event.getKeyCode())) event.consume();
        }
        @Override public void keyReleased(KeyEvent event) {
            pressedKeys.remove(event.getKeyCode());
        }
    }
}
