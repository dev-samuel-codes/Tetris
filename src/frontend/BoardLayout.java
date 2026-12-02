package frontend;

// 게임판 위치 (left, top), 칸 크기(size) 항상 같이 사용됨 -> 묶음
// 그릴 때마다 창 크기에 맞춰 새로 만들고, 반복되던 좌표 계산 공식을 메서드로 제공
final class BoardLayout {
    final int left;
    final int top;
    final int size;

    private BoardLayout(int left, int top, int size) {
        this.left = left;
        this.top = top;
        this.size = size;
    }

    // 패널 크기에 맞춰 칸 크기와 게임판 위치 계산 (기존 Board의 squareSize, boardLeft, boardTop)
    static BoardLayout fit(int panelWidth, int panelHeight) {
        int size = Math.min(panelWidth / Board.BOARD_WIDTH, panelHeight / Board.BOARD_HEIGHT);
        int left = (panelWidth - Board.BOARD_WIDTH * size) / 2;
        int top = (panelHeight - Board.BOARD_HEIGHT * size) / 2;
        return new BoardLayout(left, top, size);
    }

    // 반복되던 좌표 계산 공식 -> 메서드 분리
    int width() { return Board.BOARD_WIDTH * size; }
    int height() { return Board.BOARD_HEIGHT * size; }
    int centerX() { return left + width() / 2; }
    int centerY() { return top + height() / 2; }

    // 화면 x 좌표
    int cellX(int col) { return left + col * size; }

    // 화면 y 좌표
    int cellY(int row) { return top + (Board.BOARD_HEIGHT - 1 - row) * size; }
}
