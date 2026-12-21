package stone.mlx4j.core.internal;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import stone.mlx4j.core.MlxLoadException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the download step of the native library resolution chain.
 */
class NativeArtifactDownloaderTest {
    @TempDir
    Path tempRoot;

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
        System.clearProperty(NativeArtifactDownloader.URL_PROPERTY);
        System.clearProperty(NativeArtifactDownloader.SHA256_PROPERTY);
        System.clearProperty(NativeArtifactDownloader.CACHE_PROPERTY);
    }

    @Test
    void anArtifactIsDownloadedVerifiedAndUnpacked() throws Exception {
        byte[] archive = archive();
        String url = serve(archive);

        System.setProperty(NativeArtifactDownloader.URL_PROPERTY, url);
        System.setProperty(NativeArtifactDownloader.SHA256_PROPERTY, sha256(archive));
        System.setProperty(NativeArtifactDownloader.CACHE_PROPERTY, cacheRoot().toString());

        NativeLibraryLocation location = NativeArtifactDownloader.download();

        assertEquals(NativeLibrarySource.DOWNLOAD, location.source());
        for (String fileName : NativePlatform.requiredFileNames()) {
            assertTrue(Files.isRegularFile(location.directory().resolve(fileName)),
                    "the unpacked artifact is missing " + fileName);
        }
    }

    @Test
    void aSecondDownloadUsesTheCache() throws Exception {
        byte[] archive = archive();
        int[] requests = {0};
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/artifact.zip", exchange -> {
            requests[0]++;
            exchange.sendResponseHeaders(200, archive.length);
            try (OutputStream body = exchange.getResponseBody()) {
                body.write(archive);
            }
        });
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/artifact.zip";

        System.setProperty(NativeArtifactDownloader.URL_PROPERTY, url);
        System.setProperty(NativeArtifactDownloader.SHA256_PROPERTY, sha256(archive));
        System.setProperty(NativeArtifactDownloader.CACHE_PROPERTY, cacheRoot().toString());

        NativeLibraryLocation first = NativeArtifactDownloader.download();
        NativeLibraryLocation second = NativeArtifactDownloader.download();

        assertEquals(first.directory(), second.directory());
        assertEquals(1, requests[0], "the cached artifact must not be downloaded again");
    }

    @Test
    void anArtifactWithTheWrongDigestIsRejected() throws Exception {
        byte[] archive = archive();
        String url = serve(archive);

        System.setProperty(NativeArtifactDownloader.URL_PROPERTY, url);
        System.setProperty(NativeArtifactDownloader.SHA256_PROPERTY, "0".repeat(64));
        System.setProperty(NativeArtifactDownloader.CACHE_PROPERTY, cacheRoot().toString());

        MlxLoadException failure = assertThrows(MlxLoadException.class,
                NativeArtifactDownloader::download);
        assertTrue(failure.getMessage().contains("Checksum mismatch"), failure.getMessage());
        assertFalse(Files.exists(cacheRoot().resolve("artifact.zip")),
                "a rejected artifact must not stay in the cache");
    }

    @Test
    void anArtifactWithoutADigestIsRejected() {
        System.setProperty(NativeArtifactDownloader.URL_PROPERTY, "http://127.0.0.1:1/artifact.zip");
        System.setProperty(NativeArtifactDownloader.CACHE_PROPERTY, cacheRoot().toString());

        MlxLoadException failure = assertThrows(MlxLoadException.class,
                NativeArtifactDownloader::download);
        assertTrue(failure.getMessage().contains("unverifiable artifact"), failure.getMessage());
    }

    private Path cacheRoot() {
        return tempRoot.resolve("cache");
    }

    /**
     * Builds an archive that holds the file names of a complete runtime.
     */
    private byte[] archive() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (String fileName : NativePlatform.requiredFileNames()) {
                zip.putNextEntry(new ZipEntry(fileName));
                zip.write(("content of " + fileName).getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private String serve(byte[] archive) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/artifact.zip", exchange -> {
            exchange.sendResponseHeaders(200, archive.length);
            try (OutputStream body = exchange.getResponseBody()) {
                body.write(archive);
            }
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/artifact.zip";
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
