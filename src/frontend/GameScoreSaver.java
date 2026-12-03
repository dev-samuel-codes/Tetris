package frontend;

import java.util.function.BiConsumer;

import shared.score.ScoreMode;

// Board의 saveGameOverScore()가 직접 하던 모드 결정과 결과 해석을 분리
final class GameScoreSaver {
    static final String SAVING = "점수 저장 중";

    private GameScoreSaver() {
    }

    // 점수 저장을 요청, 결과가 오면 (상태 문구, 상세 설명)을 callback으로 넘겨줌
    static void save(boolean itemMode, String nickname, int score, BiConsumer<String, String> callback) {
        ScoreMode mode = itemMode ? ScoreMode.ITEM : ScoreMode.CLASSIC;
        ScoreManager.saveScore(mode, nickname, score, result -> {
            callback.accept(saveStatus(result), result.getMessage() + " · " + result.getDetail());
        });
    }

    private static String saveStatus(ScoreManager.Result<?> result) {
        if (result.isSuccess()) {
            return "서버 저장 완료";
        }
        return result.isPending() ? "재전송 대기" : "저장 실패";
    }
}
