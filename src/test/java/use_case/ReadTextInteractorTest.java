package use_case;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReadTextInteractorTest {

    private FakeSpeechSource source;
    private FakeAudioPlayer player;
    private ReadTextInteractor interactor;
    private String errorMessage;

    @BeforeEach
    void setUp() {
        source = new FakeSpeechSource();
        player = new FakeAudioPlayer();

        interactor = new ReadTextInteractor(
                source,
                player,
                message -> errorMessage = message);
    }

    @Test
    void testRead() {
        interactor.read("Test");

        assertEquals("Test", source.receivedText);
        assertArrayEquals(source.audio, player.receivedAudio);
        assertTrue(player.playing);
        assertNull(errorMessage);
    }

    @Test
    void testEmptyText() {
        interactor.read(" ");

        assertEquals(0, source.calls);
        assertFalse(player.playing);
        assertEquals(
                "Please select some text to read.",
                errorMessage);
    }

    @Test
    void testApiFailure() {
        source.failRequest = true;

        interactor.read("Test");

        assertEquals("Test request failed.", errorMessage);
        assertFalse(player.playing);
    }

    @Test
    void testStop() {
        // Stop audio that is already playing.
        interactor.read("Test");
        assertTrue(player.playing);

        interactor.stop();
        assertFalse(player.playing);

        int previousPlayCalls = player.playCalls;

        // Simulate stopping before the API returns its audio.
        source.beforeReturn = interactor::stop;

        interactor.read("Another test");

        assertEquals(previousPlayCalls, player.playCalls);
        assertFalse(player.playing);
    }

    private static class FakeSpeechSource
            implements TextToSpeechInterface {

        private final byte[] audio = {1, 2, 3};
        private String receivedText;
        private int calls;
        private boolean failRequest;
        private Runnable beforeReturn;

        @Override
        public byte[] fetchAudio(String text) {
            calls++;
            receivedText = text;

            if (failRequest) {
                throw new DataAccessException(
                        "Test request failed.");
            }

            if (beforeReturn != null) {
                beforeReturn.run();
            }

            return audio;
        }
    }

    private static class FakeAudioPlayer
            implements AudioPlayerInterface {

        private byte[] receivedAudio;
        private boolean playing;
        private int playCalls;

        @Override
        public void play(byte[] audio) {
            receivedAudio = audio;
            playing = true;
            playCalls++;
        }

        @Override
        public void stop() {
            playing = false;
        }
    }
}