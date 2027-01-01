package com.eternalcode.core.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.eternalcode.core.loader.dependency.Dependency;
import com.eternalcode.core.loader.relocation.Relocation;
import java.util.List;
import org.junit.jupiter.api.Test;

class EternalCoreLoaderConstantsTest {

    @Test
    void usesPaperTriumphGuiArtifactInsteadOfBukkitArtifact() {
        List<Dependency> dependencies = EternalCoreLoaderConstants.dependencies();

        assertTrue(
            dependencies.stream().anyMatch(dep ->
                "dev.triumphteam".equals(dep.getGroupId()) && "triumph-gui-paper".equals(dep.getArtifactId())),
            "Expected dev.triumphteam:triumph-gui-paper to be declared in runtime loader dependencies"
        );
        assertFalse(
            dependencies.stream().anyMatch(dep ->
                "dev.triumphteam".equals(dep.getGroupId()) && "triumph-gui".equals(dep.getArtifactId())),
            "Unexpected bare dev.triumphteam:triumph-gui dependency in runtime loader dependencies"
        );
    }

    @Test
    void relocatesTriumphTeamPackage() {
        List<Relocation> relocations = EternalCoreLoaderConstants.relocations();

        assertTrue(
            relocations.stream().anyMatch(relocation ->
                "dev.triumphteam".equals(relocation.pattern())
                    && "com.eternalcode.core.libs.dev.triumphteam".equals(relocation.relocatedPattern()))
        );
    }

}
