package app;

import data_access.JsonGameSaveDataAccessObject;
import data_access.JsonStoryTemplateDataAccessObject;
import data_access.VoiceRssDataAccessObject;
import interface_adapter.*;
import java.util.Optional;
import java.util.Random;
import use_case.*;
import view.GameView;
import view.JavaSoundAudioPlayer;
import data_access.HttpTriviaDataAccessObject;

/** Composition root for the packages available on main. Construct on the EDT. */
public final class AppBuilder implements AutoCloseable {
    private final GameContext context = new GameContext();
    private final GameOutputAssembler assembler = new GameOutputAssembler();
    private final GameViewModel model = new GameViewModel();
    private final GameOutputBoundary output =
            new GamePresenter(model, new SwingUiDispatcher());
    private final SwingCommandDispatcher commands = new SwingCommandDispatcher(model,
            error -> present(error.getMessage(), Optional.empty()));
    private final GameController controller;
    private final GameView view;
    private final ReadTextViewModel readTextModel = new ReadTextViewModel();
    private final ReadTextController readTextController;

    public AppBuilder(StoryTemplateDataAccessInterface templates) {
        this(templates, new JsonGameSaveDataAccessObject());
    }

    public AppBuilder(StoryTemplateDataAccessInterface templates, GameSaveDataAccessInterface saves) {
        GameFactory factory = new GameFactory(new Random());
        StartGameInputBoundary start = new StartGameInteractor(context, factory, templates, assembler, output);
        // Create the API question provider.
        TriviaDataAccessInterface triviaSource =
                new HttpTriviaDataAccessObject();

        // Inject the provider into the Trivia use case.
        TriviaInputBoundary trivia =
                new TriviaInteractor(context, triviaSource, assembler, output);

        controller = new GameController(start, new InteractInteractor(context, assembler, output),
                new UseItemInteractor(context, assembler, output),
                trivia, new MoveInteractor(context, assembler, output),
                new SaveGameInteractor(context, saves, assembler, output),
                new LoadGameInteractor(context, saves, templates, factory, assembler, output), commands);
        // Connect the presenter to the read-aloud view model.
        ReadTextOutputBoundary readTextOutput =
                new ReadTextPresenter(readTextModel, new SwingUiDispatcher());

        String apiKey = System.getenv("VOICERSS_API_KEY");
        TextToSpeechInterface speechSource;

        if (apiKey == null || apiKey.isBlank()) {
            // Report a missing key when the user requests speech.
            speechSource = text -> {
                throw new DataAccessException(
                        "Please configure VOICERSS_API_KEY.");
            };
        } else {
            speechSource = new VoiceRssDataAccessObject(apiKey);
        }

        // Connect audio generation, playback and presentation.
        AudioPlayerInterface audioPlayer = new JavaSoundAudioPlayer();
        ReadTextInputBoundary readText = new ReadTextInteractor(
                speechSource, audioPlayer, readTextOutput);

        readTextController = new ReadTextController(readText);
        view = new GameView(
                controller, model, readTextController, readTextModel);
    }

    public AppBuilder() {
        this(new JsonStoryTemplateDataAccessObject());
    }

    private void present(String message, Optional<String> lockId) {
        output.present(context.current().map(game -> assembler.fromGame(game, message, lockId))
                .orElseGet(() -> assembler.fromNoGame(message)));
    }

    public GameView view() {
        return view;
    }
    public void listStories() {
        controller.listStories();
    }
    public void close() {
        // Stop audio and close the read-aloud worker.
        readTextController.close();
        commands.close();
    }
}
