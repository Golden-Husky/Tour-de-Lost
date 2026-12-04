package tourdelost.ui;

/** Serves sequential samples and blends the outgoing loop into the incoming one. */
final class MusicLoop {
    private final int fadeLength;
    private short[] current;
    private int currentIndex;
    private short[] outgoing;
    private int outgoingIndex;
    private int fadeRemaining;

    MusicLoop(short[] initial, int fadeLength) {
        current = initial;
        this.fadeLength = fadeLength;
    }

    boolean isFading() {
        return fadeRemaining > 0;
    }

    void transitionTo(short[] next) {
        outgoing = current;
        outgoingIndex = currentIndex;
        fadeRemaining = fadeLength;
        current = next;
        currentIndex = 0;
    }

    short nextSample() {
        short sample = current[currentIndex];
        currentIndex = (currentIndex + 1) % current.length;
        if (!isFading()) {
            return sample;
        }

        int blended = (outgoing[outgoingIndex] * fadeRemaining + sample * (fadeLength - fadeRemaining)) / fadeLength;
        outgoingIndex = (outgoingIndex + 1) % outgoing.length;
        if (--fadeRemaining == 0) {
            outgoing = null;
        }
        return (short) blended;
    }
}
