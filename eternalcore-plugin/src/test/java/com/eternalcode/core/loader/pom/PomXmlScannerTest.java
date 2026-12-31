package com.eternalcode.core.loader.pom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.eternalcode.core.loader.dependency.Dependency;
import com.eternalcode.core.loader.dependency.DependencyCollector;
import com.eternalcode.core.loader.repository.LocalRepository;
import com.eternalcode.core.loader.repository.Repository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PomXmlScannerTest {

    @Test
    void excludesWildcardTransitiveDependenciesLikeTriumphGuiPaper(@TempDir Path tempDir) throws IOException {
        Path remoteRepoDir = tempDir.resolve("remote");
        Path localRepoDir = tempDir.resolve("local");
        Files.createDirectories(remoteRepoDir);
        Files.createDirectories(localRepoDir);

        writePom(remoteRepoDir, "dev.triumphteam", "triumph-gui-paper", "3.1.13", """
            <project>
              <dependencies>
                <dependency>
                  <groupId>dev.triumphteam</groupId>
                  <artifactId>triumph-gui</artifactId>
                  <version>3.1.13</version>
                  <scope>compile</scope>
                  <exclusions>
                    <exclusion>
                      <groupId>net.kyori</groupId>
                      <artifactId>*</artifactId>
                    </exclusion>
                  </exclusions>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "dev.triumphteam", "triumph-gui", "3.1.13", """
            <project>
              <dependencies>
                <dependency>
                  <groupId>net.kyori</groupId>
                  <artifactId>adventure-api</artifactId>
                  <version>4.22.0</version>
                  <scope>compile</scope>
                </dependency>
                <dependency>
                  <groupId>net.kyori</groupId>
                  <artifactId>adventure-platform-bukkit</artifactId>
                  <version>4.4.1</version>
                  <scope>compile</scope>
                </dependency>
                <dependency>
                  <groupId>com.example</groupId>
                  <artifactId>helper</artifactId>
                  <version>1.0.0</version>
                  <scope>compile</scope>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "net.kyori", "adventure-platform-bukkit", "4.4.1", """
            <project>
              <dependencies>
                <dependency>
                  <groupId>net.kyori</groupId>
                  <artifactId>adventure-platform-facet</artifactId>
                  <version>4.4.1</version>
                  <scope>compile</scope>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "com.example", "helper", "1.0.0", "<project/>");

        LocalRepository localRepo = new LocalRepository(localRepoDir);
        Repository remoteRepo = new LocalRepository(remoteRepoDir);
        PomXmlScanner scanner = new PomXmlScanner(List.of(remoteRepo), localRepo);

        DependencyCollector collector = new DependencyCollector();
        Dependency root = Dependency.of("dev.triumphteam", "triumph-gui-paper", "3.1.13");
        scanner.findAllChildren(collector, root);
        collector.addScannedDependency(root);

        Set<String> resolved = collector.getScannedDependencies().stream()
            .map(Dependency::getGroupArtifactId)
            .collect(Collectors.toSet());

        assertEquals(
            Set.of(
                "dev.triumphteam:triumph-gui-paper",
                "dev.triumphteam:triumph-gui",
                "com.example:helper"
            ),
            resolved
        );
    }

    @Test
    void propagatesExactExclusionAcrossMultipleTransitiveHops(@TempDir Path tempDir) throws IOException {
        Path remoteRepoDir = tempDir.resolve("remote");
        Path localRepoDir = tempDir.resolve("local");
        Files.createDirectories(remoteRepoDir);
        Files.createDirectories(localRepoDir);

        writePom(remoteRepoDir, "com.example", "root", "1.0.0", """
            <project>
              <dependencies>
                <dependency>
                  <groupId>com.example</groupId>
                  <artifactId>mid</artifactId>
                  <version>1.0.0</version>
                  <exclusions>
                    <exclusion>
                      <groupId>com.legacy</groupId>
                      <artifactId>broken-bridge</artifactId>
                    </exclusion>
                  </exclusions>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "com.example", "mid", "1.0.0", """
            <project>
              <dependencies>
                <dependency>
                  <groupId>com.example</groupId>
                  <artifactId>leaf</artifactId>
                  <version>1.0.0</version>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "com.example", "leaf", "1.0.0", """
            <project>
              <dependencies>
                <dependency>
                  <groupId>com.legacy</groupId>
                  <artifactId>broken-bridge</artifactId>
                  <version>1.0.0</version>
                </dependency>
                <dependency>
                  <groupId>com.legacy</groupId>
                  <artifactId>safe-api</artifactId>
                  <version>1.0.0</version>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "com.legacy", "safe-api", "1.0.0", "<project/>");

        LocalRepository localRepo = new LocalRepository(localRepoDir);
        PomXmlScanner scanner = new PomXmlScanner(List.of(new LocalRepository(remoteRepoDir)), localRepo);

        DependencyCollector collector = new DependencyCollector();
        scanner.findAllChildren(collector, Dependency.of("com.example", "root", "1.0.0"));

        Set<String> resolved = collector.getScannedDependencies().stream()
            .map(Dependency::getGroupArtifactId)
            .collect(Collectors.toSet());

        assertTrue(resolved.contains("com.example:mid"));
        assertTrue(resolved.contains("com.example:leaf"));
        assertTrue(resolved.contains("com.legacy:safe-api"));
        assertFalse(resolved.contains("com.legacy:broken-bridge"));
    }

    @Test
    void resolvesTransitiveDependencyWhenAnotherPathDoesNotExcludeIt(@TempDir Path tempDir) throws IOException {
        Path remoteRepoDir = tempDir.resolve("remote");
        Path localRepoDir = tempDir.resolve("local");
        Files.createDirectories(remoteRepoDir);
        Files.createDirectories(localRepoDir);

        writePom(remoteRepoDir, "com.example", "excluding-root", "1.0.0", """
            <project>
              <dependencies>
                <dependency>
                  <groupId>com.example</groupId>
                  <artifactId>shared</artifactId>
                  <version>1.0.0</version>
                  <exclusions>
                    <exclusion>
                      <groupId>com.example</groupId>
                      <artifactId>optional-transitive</artifactId>
                    </exclusion>
                  </exclusions>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "com.example", "including-root", "1.0.0", """
            <project>
              <dependencies>
                <dependency>
                  <groupId>com.example</groupId>
                  <artifactId>shared</artifactId>
                  <version>1.0.0</version>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "com.example", "shared", "1.0.0", """
            <project>
              <dependencies>
                <dependency>
                  <groupId>com.example</groupId>
                  <artifactId>optional-transitive</artifactId>
                  <version>1.0.0</version>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "com.example", "optional-transitive", "1.0.0", "<project/>");

        LocalRepository localRepo = new LocalRepository(localRepoDir);
        PomXmlScanner scanner = new PomXmlScanner(List.of(new LocalRepository(remoteRepoDir)), localRepo);

        DependencyCollector collector = new DependencyCollector();
        scanner.findAllChildren(collector, Dependency.of("com.example", "excluding-root", "1.0.0"));

        Set<String> afterExcluding = collector.getScannedDependencies().stream()
            .map(Dependency::getGroupArtifactId)
            .collect(Collectors.toSet());
        assertFalse(afterExcluding.contains("com.example:optional-transitive"));

        scanner.findAllChildren(collector, Dependency.of("com.example", "including-root", "1.0.0"));

        Set<String> afterIncluding = collector.getScannedDependencies().stream()
            .map(Dependency::getGroupArtifactId)
            .collect(Collectors.toSet());
        assertTrue(afterIncluding.contains("com.example:optional-transitive"));
    }

    @Test
    void readsDirectDependencyCoordinatesWhenExclusionsAppearBeforeGroupId(@TempDir Path tempDir) throws IOException {
        Path remoteRepoDir = tempDir.resolve("remote");
        Path localRepoDir = tempDir.resolve("local");
        Files.createDirectories(remoteRepoDir);
        Files.createDirectories(localRepoDir);

        writePom(remoteRepoDir, "com.example", "root", "1.0.0", """
            <project>
              <dependencies>
                <dependency>
                  <exclusions>
                    <exclusion>
                      <groupId>net.kyori</groupId>
                      <artifactId>*</artifactId>
                    </exclusion>
                  </exclusions>
                  <groupId>com.example</groupId>
                  <artifactId>target</artifactId>
                  <version>1.0.0</version>
                </dependency>
              </dependencies>
            </project>
            """);

        writePom(remoteRepoDir, "com.example", "target", "1.0.0", "<project/>");

        LocalRepository localRepo = new LocalRepository(localRepoDir);
        PomXmlScanner scanner = new PomXmlScanner(List.of(new LocalRepository(remoteRepoDir)), localRepo);

        DependencyCollector collector = new DependencyCollector();
        scanner.findAllChildren(collector, Dependency.of("com.example", "root", "1.0.0"));

        Set<String> resolved = collector.getScannedDependencies().stream()
            .map(Dependency::getGroupArtifactId)
            .collect(Collectors.toSet());
        assertEquals(Set.of("com.example:target"), resolved);
    }

    private static void writePom(
        Path repoRoot,
        String groupId,
        String artifactId,
        String version,
        String content
    ) throws IOException {
        Path pomPath = repoRoot
            .resolve(groupId.replace('.', '/'))
            .resolve(artifactId)
            .resolve(version)
            .resolve(artifactId + "-" + version + ".pom");
        Files.createDirectories(pomPath.getParent());
        Files.writeString(pomPath, content, StandardCharsets.UTF_8);
    }

}
