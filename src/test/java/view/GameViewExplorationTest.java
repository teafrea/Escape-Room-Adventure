package view;

import interface_adapter.GameController;
import interface_adapter.GameViewModel;
import interface_adapter.GameViewState;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.ActionData;
import use_case.GameOutputData;
import use_case.StartGameInputBoundary;
import use_case.StorySummary;
import use_case.TriviaInputBoundary;
import static org.junit.jupiter.api.Assertions.*;

class GameViewExplorationTest {
    @Test
    void sameRoomReplacementCannotLeaveAnAbsentObjectHidingTheOnlyNewAction() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture(room("same-room"));
            button(fixture.view, "object:drawer").doClick(0);
            assertNotNull(find(fixture.view, "action:drawer:open"));
            assertTrue(fixture.calls.isEmpty(), "Inspecting an object is local view navigation");

            GameOutputData replacement = output("same-room", Map.of("new-object", "New object\nDescription"),
                    List.of(new ActionData("new-object", "open", "New object — Open", false)));
            fixture.model.setState(new GameViewState(replacement, false));

            assertNotNull(find(fixture.view, "action:new-object:open"),
                    "A stale exploration target must not hide a replacement world's single object");
            assertNull(find(fixture.view, "backToRoom"));
            assertTrue(fixture.calls.isEmpty());
            assertEquals(0, fixture.dispatched);
        });
    }

    @Test
    void loadingTheSameRoomAndObjectIdsReturnsToTheRoomObjectPicker() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture(room("same-room"));
            button(fixture.view, "object:drawer").doClick(0);
            fixture.afterLoad = () -> fixture.present(room("same-room"));

            button(fixture.view, "load").doClick(0);

            assertNotNull(find(fixture.view, "object:drawer"));
            assertNotNull(find(fixture.view, "object:lamp"));
            assertNull(find(fixture.view, "backToRoom"));
            assertNull(find(fixture.view, "action:drawer:open"));
            assertEquals(List.of("load"), fixture.calls);
            assertEquals(1, fixture.dispatched);
        });
    }

    @Test
    void startingWithTheSameRoomAndObjectIdsClearsThePreviousExplorationTarget() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture(room("same-room"));
            button(fixture.view, "object:drawer").doClick(0);
            named(fixture.view, "stories", JComboBox.class).setSelectedIndex(0);
            fixture.afterStart = () -> fixture.present(room("same-room"));

            button(fixture.view, "start").doClick(0);

            assertNotNull(find(fixture.view, "object:drawer"));
            assertNotNull(find(fixture.view, "object:lamp"));
            assertNull(find(fixture.view, "backToRoom"));
            assertEquals(List.of("start:story"), fixture.calls);
            assertEquals(1, fixture.dispatched);
        });
    }

    @Test
    void ordinaryInteractionAndBusyUpdatesKeepTheExploredObjectWhileNavigationDoesNotDispatch() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture(room("same-room"));
            button(fixture.view, "object:drawer").doClick(0);
            fixture.model.setBusy(true);
            assertNotNull(find(fixture.view, "backToRoom"));
            assertFalse(button(fixture.view, "backToRoom").isEnabled());
            assertFalse(button(fixture.view, "action:drawer:open").isEnabled());
            assertNull(find(fixture.view, "object:drawer"));
            fixture.model.setBusy(false);
            fixture.afterInteract = () -> fixture.present(room("same-room"));

            button(fixture.view, "action:drawer:open").doClick(0);

            assertNotNull(find(fixture.view, "action:drawer:open"));
            assertNull(find(fixture.view, "action:lamp:switch"));
            assertNull(find(fixture.view, "object:drawer"));
            assertTrue(button(fixture.view, "backToRoom").isEnabled());
            assertEquals(List.of("interact:drawer:open"), fixture.calls);
            assertEquals(1, fixture.dispatched);
            button(fixture.view, "backToRoom").doClick(0);
            button(fixture.view, "object:lamp").doClick(0);
            assertNotNull(find(fixture.view, "action:lamp:switch"));
            assertEquals(1, fixture.dispatched, "Object navigation must not invoke an input boundary");
        });
    }

    @Test
    void roomChangesResetExplorationEvenWhenTheObjectIdIsReused() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture(room("first"));
            button(fixture.view, "object:drawer").doClick(0);
            fixture.present(room("second"));
            assertNotNull(find(fixture.view, "object:drawer"));
            assertNotNull(find(fixture.view, "object:lamp"));
            assertNull(find(fixture.view, "backToRoom"));
            assertTrue(fixture.calls.isEmpty());
            assertEquals(0, fixture.dispatched);
        });
    }

    private static GameOutputData room(String id) {
        Map<String, String> objects = new LinkedHashMap<>();
        objects.put("drawer", "Desk drawer\nA drawer set into the desk.");
        objects.put("lamp", "Lamp\nA small lamp.");
        return output(id, objects, List.of(new ActionData("drawer", "open", "Desk drawer — Open", false),
                new ActionData("lamp", "switch", "Lamp — Switch on", false)));
    }

    private static GameOutputData output(String roomId, Map<String, String> objects, List<ActionData> actions) {
        return new GameOutputData(Optional.of(roomId), "Story", "Room description", objects,
                List.of(), actions, List.of(), Optional.empty(),
                List.of(new StorySummary("story", "Story", "Background")), "Feedback", false, false, false);
    }

    private static JButton button(Container parent, String name) {
        return named(parent, name, JButton.class);
    }

    private static <T extends Component> T named(Container parent, String name, Class<T> type) {
        Component found = find(parent, name);
        assertNotNull(found, "Missing control " + name);
        return type.cast(found);
    }

    private static Component find(Container parent, String name) {
        for (Component child : parent.getComponents()) {
            if (name.equals(child.getName())) return child;
            if (child instanceof Container) {
                Component found = find((Container) child, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static final class Fixture {
        private final GameViewModel model;
        private final GameView view;
        private final List<String> calls = new ArrayList<>();
        private int dispatched;
        private Runnable afterStart = () -> { };
        private Runnable afterLoad = () -> { };
        private Runnable afterInteract = () -> { };

        private Fixture(GameOutputData data) {
            model = new GameViewModel(new GameViewState(data, false));
            GameController controller = new GameController(new StartGameInputBoundary() {
                @Override public void resume() { }
                public void listStories() { calls.add("list"); }
                public void start(String id) { calls.add("start:" + id); afterStart.run(); }
            }, (object, action, item) -> {
                calls.add("interact:" + object + ":" + action);
                afterInteract.run();
            }, id -> calls.add("use:" + id), new TriviaInputBoundary() {
                public void open(String id) { calls.add("open:" + id); }
                public void submit(String id, String answer) { calls.add("answer:" + id + ":" + answer); }
            }, () -> calls.add("move"), () -> calls.add("save"), () -> {
                calls.add("load");
                afterLoad.run();
            }, command -> {
                dispatched++;
                model.setBusy(true);
                try { command.run(); }
                finally { model.setBusy(false); }
            });
            view = new GameView(controller, model);
        }

        private void present(GameOutputData data) {
            model.setState(new GameViewState(data, model.getState().busy()));
        }
    }
}
