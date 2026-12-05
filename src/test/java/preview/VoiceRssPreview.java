package preview;

import data_access.VoiceRssDataAccessObject;
import use_case.AudioPlayerInterface;
import use_case.DataAccessException;
import use_case.TextToSpeechInterface;
import view.JavaSoundAudioPlayer;

import java.util.Scanner;

public class VoiceRssPreview {

    public static void main(String[] args) {
        AudioPlayerInterface player = new JavaSoundAudioPlayer();

        try (Scanner keyboard = new Scanner(System.in)) {
            String key = System.getenv("VOICERSS_API_KEY");

            TextToSpeechInterface source =
                    new VoiceRssDataAccessObject(key);

            System.out.println("Requesting audio...");

            byte[] audio = source.fetchAudio(
                    "This is a test. Hello World");

            player.play(audio);

            System.out.println("Playing audio.");
            System.out.println("Press Enter to stop and exit.");

            // Keep the program open while the audio plays.
            keyboard.nextLine();

        } catch (DataAccessException | IllegalStateException e) {
            System.out.println("Speech preview failed.");
            e.printStackTrace();

        } finally {
            player.stop();
        }
    }
}