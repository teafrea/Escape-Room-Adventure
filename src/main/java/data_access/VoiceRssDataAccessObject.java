package data_access;

import use_case.DataAccessException;
import use_case.TextToSpeechInterface;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class VoiceRssDataAccessObject
        implements TextToSpeechInterface {

    private final String apiKey;
    private final HttpClient client;

    public VoiceRssDataAccessObject(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new DataAccessException("API key is missing.");
        }

        this.apiKey = apiKey;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public byte[] fetchAudio(String text) {
        if (text == null || text.isBlank()) {
            throw new DataAccessException(
                    "Please select some text to read.");
        }

        // Encode the key and text as form parameters.
        String body = "key="
                + URLEncoder.encode(apiKey, StandardCharsets.UTF_8)
                + "&src="
                + URLEncoder.encode(text, StandardCharsets.UTF_8)
                + "&hl=en-us"
                + "&c=WAV"
                + "&f=16khz_16bit_mono";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.voicerss.org/"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type",
                        "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<byte[]> response = client.send(
                    request, HttpResponse.BodyHandlers.ofByteArray());

            if (response.statusCode() != 200) {
                throw new DataAccessException(
                        "The speech service is unavailable.");
            }

            byte[] audio = response.body();

            // Voice RSS can return an error message instead of audio.
            if (audio.length == 0
                    || new String(audio, StandardCharsets.UTF_8)
                    .startsWith("ERROR")) {
                throw new DataAccessException("Error! Please check your API key and account.");
            }

            return audio;

        } catch (IOException e) {
            throw new DataAccessException(
                    "Unable to connect to the speech service.", e);

        } catch (InterruptedException e) {
            // Preserve the interruption so the task can be cancelled.
            Thread.currentThread().interrupt();
            throw new DataAccessException(
                    "The speech request was interrupted.", e);
        }
    }
}