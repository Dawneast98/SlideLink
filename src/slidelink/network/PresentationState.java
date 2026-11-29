package slidelink.network;

/** Server-owned presentation state shared by network and GUI threads. */
public final class PresentationState {
    private int slideCount;
    private int currentSlide = 1;
    private boolean presenting;

    public PresentationState(int slideCount) {
        this.slideCount = Math.max(1, slideCount);
    }

    public synchronized void next() {
        if (presenting && currentSlide < slideCount) currentSlide++;
    }

    public synchronized void previous() {
        if (presenting && currentSlide > 1) currentSlide--;
    }

    public synchronized void start() { presenting = true; }

    public synchronized void end() { presenting = false; }

    public synchronized void setSlideCount(int count) {
        // Keep the current slide within bounds when the image deck changes.
        slideCount = Math.max(1, count);
        if (currentSlide > slideCount) currentSlide = slideCount;
    }

    public synchronized int currentSlide() { return currentSlide; }

    public synchronized boolean isPresenting() { return presenting; }

    public synchronized Snapshot snapshot() {
        return new Snapshot(currentSlide, presenting, slideCount);
    }

    public record Snapshot(int slide, boolean presenting, int slideCount) { }
}
