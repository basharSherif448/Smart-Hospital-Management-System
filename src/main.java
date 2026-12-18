import FrontEnd.Login;
import javax.swing.SwingUtilities;

public class main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Login start= new Login();
        });
    }
}