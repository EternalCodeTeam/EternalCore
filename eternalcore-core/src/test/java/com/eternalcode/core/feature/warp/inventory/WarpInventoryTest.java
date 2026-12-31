package com.eternalcode.core.feature.warp.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eternalcode.commons.scheduler.Scheduler;
import com.eternalcode.core.configuration.contextual.ConfigItem;
import com.eternalcode.core.feature.warp.Warp;
import com.eternalcode.core.feature.warp.WarpInventoryItem;
import com.eternalcode.core.feature.warp.WarpService;
import com.eternalcode.core.feature.warp.WarpSettings;
import com.eternalcode.core.feature.warp.WarpTeleportService;
import dev.triumphteam.gui.TriumphGui;
import dev.triumphteam.gui.builder.item.PaperNameLoreHandler;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Server;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class WarpInventoryTest {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    @Test
    @SuppressWarnings("deprecation")
    void opensWarpGuiUsingNativePaperComponentApisOnPurpur26_2() {
        Server server = mock(Server.class);
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn("EternalCore");
        PluginManager pluginManager = mock(PluginManager.class);
        ItemFactory itemFactory = mock(ItemFactory.class);
        Inventory inventory = mock(Inventory.class);
        when(inventory.getSize()).thenReturn(27);

        List<ItemMeta> createdMetas = new ArrayList<>();
        when(itemFactory.getItemMeta(any(Material.class))).thenAnswer(invocation -> {
            ItemMeta meta = createMockItemMeta();
            createdMetas.add(meta);
            return meta;
        });
        when(itemFactory.isApplicable(any(ItemMeta.class), any(ItemStack.class))).thenReturn(true);
        when(itemFactory.isApplicable(any(ItemMeta.class), any(Material.class))).thenReturn(true);
        when(itemFactory.asMetaFor(any(ItemMeta.class), any(ItemStack.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(itemFactory.asMetaFor(any(ItemMeta.class), any(Material.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        when(server.createInventory(any(InventoryHolder.class), eq(27), any(Component.class))).thenReturn(inventory);
        when(server.getPluginManager()).thenReturn(pluginManager);
        when(server.getItemFactory()).thenReturn(itemFactory);
        when(server.getBukkitVersion()).thenReturn("26.2-R0.1-SNAPSHOT");

        WarpService warpService = mock(WarpService.class);
        Warp spawnWarp = mock(Warp.class);
        when(spawnWarp.getName()).thenReturn("spawn");
        when(spawnWarp.hasPermissions(any(Player.class))).thenReturn(true);
        when(warpService.findWarp("spawn")).thenReturn(Optional.of(spawnWarp));

        WarpInventoryConfig.BorderSection borderSection = new WarpInventoryConfig.BorderSection();
        borderSection.enabled = true;
        borderSection.material = Material.GRAY_STAINED_GLASS_PANE;
        borderSection.fillType = WarpInventoryConfig.FillType.BORDER;
        borderSection.name = "<gray>Border";
        borderSection.lore = List.of("<dark_gray>Frame");

        ConfigItem warpItem = ConfigItem.builder()
            .withName("<gold>Warp: <white>spawn")
            .withLore(List.of("<gray>Click to teleport"))
            .withMaterial(Material.COMPASS)
            .withTexture("")
            .withSlot(10)
            .withGlow(true)
            .build();

        ConfigItem decorationItem = ConfigItem.builder()
            .withName("<yellow>Info")
            .withLore(List.of("<gray>Warp menu"))
            .withMaterial(Material.BOOK)
            .withTexture("")
            .withSlot(12)
            .withGlow(false)
            .build();

        WarpInventoryConfig.DecorationItemsSection decorationSection = new WarpInventoryConfig.DecorationItemsSection();
        decorationSection.items = List.of(decorationItem);

        WarpInventoryConfigService.WarpInventoryConfigData configData =
            new WarpInventoryConfigService.WarpInventoryConfigData(
                "<dark_gray>» <green>Available warps:",
                borderSection,
                decorationSection,
                Map.of("spawn", new WarpInventoryItem("spawn", warpItem))
            );

        WarpInventoryConfigService configService = mock(WarpInventoryConfigService.class);
        when(configService.getWarpInventoryData()).thenReturn(CompletableFuture.completedFuture(configData));

        Scheduler scheduler = mock(Scheduler.class);
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(0).run();
            return null;
        }).when(scheduler).run(any(Runnable.class));

        Player player = mock(Player.class);

        WarpInventory warpInventory = new WarpInventory(
            warpService,
            server,
            MiniMessage.miniMessage(),
            mock(WarpTeleportService.class),
            mock(WarpSettings.class),
            scheduler,
            configService
        );

        try (
            MockedStatic<RegistryAccess> mockedRegistryAccess = mockStatic(RegistryAccess.class);
            MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)
        ) {
            mockedRegistryAccess.when(RegistryAccess::registryAccess)
                .thenReturn(createStubRegistryAccess(createdMetas));
            bukkit.when(Bukkit::getServer).thenReturn(server);
            bukkit.when(Bukkit::getBukkitVersion).thenReturn("26.2-R0.1-SNAPSHOT");
            bukkit.when(Bukkit::getItemFactory).thenReturn(itemFactory);
            bukkit.when(Bukkit::getPluginManager).thenReturn(pluginManager);

            TriumphGui.init(plugin);
            warpInventory.open(player);
        }

        ArgumentCaptor<Component> titleCaptor = ArgumentCaptor.forClass(Component.class);
        verify(server).createInventory(any(InventoryHolder.class), eq(27), titleCaptor.capture());
        verify(server, never()).createInventory(any(InventoryHolder.class), anyInt(), anyString());
        assertThat(PLAIN.serialize(titleCaptor.getValue())).isEqualTo("» Available warps:");

        verify(player).openInventory(inventory);

        List<String> renderedNames = new ArrayList<>();
        List<List<String>> renderedLores = new ArrayList<>();
        for (ItemMeta meta : createdMetas) {
            verify(meta, never()).setDisplayName(anyString());
            verify(meta, never()).setLore(anyList());

            ArgumentCaptor<Component> nameCaptor = ArgumentCaptor.forClass(Component.class);
            verify(meta, atLeast(0)).displayName(nameCaptor.capture());
            for (Component name : nameCaptor.getAllValues()) {
                renderedNames.add(PLAIN.serialize(name));
            }

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<Component>> loreCaptor = ArgumentCaptor.forClass(List.class);
            verify(meta, atLeast(0)).lore(loreCaptor.capture());
            for (List<Component> lore : loreCaptor.getAllValues()) {
                renderedLores.add(lore.stream().map(PLAIN::serialize).toList());
            }
        }

        assertThat(renderedNames).containsExactlyInAnyOrder("Warp: spawn", "Border", "Info");
        assertThat(renderedLores).containsExactlyInAnyOrder(
            List.of("Click to teleport"),
            List.of("Frame"),
            List.of("Warp menu")
        );
    }

    @Test
    @SuppressWarnings("deprecation")
    void paperNameLoreHandlerUsesNativeItemMetaComponentMethods() {
        ItemMeta meta = mock(ItemMeta.class);
        Component name = Component.text("spawn");
        List<Component> lore = Collections.singletonList(Component.text("Click to teleport"));

        PaperNameLoreHandler.getInstance().name(meta, name);
        PaperNameLoreHandler.getInstance().lore(meta, lore);

        verify(meta).displayName(name);
        verify(meta).lore(lore);
        verify(meta, never()).setDisplayName(anyString());
        verify(meta, never()).setLore(anyList());
    }

    @SuppressWarnings({"unchecked", "removal"})
    private static RegistryAccess createStubRegistryAccess(List<ItemMeta> createdMetas) {
        return new RegistryAccess() {
            private Registry<ItemType> itemRegistry;
            private Registry<Enchantment> enchantmentRegistry;
            private Registry<Keyed> emptyRegistry;

            private Registry<ItemType> itemRegistry() {
                if (this.itemRegistry == null) {
                    this.itemRegistry = createRegistryProxy(key -> {
                        Material material = Material.matchMaterial(key.getKey());
                        Material resolvedMaterial = material != null ? material : Material.STONE;
                        return createItemTypeProxy(resolvedMaterial, createdMetas);
                    });
                }
                return this.itemRegistry;
            }

            private Registry<Enchantment> enchantmentRegistry() {
                if (this.enchantmentRegistry == null) {
                    this.enchantmentRegistry = createRegistryProxy(key -> mock(Enchantment.class));
                }
                return this.enchantmentRegistry;
            }

            private Registry<Keyed> emptyRegistry() {
                if (this.emptyRegistry == null) {
                    this.emptyRegistry = createRegistryProxy(key -> null);
                }
                return this.emptyRegistry;
            }

            @Override
            public <T extends Keyed> @NotNull Registry<T> getRegistry(@NotNull Class<T> type) {
                if (Enchantment.class.equals(type)) {
                    return (Registry<T>) this.enchantmentRegistry();
                }
                if (ItemType.class.equals(type)) {
                    return (Registry<T>) this.itemRegistry();
                }
                return (Registry<T>) this.emptyRegistry();
            }

            @Override
            public <T extends Keyed> @NotNull Registry<T> getRegistry(@NotNull RegistryKey<T> registryKey) {
                if (RegistryKey.ENCHANTMENT.equals(registryKey)) {
                    return (Registry<T>) this.enchantmentRegistry();
                }
                if (RegistryKey.ITEM.equals(registryKey)) {
                    return (Registry<T>) this.itemRegistry();
                }
                return (Registry<T>) this.emptyRegistry();
            }
        };
    }

    @SuppressWarnings("unchecked")
    private static <T extends Keyed> Registry<T> createRegistryProxy(java.util.function.Function<NamespacedKey, T> lookup) {
        return (Registry<T>) Proxy.newProxyInstance(
            Registry.class.getClassLoader(),
            new Class<?>[]{Registry.class},
            (proxy, method, args) -> {
                String name = method.getName();
                if (("get".equals(name) || "getOrThrow".equals(name)) && args != null && args.length == 1 && args[0] instanceof NamespacedKey key) {
                    return lookup.apply(key);
                }
                if ("iterator".equals(name)) {
                    return Collections.emptyIterator();
                }
                if ("stream".equals(name)) {
                    return java.util.stream.Stream.empty();
                }
                return null;
            }
        );
    }

    private static ItemType createItemTypeProxy(Material material, List<ItemMeta> createdMetas) {
        return (ItemType) Proxy.newProxyInstance(
            ItemType.class.getClassLoader(),
            new Class<?>[]{ItemType.Typed.class},
            (proxy, method, args) -> {
                if ("createItemStack".equals(method.getName())) {
                    ItemMeta meta = createMockItemMeta();
                    createdMetas.add(meta);
                    ItemStack delegate = mock(ItemStack.class);
                    when(delegate.getItemMeta()).thenReturn(meta);
                    when(delegate.setItemMeta(any())).thenReturn(true);
                    when(delegate.getType()).thenReturn(material);
                    when(delegate.clone()).thenReturn(delegate);
                    return delegate;
                }
                return null;
            }
        );
    }

    private static ItemMeta createMockItemMeta() {
        ItemMeta meta = mock(ItemMeta.class);
        PersistentDataContainer pdc = mock(PersistentDataContainer.class);
        when(meta.getPersistentDataContainer()).thenReturn(pdc);
        when(meta.clone()).thenReturn(meta);
        return meta;
    }

}
