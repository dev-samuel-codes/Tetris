package shared.ai;

// 고정 블록만 아래쪽 행부터 저장하며, 현재 움직이는 블록은 별도로 전달합니다.
public final class AiAssistState {
    private static final String INVALID_PIECE = "AI 도움 블록 상태가 올바르지 않습니다.";
    private final String board;
    private final int piece;
    private final Position position;

    // 도움 요청의 현재 위치와 응답의 목표 위치에 같은 보드 경계를 적용합니다.
    static final class Position {
        final int rotation;
        final int x;
        final int y;

        Position(int rotation, int x, int y, String errorMessage) {
            if (rotation < 0 || rotation > 3 || x < 0 || x > 9 || y < 0 || y > 21) {
                throw new IllegalArgumentException(errorMessage);
            }
            this.rotation = rotation;
            this.x = x;
            this.y = y;
        }
    }

    public AiAssistState(String board, int piece, int rotation, int x, int y) {
        if (board == null || board.length() != 220) {
            throw new IllegalArgumentException("AI 도움 보드는 220칸이어야 합니다.");
        }
        for (int i = 0; i < board.length(); i++) {
            if (board.charAt(i) < '0' || board.charAt(i) > '7') {
                throw new IllegalArgumentException("AI 도움 보드에는 고정 블록 번호 0~7만 사용할 수 있습니다.");
            }
        }
        if (piece < 1 || piece > 7 || (piece == 5 && rotation != 0)) {
            throw new IllegalArgumentException(INVALID_PIECE);
        }
        this.board = board;
        this.piece = piece;
        this.position = new Position(rotation, x, y, INVALID_PIECE);
    }

    public String getBoard() { return board; }
    public int getPiece() { return piece; }
    public int getRotation() { return position.rotation; }
    public int getX() { return position.x; }
    public int getY() { return position.y; }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof AiAssistState)) return false;
        AiAssistState state = (AiAssistState) other;
        return piece == state.piece && getRotation() == state.getRotation() && getX() == state.getX()
                && getY() == state.getY() && board.equals(state.board);
    }

    @Override public int hashCode() {
        int result = board.hashCode();
        result = 31 * result + piece;
        result = 31 * result + getRotation();
        result = 31 * result + getX();
        return 31 * result + getY();
    }
}
