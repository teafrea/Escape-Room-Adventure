package interface_adapter;

import use_case.ReadTextInputBoundary;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ReadTextController implements AutoCloseable {

    private final ReadTextInputBoundary useCase;

    private final ExecutorService worker =
            Executors.newSingleThreadExecutor();

    private Future<?> currentTask;

    public ReadTextController(ReadTextInputBoundary useCase) {
        this.useCase = useCase;
    }

    public synchronized void read(String text) {
        if (worker.isShutdown()) {
            return;
        }

        // Cancel the previous request and stop its audio.
        stop();

        // Fetch and play audio on the background thread.
        currentTask = worker.submit(() -> useCase.read(text));
    }

    public synchronized void stop() {
        if (currentTask != null) {
            // Interrupt a running request or cancel a queued request.
            currentTask.cancel(true);
            currentTask = null;
        }

        useCase.stop();
    }

    @Override
    public synchronized void close() {
        // Stop playback and release the background worker.
        stop();
        worker.shutdownNow();
    }
}
