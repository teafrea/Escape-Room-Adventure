package integration;

import data_access.JsonStoryTemplateDataAccessObject;
import entity.Game;
import entity.GameStatus;
import interface_adapter.GameController;
import interface_adapter.GameViewModel;
import interface_adapter.GameViewState;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import support.MovementFixtures;
import use_case.*;
import view.GameView;
import static org.junit.jupiter.api.Assertions.*;

class Package2FlowTest {
    @Test
    void authoredStoryUsesSharedContextAndRealInteractorsThroughAllThreeRooms() {
        GameContext context = new GameContext();
        GameOutputAssembler assembler = new GameOutputAssembler();
        List<GameOutputData> outputs = new ArrayList<>();
        GameOutputBoundary output = outputs::add;
        StartGameInteractor start = new StartGameInteractor(context, new GameFactory(new Random(15)),
                new JsonStoryTemplateDataAccessObject(), assembler, output);
        InteractInteractor interact = new InteractInteractor(context, assembler, output);
        MoveInteractor move = new MoveInteractor(context, assembler, output);

        start.start("laboratory");
        Game game = context.requireCurrent();
        assertTrue(latest(outputs).message().contains("Obtained: Visitor wristband."));
        move.execute();
        assertEquals("lounge", latest(outputs).roomId().orElseThrow());
        assertFalse(latest(outputs).message().contains("Obtained:"));

        interact.execute("lamp", "switch-on", Optional.empty());
        interact.execute("sofa", "lift-lit", Optional.empty());
        assertTrue(latest(outputs).message().contains("Obtained: Brass key."));
        completeCurrentRoom(game, game.generatedValues().get("code"));
        move.execute();
        assertEquals("records", latest(outputs).roomId().orElseThrow());
        assertFalse(latest(outputs).finalRoom());
        assertFalse(latest(outputs).canMove());
        assertFalse(latest(outputs).message().contains("Obtained: Brass key."));

        interact.execute("cabinet", "unlock", Optional.of("key"));
        interact.execute("map", "flatten", Optional.empty());
        completeCurrentRoom(game, "EAST");
        move.execute();
        assertEquals("platform", latest(outputs).roomId().orElseThrow());
        assertTrue(latest(outputs).finalRoom());

        interact.execute("press", "insert", Optional.of("card"));
        interact.execute("press", "stamp", Optional.empty());
        completeCurrentRoom(game, "DAWN");
        int inventorySize = game.inventoryItems().size();
        move.execute();
        assertEquals(GameStatus.ESCAPED, game.status());
        assertTrue(latest(outputs).escaped());
        assertFalse(latest(outputs).canMove());
        assertEquals("You escaped!", latest(outputs).message());
        move.execute();
        assertTrue(latest(outputs).message().contains("already escaped"));
        assertEquals(inventorySize, latest(outputs).inventory().size());
        assertFalse(latest(outputs).message().contains("Obtained:"));
        assertEquals(1, outputs.get(0).inventory().size(), "Earlier output stays unchanged");
    }

    @Test
    void realControlsRefreshNextRoomAndEscapeThroughMoveInteractor() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Game game = MovementFixtures.twoRoomGame();
            GameContext context = new GameContext(game);
            GameOutputAssembler assembler = new GameOutputAssembler();
            GameViewModel model = new GameViewModel(new GameViewState(
                    assembler.fromGame(game, "Explore.", Optional.empty()), false));
            GameOutputBoundary output = data -> model.setState(new GameViewState(data, model.getState().busy()));
            GameController controller = new GameController(new StartGameInputBoundary() {
                @Override public void resume() { }
                public void listStories() { }
                public void start(String id) { }
            }, (object, action, item) -> { }, id -> output.present(assembler.fromGame(game,
                    game.useItems(id).resultText(), Optional.empty())), new TriviaInputBoundary() {
                        public void open(String id) {
                            output.present(assembler.fromGame(game, "Answer the question.", Optional.of(id)));
                        }
                        public void submit(String id, String answer) {
                            output.present(assembler.fromGame(game,
                                    game.submitAnswer(id, answer).resultText(), Optional.of(id)));
                        }
                    }, new MoveInteractor(context, assembler, output), () -> { }, () -> { }, Runnable::run);
            GameView view = new GameView(controller, model);

            assertFalse(named(view, "move", JButton.class).isEnabled());
            completeThroughControls(view, "first");
            assertTrue(named(view, "move", JButton.class).isEnabled());
            assertEquals("Next room", named(view, "move", JButton.class).getText());
            named(view, "move", JButton.class).doClick(0);

            assertEquals("second", model.getState().data().roomId().orElseThrow());
            assertEquals(2, model.getState().data().inventory().size());
            assertTrue(named(view, "narrative", JTextArea.class).getText().contains("Obtained: second-key label."));
            assertFalse(named(view, "move", JButton.class).isEnabled());
            assertEquals("Escape", named(view, "move", JButton.class).getText());
            completeThroughControls(view, "second");
            named(view, "move", JButton.class).doClick(0);
            assertTrue(model.getState().data().escaped());
            assertFalse(named(view, "move", JButton.class).isEnabled());
            assertTrue(named(view, "narrative", JTextArea.class).getText().contains("You escaped!"));
            assertEquals(2, game.inventoryItems().size());
        });
    }

    private static void completeCurrentRoom(Game game, String answer) {
        assertTrue(game.submitAnswer(game.currentRoom().exitChallenge().id(), answer).changed());
        assertTrue(game.useItems(game.currentRoom().doorLock().id()).changed());
        assertTrue(game.canMove());
    }

    private static void completeThroughControls(GameView view, String room) {
        named(view, "unlock:" + room + "-door", JButton.class).doClick(0);
        assertFalse(named(view, "move", JButton.class).isEnabled());
        named(view, "trivia:" + room + "-question", JButton.class).doClick(0);
        named(view, "answer", JTextField.class).setText("PASS");
        named(view, "submitAnswer", JButton.class).doClick(0);
    }

    private static GameOutputData latest(List<GameOutputData> outputs) {
        return outputs.get(outputs.size() - 1);
    }

    private static <T extends Component> T named(Container container, String name, Class<T> type) {
        for (Component child : container.getComponents()) {
            if (name.equals(child.getName()) && type.isInstance(child)) return type.cast(child);
            if (child instanceof Container) {
                T found = named((Container) child, name, type);
                if (found != null) return found;
            }
        }
        return null;
    }
}
