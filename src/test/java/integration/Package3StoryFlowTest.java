package integration;

import app.AppBuilder;
import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Exercises Package 3 controls against the merged story, worker, and movement implementations. */
class Package3StoryFlowTest {
    @Test
    void realStoryCanBeCompletedThroughExplorationToolsAnswersAndMovementControls() throws Exception {
        try (AppBuilder app = edt(AppBuilder::new)) {
            edt(() -> { app.listStories(); return null; });
            await(() -> enabled(app, "stories"));
            assertFalse(edt(() -> enabled(app, "resume")));
            edt(() -> {
                named(app.view(), "stories", JComboBox.class).setSelectedIndex(0);
                named(app.view(), "start", JButton.class).doClick(0);
                return null;
            });

            click(app, "object:lamp");
            click(app, "action:lamp:switch-on");
            click(app, "backToRoom");
            click(app, "object:sofa");
            click(app, "action:sofa:lift-lit");
            await(() -> enabled(app, "unlock:lounge-door"));
            String lounge = edt(() -> narrative(app));
            assertTrue(lounge.contains("Obtained: Brass key."));
            Matcher clue = Pattern.compile("tag reads (\\d{4})").matcher(lounge);
            assertTrue(clue.find(), "The generated code must be readable in player-facing text");
            String code = clue.group(1);

            click(app, "listStories");
            await(() -> enabled(app, "resume") && enabled(app, "stories"));
            click(app, "resume");
            await(() -> enabled(app, "unlock:lounge-door"));
            String resumed = edt(() -> narrative(app));
            assertTrue(resumed.contains("[held] Brass key"));
            assertFalse(resumed.contains("Obtained:"));

            click(app, "unlock:lounge-door");
            click(app, "trivia:lounge-question");
            answer(app, code + "x");
            await(() -> narrative(app).contains("incorrect") && enabled(app, "answer"));
            answer(app, code);
            click(app, "move");

            click(app, "object:cabinet");
            await(() -> enabled(app, "tools"));
            selectTool(app, "Brass key");
            click(app, "action:cabinet:unlock");
            await(() -> enabled(app, "unlock:records-door"));
            assertTrue(edt(() -> narrative(app)).contains("Obtained: Transit punch card."));
            click(app, "backToRoom");
            click(app, "object:map");
            click(app, "action:map:flatten");
            await(() -> narrative(app).contains("EAST"));
            completeRoom(app, "records", "EAST");

            click(app, "object:press");
            selectTool(app, "Transit punch card");
            click(app, "action:press:insert");
            click(app, "action:press:stamp");
            await(() -> enabled(app, "unlock:platform-door"));
            String platform = edt(() -> narrative(app));
            assertTrue(platform.contains("Obtained: Exit token."));
            assertTrue(platform.contains("Brass key"), "Earlier held tools remain in inventory");
            assertTrue(platform.contains("Transit punch card"));
            completeRoom(app, "platform", "DAWN");
            await(() -> narrative(app).contains("You escaped!") && enabled(app, "save"));
            assertFalse(edt(() -> enabled(app, "move")));
            assertTrue(edt(() -> enabled(app, "save")));
        }
    }

    private static void completeRoom(AppBuilder app, String room, String answer) throws Exception {
        click(app, "unlock:" + room + "-door");
        click(app, "trivia:" + room + "-question");
        answer(app, answer);
        click(app, "move");
    }

    private static void answer(AppBuilder app, String answer) throws Exception {
        await(() -> enabled(app, "answer"));
        edt(() -> {
            named(app.view(), "answer", JTextField.class).setText(answer);
            named(app.view(), "submitAnswer", JButton.class).doClick(0);
            return null;
        });
    }

    private static void selectTool(AppBuilder app, String label) throws Exception {
        await(() -> enabled(app, "tools"));
        edt(() -> {
            JComboBox<?> tools = named(app.view(), "tools", JComboBox.class);
            for (int index = 0; index < tools.getItemCount(); index++) {
                if (label.equals(tools.getItemAt(index).toString())) {
                    tools.setSelectedIndex(index);
                    return null;
                }
            }
            throw new AssertionError("Held tool not displayed: " + label);
        });
    }

    private static void click(AppBuilder app, String name) throws Exception {
        await(() -> enabled(app, name));
        edt(() -> { named(app.view(), name, JButton.class).doClick(0); return null; });
    }

    private static boolean enabled(AppBuilder app, String name) {
        Component control = find(app.view(), name);
        return control != null && control.isEnabled();
    }

    private static String narrative(AppBuilder app) {
        return named(app.view(), "narrative", JTextArea.class).getText();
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

    private static <T extends Component> T named(Container parent, String name, Class<T> type) {
        Component control = find(parent, name);
        assertNotNull(control, "Missing control: " + name);
        return type.cast(control);
    }

    private static void await(Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (!edt(condition)) {
            assertTrue(System.nanoTime() < deadline, "Timed out waiting for a story control or result");
            Thread.sleep(10);
        }
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
