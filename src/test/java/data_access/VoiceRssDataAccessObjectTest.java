package data_access;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import use_case.DataAccessException;
import use_case.TextToSpeechInterface;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoiceRssDataAccessObjectTest {

    @Test
    void missingKey() {
        // A missing key should cause an error.
        assertThrows(DataAccessException.class,
                () -> new VoiceRssDataAccessObject(""));
    }

    @Test
    void emptyText() {
        // No API request should be sent for empty text.
        TextToSpeechInterface source =
                new VoiceRssDataAccessObject("test-key");

        assertThrows(DataAccessException.class,
                () -> source.fetchAudio(""));
    }

    @Test
    @EnabledIfEnvironmentVariable(
            named = "VOICERSS_API_KEY",
            matches = ".+")
    void apiReturnsAudio() throws Exception {
        // Send a request to Voice RSS.
        String key = System.getenv("VOICERSS_API_KEY");

        TextToSpeechInterface source =
                new VoiceRssDataAccessObject(key);

        byte[] audio = source.fetchAudio("This is a test.");

        // Check that Java can read the returned audio.
        try (AudioInputStream input = AudioSystem.getAudioInputStream(
                new ByteArrayInputStream(audio))) {

            byte[] buffer = new byte[1024];
            assertTrue(input.read(buffer) > 0);
        }
    }
}