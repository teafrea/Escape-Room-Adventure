package view;

import use_case.AudioPlayerInterface;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public class JavaSoundAudioPlayer implements AudioPlayerInterface {

    private Clip clip;

    @Override
    public synchronized void play(byte[] audio) {
        // Stop the previous audio before playing new audio.
        stop();

        if (audio == null || audio.length == 0) {
            throw new IllegalArgumentException("No audio to play.");
        }

        try (AudioInputStream input = AudioSystem.getAudioInputStream(
                new ByteArrayInputStream(audio))) {

            clip = AudioSystem.getClip();
            Clip currentClip = clip;

            // Release resources when playback stops or finishes.
            currentClip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    currentClip.close();
                }
            });

            currentClip.open(input);
            currentClip.start();

        } catch (IOException
                 | UnsupportedAudioFileException
                 | LineUnavailableException
                 | IllegalArgumentException e) {

            stop();
            throw new IllegalStateException(
                    "Cannot play the audio.", e);
        }
    }

    @Override
    public synchronized void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
    }
}