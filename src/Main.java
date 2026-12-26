import javax.swing.SwingUtilities;
import ui.AppWindow;

public class Main {
    public static void main(String[] args) {
        // Launch the Swing window on the Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(AppWindow::new);
    }
}
