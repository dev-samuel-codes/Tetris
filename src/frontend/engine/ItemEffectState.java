package frontend.engine;

/**
 * Owns the duration and activation rules for temporary item effects.
 */
final class ItemEffectState {
    private static final int ROTATION_LOCK_PIECES = 2;
    private static final int FOG_PIECES = 3;

    private int rotationLockRemaining;
    private int fogRemaining;
    private boolean rotationLocked;
    private boolean fogActive;

    void reset() {
        rotationLockRemaining = 0;
        fogRemaining = 0;
        rotationLocked = false;
        fogActive = false;
    }

    void advanceToNextPiece() {
        rotationLocked = rotationLockRemaining > 0;
        if (rotationLockRemaining > 0) {
            rotationLockRemaining--;
        }

        fogActive = fogRemaining > 0;
        if (fogRemaining > 0) {
            fogRemaining--;
        }
    }

    void applyRotationLock() {
        rotationLockRemaining += ROTATION_LOCK_PIECES;
        rotationLocked = true;
    }

    void applyFog() {
        fogRemaining += FOG_PIECES;
        fogActive = true;
    }

    int getRotationLockRemaining() {
        return rotationLockRemaining;
    }

    boolean isRotationLocked() {
        return rotationLocked;
    }

    boolean isFogActive() {
        return fogActive;
    }

    int getFogRemaining() {
        return fogRemaining;
    }
}
