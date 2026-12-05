package use_case;

public class ReadTextInteractor implements ReadTextInputBoundary {

    private final TextToSpeechInterface speechSource;
    private final AudioPlayerInterface player;
    private final ReadTextOutputBoundary output;

    private int requestNumber = 0;

    public ReadTextInteractor(
            TextToSpeechInterface speechSource,
            AudioPlayerInterface player,
            ReadTextOutputBoundary output) {

        this.speechSource = speechSource;
        this.player = player;
        this.output = output;
    }

    @Override
    public void read(String text) {
        // Ignore a task that has already been cancelled.
        if (Thread.currentThread().isInterrupted()) {
            return;
        }

        if (text == null || text.isBlank()) {
            output.presentError("Please select some text to read.");
            return;
        }

        int currentRequest;

        synchronized (this) {
            // Check again before starting a new request.
            if (Thread.currentThread().isInterrupted()) {
                return;
            }

            requestNumber++;
            currentRequest = requestNumber;
            player.stop();
        }

        try {
            byte[] audio = speechSource.fetchAudio(text.trim());

            synchronized (this) {
                if (currentRequest == requestNumber
                        && !Thread.currentThread().isInterrupted()) {
                    player.play(audio);
                }
            }

        } catch (DataAccessException | IllegalStateException e) {
            synchronized (this) {
                if (currentRequest == requestNumber
                        && !Thread.currentThread().isInterrupted()) {
                    output.presentError(e.getMessage());
                }
            }
        }
    }

    @Override
    public synchronized void stop() {
        requestNumber++;
        player.stop();
    }
}
