package com.eternalcode.core.feature.jail;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eternalcode.core.configuration.ConfigurationManager;
import com.eternalcode.core.configuration.implementation.LocationsConfiguration;
import com.eternalcode.core.event.EventCaller;
import com.eternalcode.core.feature.spawn.SpawnService;
import com.eternalcode.core.feature.teleport.TeleportService;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class JailServiceImplTest {

    private final TeleportService teleportService = mock(TeleportService.class);
    private final SpawnService spawnService = mock(SpawnService.class);
    private final PrisonerRepository prisonerRepository = mock(PrisonerRepository.class);
    private final Server server = mock(Server.class);

    @Test
    void releaseAllPlayersWorksWhenSpawnIsNotSet() {
        UUID uniqueId = UUID.randomUUID();
        Player player = mock(Player.class);
        JailedPlayer prisoner = new JailedPlayer(uniqueId, Instant.now(), Duration.ofMinutes(30), "admin");

        when(this.server.getPlayer(uniqueId)).thenReturn(player);
        when(this.prisonerRepository.getPrisoners()).thenReturn(CompletableFuture.completedFuture(Set.of(prisoner)));
        // an unset spawn has no location, and teleporting to it throws
        doThrow(NullPointerException.class).when(this.teleportService).teleport(any(), isNull());

        JailServiceImpl jailService = new JailServiceImpl(
            this.teleportService,
            this.spawnService,
            mock(JailSettings.class),
            mock(EventCaller.class),
            this.server,
            this.prisonerRepository,
            mock(LocationsConfiguration.class),
            mock(ConfigurationManager.class)
        );

        jailService.releaseAllPlayers();

        assertTrue(jailService.getJailedPlayers().isEmpty());
        verify(this.spawnService).teleportToSpawn(player);
        verify(this.prisonerRepository).deleteAllPrisoners();
    }

}
