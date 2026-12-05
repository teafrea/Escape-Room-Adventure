package use_case;

/** Converts English text into WAV audio. */
public interface TextToSpeechInterface {

    /**
     * Returns WAV audio for the supplied text.
     *
     * @throws DataAccessException if audio cannot be generated
     */
    byte[] fetchAudio(String text);
}