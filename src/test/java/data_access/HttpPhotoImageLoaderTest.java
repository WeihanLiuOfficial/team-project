package data_access;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HttpPhotoImageLoaderTest {
    @Test
    void followsRedirectAndDecodesTheReturnedImage() throws Exception {
        BufferedImage original = new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB);
        original.setRGB(1, 1, 0x123456);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(original, "png", bytes);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().add("Location", "/image");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/image", exchange -> {
            exchange.sendResponseHeaders(200, bytes.size());
            exchange.getResponseBody().write(bytes.toByteArray());
            exchange.close();
        });
        server.start();
        try {
            BufferedImage result = new HttpPhotoImageLoader().load(
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/redirect");
            assertEquals(3, result.getWidth());
            assertEquals(2, result.getHeight());
            assertEquals(0xff123456, result.getRGB(1, 1));
        }
        finally { server.stop(0); }
    }

    @Test
    void rejectsErrorResponsesAndHtmlMasqueradingAsAnImage() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/missing", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.createContext("/html", exchange -> {
            byte[] bytes = "<html>Not an image</html>".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            HttpPhotoImageLoader loader = new HttpPhotoImageLoader();
            assertThrows(IOException.class, () -> loader.load(base + "/missing"));
            assertThrows(IOException.class, () -> loader.load(base + "/html"));
        }
        finally { server.stop(0); }
    }
}
