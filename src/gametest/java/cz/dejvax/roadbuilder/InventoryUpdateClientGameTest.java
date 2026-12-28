package cz.dejvax.roadbuilder;

import com.sun.net.httpserver.HttpServer;
import cz.dejvax.roadbuilder.client.*;
import cz.dejvax.roadbuilder.test.ChatMessagesAccessor;
import cz.dejvax.roadbuilder.update.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.*;

public class InventoryUpdateClientGameTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try { runScenario(context); } catch (Exception e) { throw new RuntimeException(e); }
    }
    private void runScenario(ClientGameTestContext context) throws Exception {
        AtomicInteger requests = new AtomicInteger(), status = new AtomicInteger(200);
        AtomicReference<String> body = new AtomicReference<>(catalog("0.5.1-beta", "26.3"));
        var fixture = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        fixture.createContext("/updates", exchange -> { requests.incrementAndGet(); byte[] bytes = body.get().getBytes(StandardCharsets.UTF_8); exchange.sendResponseHeaders(status.get(), bytes.length); exchange.getResponseBody().write(bytes); exchange.close(); });
        fixture.start();
        Path config = Files.createTempDirectory("roadbuilder-update-test-").resolve("client.json");
        URI endpoint = URI.create("http://localhost:" + fixture.getAddress().getPort() + "/updates");
        AtomicReference<ClientUpdateChecker> checkerRef = new AtomicReference<>();
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().setGameMode(GameType.CREATIVE));
            context.waitFor(mc -> mc.player != null && mc.player.hasInfiniteMaterials(), 200);
            context.runOnClient(mc -> {
                var screen = new CreativeModeInventoryScreen(mc.player, mc.level.enabledFeatures(), false); mc.gui.setScreen(screen);
                if (!screen.setSelectedTab(RoadBlocks.TAB)) throw new AssertionError("Custom creative tab not selectable");
                List<Item> actual = RoadBlocks.TAB.getDisplayItems().stream().map(ItemStack::getItem).toList();
                if (!actual.equals(RoadBlocks.creativeItems()) || actual.size() != RoadBlocks.BLOCKS.size() + 2 || actual.getFirst() != RoadBlocks.TOOL)
                    throw new AssertionError("Creative tab has missing, duplicated or unordered items");
                Set<Item> registered = new HashSet<>(); registered.add(RoadBlocks.TOOL); registered.add(RoadBlocks.AUTOMATIC_TOOL); RoadBlocks.BLOCKS.values().forEach(b -> registered.add(b.asItem()));
                if (!new HashSet<>(actual).equals(registered)) throw new AssertionError("Not every registered block is available");
                for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
                    var id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
                    if (id.getNamespace().equals("minecraft") && tab.getType() == CreativeModeTab.Type.CATEGORY
                        && tab.getDisplayItems().stream().anyMatch(stack -> registered.contains(stack.getItem())))
                        throw new AssertionError("Road Builder item in vanilla category " + id);
                }
                if (!CreativeModeTabs.searchTab().getDisplayItems().stream().map(ItemStack::getItem).collect(java.util.stream.Collectors.toSet()).containsAll(registered))
                    throw new AssertionError("Global creative search lost items");
                if (!ClientUpdateChecker.INSTANCE.installed().equals(FabricLoader.getInstance().getModContainer(RoadBuilder.ID).orElseThrow().getMetadata().getVersion().getFriendlyString()))
                    throw new AssertionError("Installed version is not mod metadata");
            });
            context.waitTicks(4); context.takeScreenshot("041-creative-road-builder-category");
            context.runOnClient(mc -> {
                var screen = (CreativeModeInventoryScreen) mc.gui.screen(); screen.setSelectedTab(CreativeModeTabs.searchTab());
            });
            context.getInput().typeChars("dejvax_road_builder:");
            context.waitFor(mc -> ((CreativeModeInventoryScreen) mc.gui.screen()).getMenu().items.size() == RoadBlocks.BLOCKS.size() + 2, 200);
            context.waitTicks(5); context.takeScreenshot("041-creative-global-search");
            world.getServer().runOnServer(server -> {
                try (var input = getClass().getResourceAsStream("/fixtures/road-builder-0.4.0-projects.json")) {
                    var player = world.getConnection().getServerPlayer();
                    String saved = new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("00000000-0000-0000-0000-000000000040", player.getUUID().toString());
                    Path file = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("dejvax-road-builder/projects.json");
                    Files.createDirectories(file.getParent()); Files.writeString(file, saved);
                    cz.dejvax.roadbuilder.manual.ManualConstruction.start(server);
                    var project = cz.dejvax.roadbuilder.manual.ManualConstruction.selected(player);
                    if (!project.name().equals("Road 0_4_0") || project.opacity() != 55 || project.design() == null || project.entries().size() != 4)
                        throw new AssertionError("Published 0.4.0 save did not load exactly");
                    for (var entry : project.entries()) player.level().setBlock(cz.dejvax.roadbuilder.manual.ManualConstruction.pos(entry), cz.dejvax.roadbuilder.manual.ManualConstruction.state(entry.state()), 3);
                    if (cz.dejvax.roadbuilder.manual.ManualConstruction.summary(player, project).complete() != 3 || !Files.readString(file).equals(saved))
                        throw new AssertionError("Old block states, progress or original save changed");
                    cz.dejvax.roadbuilder.manual.ManualConstruction.sync(player);
                } catch (java.io.IOException e) { throw new RuntimeException(e); }
            });
            context.waitFor(mc -> RoadBuilderClient.projectCount() == 1, 200);
            context.waitFor(mc -> ClientUpdateChecker.INSTANCE.session().status() == UpdateCheckSession.Status.CURRENT, 300);
            context.runOnClient(mc -> {
                mc.gui.setScreen(null);
                var checker = new ClientUpdateChecker(config, ClientUpdateChecker.INSTANCE.installed(), "26.3", "0.20.1", () -> {
                    if (net.minecraft.client.Minecraft.getInstance().isSameThread()) throw new AssertionError("Update HTTP ran on the render thread");
                    return UpdateHttpClient.fetch(endpoint, Duration.ofSeconds(3));
                });
                checkerRef.set(checker); checker.joinedWorld();
            });
            context.waitFor(mc -> checkerRef.get().session().status() == UpdateCheckSession.Status.AVAILABLE, 200);
            context.runOnClient(mc -> {
                var checker = checkerRef.get(); checker.tick(mc); checker.tick(mc); checker.joinedWorld(); checker.tick(mc);
                var messages = ((ChatMessagesAccessor) mc.gui.hud.getChat()).roadbuilder$messages().stream().filter(m -> m.content().getString().startsWith("[Dejvax Road Builder]")).toList();
                if (messages.size() != 1) throw new AssertionError("Notification count should be one: " + messages.size());
                List<ClickEvent> links = new ArrayList<>();
                messages.getFirst().content().visit((style, text) -> { if (style.getClickEvent() != null) links.add(style.getClickEvent()); return Optional.empty(); }, Style.EMPTY);
                if (links.size() != 2 || links.stream().anyMatch(event -> !(event instanceof ClickEvent.OpenUrl))) throw new AssertionError("Chat links do not use OPEN_URL");
                if (requests.get() != 1) throw new AssertionError("Automatic check repeated");
            });
            context.takeScreenshot("041-update-notification");
            context.runOnClient(mc -> mc.gui.setScreen(new UpdateScreen(null, checkerRef.get())));
            context.waitTicks(3); context.takeScreenshot("041-update-settings-available");
            context.runOnClient(mc -> { mc.options.chatLinks().set(true); mc.options.chatLinksPrompt().set(true); });
            context.clickScreenButton("roadbuilder.update.download");
            context.waitFor(mc -> mc.gui.screen().getClass().getSimpleName().equals("ConfirmLinkScreen"), 100);
            context.takeScreenshot("041-download-open-url-confirmation"); context.clickScreenButton("gui.no");
            context.waitFor(mc -> mc.gui.screen() instanceof UpdateScreen, 100);
            context.clickScreenButton("roadbuilder.update.notifications.on");
            context.runOnClient(mc -> { if (new UpdatePreferences(config).enabled()) throw new AssertionError("Notification preference not persisted"); });
            body.set(catalog("99.0.0-beta", "26.4")); context.clickScreenButton("roadbuilder.update.check");
            context.waitFor(mc -> checkerRef.get().session().status() == UpdateCheckSession.Status.CURRENT, 200);
            context.takeScreenshot("041-incompatible-update-excluded");
            status.set(503); context.clickScreenButton("roadbuilder.update.check");
            context.waitFor(mc -> checkerRef.get().session().status() == UpdateCheckSession.Status.FAILED, 200);
            context.takeScreenshot("041-update-service-unavailable");
            status.set(200); body.set(catalog("0.5.1-beta", "26.3")); context.clickScreenButton("roadbuilder.update.check");
            context.waitFor(mc -> checkerRef.get().session().status() == UpdateCheckSession.Status.AVAILABLE, 200);
            context.runOnClient(mc -> { checkerRef.get().tick(mc); long count = ((ChatMessagesAccessor) mc.gui.hud.getChat()).roadbuilder$messages().stream().filter(m -> m.content().getString().startsWith("[Dejvax Road Builder]")).count(); if (count != 1) throw new AssertionError("Manual checks repeated notification"); mc.gui.setScreen(null); });
        } finally { fixture.stop(0); Files.deleteIfExists(config); Files.deleteIfExists(config.getParent()); }
    }
    private static String catalog(String version, String minecraft) {
        return "{\"schemaVersion\":1,\"mods\":[{\"modId\":\"dejvax_road_builder\",\"repository\":\"dejviiikk/dejvax-road-builder\",\"releases\":[{\"version\":\"" + version + "\",\"minecraftVersions\":[\"" + minecraft + "\"],\"loader\":\"fabric\",\"loaderVersions\":[\">=0.20.1\"],\"environment\":\"*\",\"downloadUrl\":\"https://github.com/dejviiikk/dejvax-road-builder/releases/download/v" + version + "/mod.jar\",\"changelogUrl\":\"https://github.com/dejviiikk/dejvax-road-builder/releases/tag/v" + version + "\"}]}]}";
    }
}
