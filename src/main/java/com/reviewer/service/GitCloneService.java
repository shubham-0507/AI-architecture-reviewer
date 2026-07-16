package com.reviewer.service;

import com.reviewer.exception.GitCloneException;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.RepositoryCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import jakarta.annotation.PreDestroy;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class GitCloneService {

    private static final Logger LOGGER = LoggerFactory.getLogger(GitCloneService.class);
    private static final int ASYNCHRONOUS_DELETE_ATTEMPTS = 120;
    private static final Duration WINDOWS_HANDLE_RELEASE_DELAY = Duration.ofMillis(100);
    private final ScheduledExecutorService cleanupExecutor = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().name("repository-cleanup-", 0).daemon(true).factory());

    public ClonedRepository cloneGithubRepository(String repositoryUrl) {
        validateGithubUrl(repositoryUrl);
        try {
            Path temporaryDirectory = Files.createTempDirectory("architecture-review-");
            try {
                try (Git git = Git.cloneRepository()
                        .setURI(repositoryUrl)
                        .setDirectory(temporaryDirectory.toFile())
                        .call()) {
                    // Closing the Git resource releases JGit's Repository, object database, and pack-file handles.
                }
                return new ClonedRepository(temporaryDirectory);
            } catch (GitAPIException exception) {
                deleteDirectoryOrScheduleRetry(temporaryDirectory);
                throw new GitCloneException("Unable to clone GitHub repository. Verify that the URL is public and accessible.", exception);
            }
        } catch (IOException exception) {
            throw new GitCloneException("Unable to create a temporary directory for repository analysis.", exception);
        }
    }

    private void validateGithubUrl(String repositoryUrl) {
        try {
            URI uri = new URI(repositoryUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !"github.com".equalsIgnoreCase(uri.getHost())
                    || uri.getPath() == null || uri.getPath().split("/").length < 3) {
                throw new GitCloneException("Repository URLs must be public HTTPS GitHub repository URLs.");
            }
        } catch (URISyntaxException exception) {
            throw new GitCloneException("Repository URL is invalid.", exception);
        }
    }

    public final class ClonedRepository implements AutoCloseable {
        private final Path directory;

        private ClonedRepository(Path directory) {
            this.directory = directory;
        }

        public Path directory() {
            return directory;
        }

        @Override
        public void close() {
            deleteDirectoryOrScheduleRetry(directory);
        }
    }

    private void deleteDirectoryOrScheduleRetry(Path directory) {
        if (!Files.exists(directory) || deleteDirectoryOnce(directory)) {
            return;
        }
        scheduleDelete(directory, 1);
    }

    private void scheduleDelete(Path directory, int attempt) {
        cleanupExecutor.schedule(() -> {
            if (!Files.exists(directory) || deleteDirectoryOnce(directory)) {
                LOGGER.debug("Deleted temporary repository directory: {}", directory);
                return;
            }
            if (attempt < ASYNCHRONOUS_DELETE_ATTEMPTS) {
                scheduleDelete(directory, attempt + 1);
            } else {
                LOGGER.error("Temporary repository directory could not be deleted after {} background attempts: {}",
                        ASYNCHRONOUS_DELETE_ATTEMPTS, directory);
            }
        }, 1, TimeUnit.SECONDS);
    }

    private boolean deleteDirectoryOnce(Path directory) {
        releaseWindowsFileHandles();
        try {
            Files.walkFileTree(directory, new SimpleFileVisitor<>() {
                @Override
                public java.nio.file.FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                    Files.deleteIfExists(file);
                    return java.nio.file.FileVisitResult.CONTINUE;
                }

                @Override
                public java.nio.file.FileVisitResult postVisitDirectory(Path visitedDirectory, IOException exception) throws IOException {
                    if (exception != null) {
                        throw exception;
                    }
                    Files.deleteIfExists(visitedDirectory);
                    return java.nio.file.FileVisitResult.CONTINUE;
                }
            });
            return true;
        } catch (IOException exception) {
            LOGGER.debug("Temporary repository deletion is delayed by an open handle: {}", directory, exception);
            return false;
        }
    }

    private static void releaseWindowsFileHandles() {
        RepositoryCache.clear();
        System.gc();
        System.runFinalization();
        try {
            Thread.sleep(WINDOWS_HANDLE_RELEASE_DELAY);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    @PreDestroy
    void shutdownCleanupExecutor() {
        cleanupExecutor.shutdown();
    }
}
