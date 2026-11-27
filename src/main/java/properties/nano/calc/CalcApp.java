package properties.nano.calc;

import me.friwi.jcefmaven.CefAppBuilder;
import me.friwi.jcefmaven.MavenCefAppHandlerAdapter;
import org.cef.CefApp;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.browser.CefMessageRouter;
import org.cef.callback.CefQueryCallback;
import org.cef.handler.CefMessageRouterHandlerAdapter;
import org.cef.handler.CefRequestHandlerAdapter;
import org.cef.network.CefRequest;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Base64;
import java.util.Objects;

final class CalcApp {
    private static final String JCEF_VERSION = "152.0.6";

    static void main() {
        try {
            var page = calculatorPage();
            var cef = startCef();
            SwingUtilities.invokeLater(() -> showWindow(cef, page));
        } catch (Exception | LinkageError e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, e.toString(), "calc-jcef could not start", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private static String calculatorPage() throws IOException {
        try (var stream = Objects.requireNonNull(CalcApp.class.getResourceAsStream("/calculator.html"))) {
            return "data:text/html;charset=utf-8;base64," + Base64.getEncoder().encodeToString(stream.readAllBytes());
        }
    }

    private static CefApp startCef() throws Exception {
        var cache = Path.of(System.getProperty("user.home"), ".calc-jcef");
        Files.createDirectories(cache);

        var builder = new CefAppBuilder();
        builder.setInstallDir(cache.resolve("cef-" + JCEF_VERSION).toFile());
        builder.getCefSettings().windowless_rendering_enabled = false;
        builder.getCefSettings().root_cache_path = cache.resolve("chromium").toString();
        builder.addJcefArgs("--no-first-run");
        builder.setAppHandler(new MavenCefAppHandlerAdapter() {
            @Override
            public void stateHasChanged(CefApp.CefAppState state) {
                if (state == CefApp.CefAppState.TERMINATED) {
                    System.exit(0);
                }
            }
        });

        try (var file = FileChannel.open(cache.resolve("install.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var lock = file.lock()) {
            builder.install();
        }
        return builder.build();
    }

    private static void showWindow(CefApp cef, String page) {
        var calculator = new Calculator();
        var client = cef.createClient();
        client.addRequestHandler(new CefRequestHandlerAdapter() {
            @Override
            public boolean onBeforeBrowse(CefBrowser browser, CefFrame frame, CefRequest request,
                                          boolean userGesture, boolean redirect) {
                return !page.equals(request.getURL());
            }
        });
        var router = CefMessageRouter.create(new CefMessageRouterHandlerAdapter() {
            @Override
            public boolean onQuery(CefBrowser browser, CefFrame frame, long id, String request,
                                   boolean persistent, CefQueryCallback callback) {
                if (!frame.isMain() || !page.equals(frame.getURL())) {
                    return false;
                }
                try {
                    var display = calculator.press(request);
                    callback.success(display.value() + "\n" + display.expression());
                } catch (IllegalArgumentException e) {
                    callback.failure(400, e.getMessage());
                }
                return true;
            }
        });
        client.addMessageRouter(router);
        var browser = client.createBrowser(page, false, false);

        var window = new JFrame("calc-jcef");
        window.getContentPane().setBackground(new Color(0x171C1D));
        window.add(browser.getUIComponent());
        window.setSize(420, 615);
        window.setMinimumSize(new Dimension(310, 460));
        window.setLocationRelativeTo(null);
        window.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                cef.dispose();
                window.dispose();
            }
        });
        window.setVisible(true);
        browser.getUIComponent().requestFocusInWindow();
    }
}
