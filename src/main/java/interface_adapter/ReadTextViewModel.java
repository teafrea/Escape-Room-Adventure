package interface_adapter;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class ReadTextViewModel {

    private final PropertyChangeSupport support =
            new PropertyChangeSupport(this);

    private String errorMessage = "";

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String message) {
        errorMessage = message;

        // Notify the view even when the same error happens again.
        support.firePropertyChange("errorMessage", null, message);
    }

    public void addPropertyChangeListener(
            PropertyChangeListener listener) {

        support.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(
            PropertyChangeListener listener) {

        support.removePropertyChangeListener(listener);
    }
}