package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxLoadException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Downloads the native runtime from the configured artifact repository.
 *
 * <p>The archive is verified against the SHA-256 digest of the published
 * artifact before it is unpacked, and it is unpacked into a local cache so that
 * only the first run needs the network. The cache directory is guarded by a
 * file lock, so several JVMs that start at the same time download the
 * artifact once instead of racing each other.</p>
 */
final class NativeArtifactDownloader {
    /** The system property that names the artifact repository base URL. */
    static final String REPO_PROPERTY = "mlx4j.native.repo";

    /** The environment variable that names the artifact repository base URL. */
    static final String REPO_ENVIRONMENT = "MLX4J_NATIVE_REPO";

    /** The system property that points at a single archive instead of a repository. */
    static final String URL_PROPERTY = "mlx4j.native.url";

    /** The system property that pins the digest of the archive named by {@link #URL_PROPERTY}. */
    static final String SHA256_PROPERTY = "mlx4j.native.sha256";

    /** The system property that names the local download cache. */
    static final String CACHE_PROPERTY = "mlx4j.native.cache.dir";

    /** The environment variable that names the local download cache. */
    static final String CACHE_ENVIRONMENT = "MLX4J_NATIVE_CACHE_DIR";

    private static final String MARKER_FILE = ".mlx4j-artifact.sha256";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration TRANSFER_TIMEOUT = Duration.ofMinutes(30);

    private NativeArtifactDownloader() {
    }

    /**
     * Downloads and unpacks the native runtime of the current platform.
     *
     * @return the directory that holds the runtime
     * @throws MlxLoadException if the artifact cannot be found, verified, or unpacked
     */
    static NativeLibraryLocation download() {
        NativeArtifactEntry entry = adHocEntry();
        if (entry == null) {
            String artifactId = NativeArtifactCatalog.CONTRACT_VERSION + "-" + NativePlatform.id();
            entry = NativeArtifactCatalog.load().find(artifactId);
            if (entry == null) {
                throw new MlxLoadException("No native artifact is published for " + artifactId + ".");
            }
        }
        if (entry.sha256() == null) {
            throw new MlxLoadException("The published artifact " + entry.id()
                    + " has no SHA-256 digest; refusing to download an unverifiable artifact.");
        }
        URI uri = resolveUri(entry);
        Path cacheDirectory = cacheDirectory(entry.id());
        return new NativeLibraryLocation(
                materialize(entry, uri, cacheDirectory), NativeLibrarySource.DOWNLOAD);
    }

    /**
     * Returns the artifact named directly by {@link #URL_PROPERTY}.
     *
     * <p>The override exists for installations that host their own artifact
     * and therefore do not publish it in the catalog of this build. It still
     * has to pin a digest, so the download stays verifiable.</p>
     */
    private static NativeArtifactEntry adHocEntry() {
        String url = trimToNull(System.getProperty(URL_PROPERTY));
        if (url == null) {
            return null;
        }
        String digest = trimToNull(System.getProperty(SHA256_PROPERTY));
        if (digest == null) {
            throw new MlxLoadException("-" + URL_PROPERTY + " needs a matching -" + SHA256_PROPERTY
                    + "=<digest>; refusing to download an unverifiable artifact.");
        }
        String fileName = cacheName(url.substring(url.lastIndexOf('/') + 1));
        return new NativeArtifactEntry(fileName, fileName, digest, url);
    }

    /**
     * Reduces a name to the characters that are safe in a cache directory.
     */
    private static String cacheName(String raw) {
        StringBuilder name = new StringBuilder(raw.length());
        for (int index = 0; index < raw.length(); index++) {
            char character = raw.charAt(index);
            boolean safe = Character.isLetterOrDigit(character)
                    || character == '.' || character == '-' || character == '_';
            name.append(safe ? character : '_');
        }
        String result = name.toString();
        return result.isBlank() ? "custom" : result;
    }

    /**
     * Describes the configured repository for the failure message.
     */
    static String describeRepository() {
        String base = trimToNull(System.getProperty(REPO_PROPERTY));
        if (base == null) {
            base = trimToNull(System.getenv(REPO_ENVIRONMENT));
        }
        return base == null ? "not configured" : base;
    }

    private static Path materialize(NativeArtifactEntry entry, URI uri, Path cacheDirectory) {
        Path lockFile = cacheDirectory.resolveSibling(cacheDirectory.getFileName() + ".lock");
        try {
            Files.createDirectories(cacheDirectory.getParent());
            try (FileChannel channel = FileChannel.open(
                    lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
                FileLock lock = acquireLock(channel);
                try {
                    Path cached = cachedRuntime(cacheDirectory, entry.sha256());
                    if (cached != null) {
                        return cached;
                    }
                    return downloadAndExtract(entry, uri, cacheDirectory);
                } finally {
                    release(lock);
                }
            }
        } catch (IOException exception) {
            throw new MlxLoadException(
                    "Could not materialize the native artifact " + entry.id() + " from " + uri, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new MlxLoadException(
                    "Interrupted while downloading the native artifact " + entry.id(), exception);
        }
    }

    /**
     * Acquires the cross-process lock of the cache directory.
     *
     * @return the lock, or {@code null} when this JVM already holds it
     */
    private static FileLock acquireLock(FileChannel channel) throws IOException {
        try {
            return channel.lock();
        } catch (OverlappingFileLockException ignored) {
            // This JVM already holds the lock. The cache check stays correct;
            // only the serialization with other processes is lost.
            return null;
        }
    }

    private static void release(FileLock lock) {
        if (lock == null) {
            return;
        }
        try {
            lock.release();
        } catch (IOException ignored) {
            // Best-effort release. Closing the channel releases the lock too.
        }
    }

    /**
     * Returns the cached runtime when the cache holds the expected artifact.
     */
    private static Path cachedRuntime(Path cacheDirectory, String expectedDigest) {
        Path marker = cacheDirectory.resolve(MARKER_FILE);
        if (!Files.isRegularFile(marker)) {
            return null;
        }
        try {
            if (!Files.readString(marker).trim().equalsIgnoreCase(expectedDigest)) {
                return null;
            }
        } catch (IOException exception) {
            return null;
        }
        return NativeLibraryLoader.completeRuntimeDirectory(cacheDirectory);
    }

    private static Path downloadAndExtract(NativeArtifactEntry entry, URI uri, Path cacheDirectory)
            throws IOException, InterruptedException {
        Path archive = Files.createTempFile("mlx4j-native-", ".zip");
        Path staging = Files.createTempDirectory(
                cacheDirectory.getParent(), cacheDirectory.getFileName() + "-staging-");
        boolean complete = false;
        try {
            downloadTo(uri, archive);
            String digest = sha256(archive);
            if (!digest.equalsIgnoreCase(entry.sha256())) {
                throw new MlxLoadException("Checksum mismatch for " + uri + ": expected "
                        + entry.sha256() + " but the download is " + digest + ".");
            }
            extract(archive, staging);
            if (!NativeLibraryLoader.hasCompleteRuntime(staging)) {
                throw new MlxLoadException("The artifact " + entry.id() + " does not contain "
                        + String.join(", ", NativePlatform.requiredFileNames()) + ".");
            }
            Files.writeString(staging.resolve(MARKER_FILE), digest);
            deleteRecursively(cacheDirectory);
            Files.move(staging, cacheDirectory, StandardCopyOption.ATOMIC_MOVE);
            complete = true;
            return cacheDirectory;
        } finally {
            Files.deleteIfExists(archive);
            if (!complete) {
                deleteRecursively(staging);
            }
        }
    }

    private static void downloadTo(URI uri, Path target) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(TRANSFER_TIMEOUT)
                .GET()
                .build();
        HttpResponse<Path> response = client.send(request, HttpResponse.BodyHandlers.ofFile(target));
        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode() + " for " + uri);
        }
    }

    /**
     * Unpacks an archive into a directory.
     *
     * <p>Entries that would escape the target directory are rejected, so a
     * hostile archive cannot write outside of the cache.</p>
     */
    private static void extract(Path archive, Path target) throws IOException {
        Path root = target.toAbsolutePath().normalize();
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path destination = root.resolve(entry.getName()).normalize();
                if (!destination.startsWith(root)) {
                    throw new IOException("Refusing to extract the entry " + entry.getName()
                            + " outside of " + root + ".");
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(destination);
                    continue;
                }
                Path parent = destination.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                Files.copy(zip, destination, StandardCopyOption.REPLACE_EXISTING);
                destination.toFile().setExecutable(true, false);
            }
        }
    }

    private static String sha256(Path file) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
        try (InputStream input = Files.newInputStream(file);
             DigestInputStream stream = new DigestInputStream(input, digest)) {
            stream.transferTo(OutputStream.nullOutputStream());
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static URI resolveUri(NativeArtifactEntry entry) {
        if (entry.url() != null) {
            return URI.create(entry.url());
        }
        String base = trimToNull(System.getProperty(REPO_PROPERTY));
        if (base == null) {
            base = trimToNull(System.getenv(REPO_ENVIRONMENT));
        }
        if (base == null) {
            throw new MlxLoadException("No artifact repository is configured. Set -D" + REPO_PROPERTY
                    + "=<url> or the " + REPO_ENVIRONMENT + " environment variable to the base URL"
                    + " that hosts " + entry.fileName() + ".");
        }
        String normalized = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        return URI.create(normalized + "/" + entry.fileName());
    }

    private static Path cacheDirectory(String artifactId) {
        String configured = trimToNull(System.getProperty(CACHE_PROPERTY));
        if (configured == null) {
            configured = trimToNull(System.getenv(CACHE_ENVIRONMENT));
        }
        Path root = configured != null
                ? Path.of(configured)
                : Path.of(System.getProperty("user.home"), ".mlx4j", "native");
        return root.resolve(artifactId);
    }

    private static void deleteRecursively(Path directory) {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Best-effort cleanup. A leftover file is preferable to
                    // aborting the download.
                }
            });
        } catch (IOException ignored) {
            // Best-effort cleanup.
        }
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
