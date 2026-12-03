package shared.network;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Base64;

// 서버가 계산한 두 보드를 한 묶음으로 전달. 화면에서는 받은 상태만 그림
// 나중에 관전이나 재접속을 추가하면 프로토콜 버전별 코덱을 나눠도 괜찮을 것 같음
public final class OnlineFrame {
    public static final int WIDTH = 10;
    public static final int HEIGHT = 22;
    public static final int MAX_LINE_LENGTH = 2048;
    private final String roomCode;
    private final int seat;
    private final MatchState match;
    private final Player[] players;
    private static final String FINISHED = "FINISHED";

    public OnlineFrame(String roomCode, int seat, MatchState match, Player first, Player second) {
        if (roomCode == null || !roomCode.matches("[A-Z0-9]{6}") || seat < 0 || seat > 1
                || match == null || first == null || second == null)
            throw new IllegalArgumentException("온라인 경기 상태가 올바르지 않습니다.");
        this.roomCode = roomCode;
        this.seat = seat;
        this.match = match;
        this.players = new Player[] { first, second };
    }

    public static final class MatchState {
        private final String phase;
        private final int winner;
        private final String reason;
        private final long elapsedMillis;
        private final long countdownMillis;

        public MatchState(String phase, int winner, String reason, long elapsedMillis, long countdownMillis) {
            if (!oneOf(phase, "WAITING", "COUNTDOWN", "PLAYING", FINISHED)
                    || winner < -1 || winner > 1
                    || !oneOf(reason, "NONE", "SCORE", "DISCONNECT", "LEFT", "EXPIRED")
                    || elapsedMillis < 0 || countdownMillis < 0 || countdownMillis > 3000)
                throw new IllegalArgumentException("온라인 경기 상태가 올바르지 않습니다.");
            if (!FINISHED.equals(phase) && (winner != -1 || !"NONE".equals(reason)))
                throw new IllegalArgumentException("진행 중인 경기에는 승패 결과가 없습니다.");
            this.phase = phase;
            this.winner = winner;
            this.reason = reason;
            this.elapsedMillis = elapsedMillis;
            this.countdownMillis = countdownMillis;
        }

        private static boolean oneOf(String value, String... choices) {
            for (String choice : choices)
                if (choice.equals(value))
                    return true;
            return false;
        }
    }

    public String getRoomCode() { return roomCode; }
    public int getSeat() { return seat; }
    public String getPhase() { return match.phase; }
    public int getWinner() { return match.winner; }
    public String getReason() { return match.reason; }
    public long getElapsedMillis() { return match.elapsedMillis; }
    public long getCountdownMillis() { return match.countdownMillis; }
    public Player getPlayer(int index) { return players[index]; }
    public boolean isFinished() { return FINISHED.equals(match.phase); }

    public String encode() {
        StringBuilder line = new StringBuilder("ONLINE/1 STATE ");
        line.append(roomCode).append(' ').append(seat).append(' ').append(match.phase).append(' ')
                .append(match.winner).append(' ').append(match.reason).append(' ').append(match.elapsedMillis)
                .append(' ').append(match.countdownMillis);
        for (Player player : players) {
            line.append(' ').append(player.nickname.isEmpty() ? "-" : encodeNickname(player.nickname))
                    .append(' ').append(player.ready ? 1 : 0).append(' ').append(player.score)
                    .append(' ').append(player.lines).append(' ').append(player.alive ? 1 : 0)
                    .append(' ').append(player.board.nextShape).append(' ');
            for (int cell : player.board.cells)
                line.append((char) ('0' + cell));
            line.append(' ');
            for (int item : player.board.itemTypes)
                line.append((char) ('0' + item));
            line.append(' ').append(player.effects.fogActive ? 1 : 0)
                    .append(' ').append(player.effects.fogRemaining)
                    .append(' ').append(player.effects.rotationLockRemaining);
        }
        return line.toString();
    }

    // 길이·토큰·칸 범위를 확인한 뒤에만 화면에 넘겨 잘못된 응답으로 화면이 깨지는 경우 방지
    public static OnlineFrame parse(String line) throws IOException {
        try {
            if (line == null || line.length() > MAX_LINE_LENGTH)
                throw new IllegalArgumentException();
            String[] parts = line.split(" ", -1);
            if (parts.length != 31 || !"ONLINE/1".equals(parts[0]) || !"STATE".equals(parts[1]))
                throw new IllegalArgumentException();
            MatchState match = new MatchState(parts[4],
                    "-1".equals(parts[5]) ? -1 : integer(parts[5]), parts[6],
                    number(parts[7]), number(parts[8]));
            return new OnlineFrame(parts[2], integer(parts[3]), match, player(parts, 9), player(parts, 20));
        } catch (IllegalArgumentException e) {
            throw new IOException("온라인 경기 응답 형식이 올바르지 않습니다.", e);
        }
    }

    private static Player player(String[] parts, int offset) throws IOException {
        String nickname = "-".equals(parts[offset]) ? "" : decodeNickname(parts[offset]);
        Board board = new Board(integer(parts[offset + 5]), grid(parts[offset + 6]), grid(parts[offset + 7]));
        Effects effects = new Effects(bit(parts[offset + 8]), integer(parts[offset + 9]), integer(parts[offset + 10]));
        return new Player(nickname, bit(parts[offset + 1]), integer(parts[offset + 2]),
                integer(parts[offset + 3]), bit(parts[offset + 4]), board, effects);
    }

    private static int[] grid(String token) {
        if (token.length() != WIDTH * HEIGHT)
            throw new IllegalArgumentException();
        int[] values = new int[token.length()];
        for (int i = 0; i < values.length; i++)
            values[i] = token.charAt(i) - '0';
        return values;
    }

    private static boolean bit(String value) {
        if (!"0".equals(value) && !"1".equals(value))
            throw new IllegalArgumentException();
        return "1".equals(value);
    }

    private static long number(String value) {
        if (!value.matches("\\d{1,19}"))
            throw new IllegalArgumentException();
        return Long.parseLong(value);
    }

    private static int integer(String value) {
        long result = number(value);
        if (result > Integer.MAX_VALUE)
            throw new IllegalArgumentException();
        return (int) result;
    }

    private static String encodeNickname(String nickname) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(nickname.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodeNickname(String token) throws IOException {
        String name = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(Base64.getUrlDecoder().decode(token))).toString();
        checkNickname(name);
        if (name.isEmpty() || !encodeNickname(name).equals(token))
            throw new IllegalArgumentException();
        return name;
    }

    private static void checkNickname(String name) {
        if (!Normalizer.isNormalized(name, Normalizer.Form.NFC)
                || name.codePointCount(0, name.length()) > 16
                || !name.codePoints().allMatch(point -> Character.isLetterOrDigit(point) || point == '_' || point == '-'))
            throw new IllegalArgumentException("닉네임이 올바르지 않습니다.");
    }

    public static final class Board {
        private final int nextShape;
        private final int[] cells;
        private final int[] itemTypes;

        public Board(int nextShape, int[] cells, int[] itemTypes) {
            if (nextShape < 0 || nextShape > 7 || cells == null || cells.length != WIDTH * HEIGHT
                    || itemTypes == null || itemTypes.length != WIDTH * HEIGHT)
                throw new IllegalArgumentException("보드 상태가 올바르지 않습니다.");
            this.nextShape = nextShape;
            this.cells = cells.clone();
            this.itemTypes = itemTypes.clone();
            for (int cell : this.cells)
                if (cell < 0 || cell > 7)
                    throw new IllegalArgumentException("보드의 블록 값이 올바르지 않습니다.");
            for (int item : this.itemTypes)
                if (item < 0 || item > 8)
                    throw new IllegalArgumentException("아이템 값이 올바르지 않습니다.");
        }
    }

    public static final class Effects {
        public static final Effects NONE = new Effects(false, 0, 0);
        private final boolean fogActive;
        private final int fogRemaining;
        private final int rotationLockRemaining;

        public Effects(boolean fogActive, int fogRemaining, int rotationLockRemaining) {
            if (fogRemaining < 0 || rotationLockRemaining < 0)
                throw new IllegalArgumentException("아이템 효과의 남은 블록 수가 올바르지 않습니다.");
            this.fogActive = fogActive;
            this.fogRemaining = fogRemaining;
            this.rotationLockRemaining = rotationLockRemaining;
        }
    }

    public static final class Player {
        private final String nickname;
        private final boolean ready;
        private final int score;
        private final int lines;
        private final boolean alive;
        private final Board board;
        private final Effects effects;

        public Player(String nickname, boolean ready, int score, int lines, boolean alive,
                      Board board, Effects effects) {
            this.nickname = nickname == null ? "" : nickname;
            checkNickname(this.nickname);
            if (score < 0 || lines < 0 || board == null || effects == null)
                throw new IllegalArgumentException("플레이어 상태가 올바르지 않습니다.");
            this.ready = ready;
            this.score = score;
            this.lines = lines;
            this.alive = alive;
            this.board = board;
            this.effects = effects;
        }

        public String getNickname() { return nickname; }
        public boolean isReady() { return ready; }
        public int getScore() { return score; }
        public int getLines() { return lines; }
        public boolean isAlive() { return alive; }
        public int getNextShape() { return board.nextShape; }
        public int[] getCells() { return board.cells.clone(); }
        // 각 칸의 아이템 종류 반환
        public int[] getItemTypes() {
            return board.itemTypes.clone();
        }
        // 안개 효과가 현재 활성화되어 있는지 반환
        public boolean isFogActive() {
            return effects.fogActive;
        }

        // 안개 효과가 몇 블록 남았는지 반환
        public int getFogRemaining() {
            return effects.fogRemaining;
        }
        // 회전 금지가 몇 블록 남았는지 반환
        public int getRotationLockRemaining() {
            return effects.rotationLockRemaining;
        }
    }
}
