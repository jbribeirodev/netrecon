import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.Locale;

public class ApkServer {
    private static final String CURRENT_VERSION = "2.2.0";
    private static final int CURRENT_CODE = 4;

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Path projectDir = Paths.get("").toAbsolutePath();
        Path htmlPath = projectDir.resolve("web").resolve("index.html");
        Path apkPath = projectDir.resolve("NetRecon-v2.2.apk");
        if (!Files.exists(apkPath)) {
            apkPath = projectDir.resolve("app").resolve("build").resolve("outputs").resolve("apk").resolve("debug").resolve("app-debug.apk");
        }

        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);

        server.createContext("/", exchange -> {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod()) && !"HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                exchange.close();
                return;
            }
            long bytes = Files.exists(apkPath) ? Files.size(apkPath) : 0L;
            String sizeMb = String.format(Locale.US, "%.2f", bytes / (1024.0 * 1024.0));
            String html = Files.readString(htmlPath, StandardCharsets.UTF_8).replace("{{SIZE_MB}}", sizeMb);
            byte[] resp = html.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            if ("HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
            } else {
                exchange.sendResponseHeaders(200, resp.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(resp);
                }
            }
            exchange.close();
        });

        server.createContext("/version.json", exchange -> {
            long bytes = Files.exists(apkPath) ? Files.size(apkPath) : 0L;
            String sizeMb = String.format(Locale.US, "%.2f", bytes / (1024.0 * 1024.0));
            String json = "{\"version\":\"" + CURRENT_VERSION + "\",\"versionCode\":" + CURRENT_CODE +
                ",\"apkUrl\":\"/download/NetRecon-latest.apk\",\"sizeMb\":\"" + sizeMb + "\"}";
            byte[] resp = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
            exchange.close();
        });

        server.createContext("/download/NetRecon-latest.apk", exchange -> handleApk(exchange, apkPath));
        server.createContext("/download/NetRecon-v2.2.apk", exchange -> handleApk(exchange, apkPath));
        server.createContext("/NetRecon-v2.2.apk", exchange -> handleApk(exchange, apkPath));
        server.createContext("/download/NetRecon-v2.1.apk", exchange -> handleApk(exchange, apkPath));

        server.setExecutor(null);
        server.start();

        System.out.println("[OK] NetRecon v" + CURRENT_VERSION + " Download & OTA Update Server rodando na porta " + port);
        System.out.println("LOCAL: http://localhost:" + port);
        Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
        while (ifaces.hasMoreElements()) {
            NetworkInterface ni = ifaces.nextElement();
            if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
            Enumeration<InetAddress> addrs = ni.getInetAddresses();
            while (addrs.hasMoreElements()) {
                InetAddress addr = addrs.nextElement();
                if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
                    System.out.println("LAN (" + ni.getDisplayName() + "): http://" + addr.getHostAddress() + ":" + port);
                }
            }
        }
        System.out.flush();
    }

    private static void handleApk(HttpExchange exchange, Path apkPath) throws IOException {
        if (!Files.exists(apkPath)) {
            byte[] err = "APK nao encontrado".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, err.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(err);
            }
            exchange.close();
            return;
        }
        long size = Files.size(apkPath);
        exchange.getResponseHeaders().set("Content-Type", "application/vnd.android.package-archive");
        exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"NetRecon-v2.2.apk\"");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        if ("HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
        } else {
            exchange.sendResponseHeaders(200, size);
            try (OutputStream os = exchange.getResponseBody()) {
                Files.copy(apkPath, os);
            }
        }
        exchange.close();
    }
}
