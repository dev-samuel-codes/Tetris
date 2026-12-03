// 블록 스타일을 만드는 파일

package frontend;

import java.util.Random;

public class Shape {

	private static final Random RANDOM = new Random();

	private static final int[][][] COORDS_TABLE = { { { 0, 0 }, { 0, 0 }, { 0, 0 }, { 0, 0 } },
			{ { 0, -1 }, { 0, 0 }, { -1, 0 }, { -1, 1 } }, { { 0, -1 }, { 0, 0 }, { 1, 0 }, { 1, 1 } },
			{ { 0, -1 }, { 0, 0 }, { 0, 1 }, { 0, 2 } }, { { -1, 0 }, { 0, 0 }, { 1, 0 }, { 0, 1 } },
			{ { 0, 0 }, { 1, 0 }, { 0, 1 }, { 1, 1 } }, { { -1, -1 }, { 0, -1 }, { 0, 0 }, { 0, 1 } },
			{ { 1, -1 }, { 0, -1 }, { 0, 0 }, { 0, 1 } }, { { 0, 0 }, { 1, 0 }, { 0, 1 }, { 1, 1 } } };

	private Tetrominoes pieceShape; //현재블록의 종류
	private final int[][] coords; // 현재 블록을 구성하는 네칸의 상대좌표
	private int itemCellIndex = -1; //네 칸중 아이템이 들어있는 칸의 번호

	public Shape() {
		coords = new int[4][2];
		setShape(Tetrominoes.NO_SHAPE);
	}

	public void setShape(Tetrominoes shape) {
		int[][] cells = COORDS_TABLE[shape.ordinal()];
		for (int i = 0; i < cells.length; i++) {
			System.arraycopy(cells[i], 0, coords[i], 0, cells[i].length);
		}
		pieceShape = shape;
		itemCellIndex = -1;
	}

	private void setX(int index, int x) {
		coords[index][0] = x;
	}

	private void setY(int index, int y) {
		coords[index][1] = y;
	}

	public int x(int index) {
		return coords[index][0];
	}

	public int y(int index) {
		return coords[index][1];
	}

	public Tetrominoes getShape() {
		return pieceShape;
	}

	public boolean hasItem() {
		return itemCellIndex >= 0 && itemCellIndex < 4;
	}

	public void setItemCell(int itemCellIndex) {
		if (itemCellIndex < 0 || itemCellIndex >= 4) {
			this.itemCellIndex = -1;
			return;
		}
		this.itemCellIndex = itemCellIndex;
	}

	public int getItemCellIndex() {
		return itemCellIndex;
	}

	public void clearItem() {
		itemCellIndex = -1;
	}

	public void setRandomShape() {
		int x = RANDOM.nextInt(7) + 1;
		Tetrominoes[] values = Tetrominoes.values();
		setShape(values[x]);
	}

	public int minX() {
		int m = coords[0][0];
		for (int i = 0; i < 4; i++) {
			m = Math.min(m, coords[i][0]);
		}
		return m;
	}

	public int minY() {
		int m = coords[0][1];
		for (int i = 0; i < 4; i++) {
			m = Math.min(m, coords[i][1]);
		}
		return m;
	}

	public Shape rotateLeft() {
		if (pieceShape == Tetrominoes.SQUARE_SHAPE)
			return this;

		Shape result = new Shape();
		result.pieceShape = pieceShape;
		result.itemCellIndex = itemCellIndex;

		for (int i = 0; i < 4; ++i) {
			result.setX(i, y(i));
			result.setY(i, -x(i));
		}
		return result;
	}

	public Shape rotateRight() {
		if (pieceShape == Tetrominoes.SQUARE_SHAPE)
			return this;

		Shape result = new Shape();
		result.pieceShape = pieceShape;
		result.itemCellIndex = itemCellIndex;

		for (int i = 0; i < 4; ++i) {
			result.setX(i, -y(i));
			result.setY(i, x(i));
		}
		return result;
	}
}