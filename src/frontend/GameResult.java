package frontend;

import frontend.engine.GameEngine;

public final class GameResult {
    private final int score;
    private final int linesRemoved;
    private final int maxCombo;
    private final int elapsedSeconds;

    GameResult(GameEngine engine, int elapsedSeconds) {
        this(engine.getScore(), engine.getNumLinesRemoved(), engine.getMaxCombo(), elapsedSeconds);
    }

    public GameResult(int score, int linesRemoved, int maxCombo, int elapsedSeconds) {
        this.score = score;
        this.linesRemoved = linesRemoved;
        this.maxCombo = maxCombo;
        this.elapsedSeconds = elapsedSeconds;
    }

    public int getScore() {
        return score;
    }

    public int getLinesRemoved() {
        return linesRemoved;
    }

    public int getMaxCombo() {
        return maxCombo;
    }

    public int getElapsedSeconds() {
        return elapsedSeconds;
    }
}
