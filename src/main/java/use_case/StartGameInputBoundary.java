package use_case;

/** Application boundary consumed independently of any UI or I/O adapter. */
public interface StartGameInputBoundary {
    void listStories();
    void resume();
    void start(String templateId);
}
