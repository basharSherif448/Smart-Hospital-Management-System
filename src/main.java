import FrontEnd.Login;
import FrontEnd.util.ErrorBox;
import FrontEnd.util.UiTheme;
import backend.patterns.proxy.AuthProxy;
import backend.util.CsvLoadReporter;

public class main {
    public static void main(String[] args) {
        UiTheme.applySystemLookAndFeel();
        CsvLoadReporter.clear();
        AuthProxy authProxy = new AuthProxy();
        if (CsvLoadReporter.hasErrors()) {
            ErrorBox.showCsvErrors(null, CsvLoadReporter.getErrorCount(), CsvLoadReporter.getFormattedReport());
        }
        new Login(authProxy);
    }
}
