package shared.ai;

// 경로: L/R 이동, A/C 회전, D 한 칸 내리기, 마지막 H 하드 드롭.
public final class AiAssistPlan {
    private final AiAssistState.Position target;
    private final String path;

    public AiAssistPlan(int rotation, int x, int y, String path) {
        this.target = new AiAssistState.Position(rotation, x, y, "AI 도움 목표 위치가 올바르지 않습니다.");
        if (path == null || path.length() > 256 || !path.matches("[LRACD]*H")) {
            throw new IllegalArgumentException("AI 도움 이동 경로가 올바르지 않습니다.");
        }
        this.path = path;
    }

    public int getRotation() { return target.rotation; }
    public int getX() { return target.x; }
    public int getY() { return target.y; }
    public String getPath() { return path; }
}
