package stone.mlx4j.core.internal;

/**
 * One published native artifact.
 *
 * @param id       the artifact identifier, also the name of its cache directory
 * @param fileName the archive file name inside the repository
 * @param sha256   the expected SHA-256 digest of the archive, may be {@code null}
 * @param url      an absolute URL that overrides the repository base URL
 */
record NativeArtifactEntry(String id, String fileName, String sha256, String url) {
}
