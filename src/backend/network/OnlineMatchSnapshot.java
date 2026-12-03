package backend.network;

import backend.network.OnlineMatchService.Connection;
import backend.network.OnlineMatchService.Phase;
import backend.network.OnlineMatchService.Room;
import frontend.Tetrominoes;
import frontend.engine.GameEngine;
import java.util.concurrent.TimeUnit;
import shared.network.OnlineFrame;

// 서비스의 상태 잠금 안에서 두 플레이어의 경기 상태를 한 프레임으로 복사합니다.
final class OnlineMatchSnapshot {
    private OnlineMatchSnapshot() {
    }

    static OnlineFrame capture(Connection connection, long now) {
        Room room = connection.room;
        long elapsed = 0;
        if (room.startAt != 0 && room.phase != Phase.COUNTDOWN && room.phase != Phase.WAITING) {
            long end = room.phase == Phase.FINISHED ? room.finishedAt : now;
            elapsed = Math.max(0, end - room.startAt);
        }
        long countdown = room.phase == Phase.COUNTDOWN ? Math.max(0, room.startAt - now) : 0;
        OnlineFrame.MatchState match = new OnlineFrame.MatchState(room.phase.name(), room.winner, room.reason,
                TimeUnit.NANOSECONDS.toMillis(elapsed), TimeUnit.NANOSECONDS.toMillis(countdown));
        return new OnlineFrame(room.code, connection.seat, match,
                player(room.players[0]), player(room.players[1]));
    }

    // 플레이어의 보드와 아이템 상태를 네트워크 전송용으로 만듦
    private static OnlineFrame.Player player(Connection connection) {
        int[] cells = new int[GameEngine.BOARD_WIDTH * GameEngine.BOARD_HEIGHT];
        int[] itemTypes = new int[GameEngine.BOARD_WIDTH * GameEngine.BOARD_HEIGHT];
        if (connection == null)
            return new OnlineFrame.Player("", false, 0, 0, false,
                    new OnlineFrame.Board(0, cells, itemTypes), OnlineFrame.Effects.NONE);
        GameEngine engine = connection.engine;
        copySettledBoard(engine, cells, itemTypes);
        overlayFallingPiece(engine, cells, itemTypes);
        return new OnlineFrame.Player(connection.nickname, connection.ready,
                engine.getScore(), engine.getNumLinesRemoved(), engine.isStarted(),
                new OnlineFrame.Board(engine.getNextShape().ordinal(), cells, itemTypes),
                new OnlineFrame.Effects(engine.isFogActive(), engine.getFogRemaining(),
                        engine.getRotationLockRemaining()));
    }

    private static void copySettledBoard(GameEngine engine, int[] cells, int[] itemTypes) {
        for (int y = 0; y < GameEngine.BOARD_HEIGHT; y++) {
            for (int x = 0; x < GameEngine.BOARD_WIDTH; x++) {
                int index = y * GameEngine.BOARD_WIDTH + x;
                cells[index] = engine.shapeAt(x, y).ordinal();
                GameEngine.ItemType item = engine.getItemTypeAt(x, y);
                if (item != null)
                    itemTypes[index] = item.ordinal() + 1;
            }
        }
    }

    private static void overlayFallingPiece(GameEngine engine, int[] cells, int[] itemTypes) {
        Tetrominoes shape = engine.getCurrentShape();
        if (!engine.isStarted() || shape == Tetrominoes.NO_SHAPE)
            return;
        GameEngine.ItemType item = engine.getCurrentItemType();
        for (int i = 0; i < 4; i++) {
            int x = engine.getCurrentX() + engine.getPieceX(i);
            int y = engine.getCurrentY() - engine.getPieceY(i);
            int index = y * GameEngine.BOARD_WIDTH + x;
            cells[index] = shape.ordinal();
            if (item != null && engine.isCurrentPieceItem() && i == engine.getCurrentItemCellIndex())
                itemTypes[index] = item.ordinal() + 1;
        }
    }

}
