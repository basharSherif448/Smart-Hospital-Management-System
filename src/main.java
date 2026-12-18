import FrontEnd.Login;
import FrontEnd.util.UiTheme;
import backend.patterns.proxy.AuthProxy;

public class main {
    public static void main(String[] args) {
        UiTheme.applySystemLookAndFeel();
        AuthProxy authProxy = new AuthProxy();
        new Login(authProxy);
    }
}
