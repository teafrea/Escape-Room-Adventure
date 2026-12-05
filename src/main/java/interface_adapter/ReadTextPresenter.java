package interface_adapter;

import use_case.ReadTextOutputBoundary;

/** Sends read-aloud errors to the view model. */
public class ReadTextPresenter implements ReadTextOutputBoundary {

    private final ReadTextViewModel model;
    private final UiDispatcher uiDispatcher;

    public ReadTextPresenter(
            ReadTextViewModel model,
            UiDispatcher uiDispatcher) {

        this.model = model;
        this.uiDispatcher = uiDispatcher;
    }

    @Override
    public void presentError(String message) {
        // Update the view model on the UI thread.
        uiDispatcher.dispatch(
                () -> model.setErrorMessage(message));
    }
}