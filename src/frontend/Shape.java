// 블록 스타일을 만드는 파일

package frontend;

import java.util.concurrent.ThreadLocalRandom;

public class Shape {

	private static final int[][][] SHAPE_TEMPLATES = { { { 0, 0 }, { 0, 0 }, { 0, 0 }, { 0, 0 } },
				{ { 0, -1 }, { 0, 0 }, { -1, 0 }, { -1, 1 } }, { { 0, -1 }, { 0, 0 }, { 1, 0 }, { 1, 1 } },
				{ { 0, -1 }, { 0, 0 }, { 0, 1 }, { 0, 2 } }, { { -1, 0 }, { 0, 0 }, { 1, 0 }, { 0, 1 } },
				{ { 0, 0 }, { 1, 0 }, { 0, 1 }, { 1, 1 } }, { { -1, -1 }, { 0, -1 }, { 0, 0 }, { 0, 1 } },
				{ { 1, -1 }, { 0, -1 }, { 0, 0 }, { 0, 1 } }, { { 0, 0 }, { 1, 0 }, { 0, 1 }, { 1, 1 } } };
	private final int[][] coords = new int[4][2];
	private Tetrominoes pieceShape;
	private int itemCellIndex = -1;

	public Shape() {
		setShape(Tetrominoes.NO_SHAPE);
	}

	public void setShape(Tetrominoes shape) {
		int[][] template = SHAPE_TEMPLATES[shape.ordinal()];
		for (int i = 0; i < coords.length; i++) {
			System.arraycopy(template[i], 0, coords[i], 0, coords[i].length);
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
		int index = ThreadLocalRandom.current().nextInt(1, Tetrominoes.BOMB_SHAPE.ordinal());
		setShape(Tetrominoes.values()[index]);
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
