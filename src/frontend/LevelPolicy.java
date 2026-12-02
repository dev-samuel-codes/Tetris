package frontend;

public class LevelPolicy {
    // 각 레벨이 되는 최소 점수 (0번 칸 = 레벨 1)
    private static final int[] LEVEL_SCORES = {0, 50, 100, 150, 200};
    // 레벨별 낙하 간격(ms), 작을수록 빠름
    private static final int[] DROP_DELAYS = {400, 350, 300, 250, 200};
    // 대전 모드는 레벨과 상관없이 고정 속도
    static final int BATTLE_DELAY = 250;

    private LevelPolicy() {
    }

    // 점수를 받아 레벨(1~5)을 계산
    static int levelFor(int score) {
        int level = 1;
        for (int i = 1; i < LEVEL_SCORES.length; i++) {
            if (score >= LEVEL_SCORES[i])
                level = i + 1;
        }
        return level;
    }

    // 레벨을 받아 낙하 간격(ms)을 돌려줌
    static int delayFor(int level) {
        return DROP_DELAYS[level - 1];
    }
}