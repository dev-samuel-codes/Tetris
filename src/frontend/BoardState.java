package frontend;

// Board의 게임 상태
enum BoardState {
    STOPPED,       // 정지
    ENDED,         // 게임 시작 전 or 게임 오버
    PAUSED,        // 일시정지
    AI_PREPARING,  // AI 도움 준비 중 (시간 안 셈)
    AI_PLAYING,    // AI가 블록을 놓는 중 (시간은 셈)
    PLAYING;       // 진행중

    // 진행중?
    boolean isRunning() { return this != STOPPED && this != ENDED; }

    // 블록 내려오는중?
    boolean dropsBlocks() { return this == PLAYING; }

    // 경과 시간 진행중?
    boolean countsTime() { return this == PLAYING || this == AI_PLAYING; }
}


