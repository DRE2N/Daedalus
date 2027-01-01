package com.magmaguy.freeminecraftmodels.customentity.core;

import com.magmaguy.freeminecraftmodels.MetadataHandler;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntity;
import com.magmaguy.freeminecraftmodels.customentity.PropEntity;
import com.magmaguy.freeminecraftmodels.dataconverter.SkeletonBlueprint;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The main thread stops the server while a thread of the clock is busy with a model. */
class SkeletonWatchersLockTest {

    /** Paper holds it while it disables a plugin, and also needs it to tell whether a plugin is enabled. */
    private final Object pluginManagerLock = new Object();
    private final UUID viewer = new UUID(1, 2);
    /** The worker has the model and is about to ask who the player is. */
    private final CountDownLatch hiding = new CountDownLatch(1);
    private final List<Runnable> scheduled = new ArrayList<>();
    private final World world = fake(World.class, (method, args) -> null);

    private static <T> T fake(Class<T> type, BiFunction<String, Object[], Object> answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) -> {
            Object result = answer.apply(method.getName(), args);
            if (result == null && method.getReturnType() == boolean.class) return false;
            if (result == null && method.getReturnType() == String.class) return "daedalus";
            return result;
        }));
    }

    private static void setServer(Server server) throws ReflectiveOperationException {
        Field field = Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        field.set(null, server);
    }

    @BeforeEach
    void start() throws ReflectiveOperationException {
        Player player = fake(Player.class, (method, args) -> switch (method) {
            case "isValid" -> {
                hiding.countDown();
                yield true;
            }
            case "getUniqueId" -> viewer;
            default -> null;
        });
        PluginManager plugins = fake(PluginManager.class, (method, args) -> {
            synchronized (pluginManagerLock) {
                return null;
            }
        });
        BukkitScheduler scheduler = fake(BukkitScheduler.class, (method, args) -> {
            if (method.equals("runTask")) scheduled.add((Runnable) args[1]);
            return null;
        });
        MetadataHandler.PLUGIN = fake(Plugin.class, (method, args) -> null);
        setServer(fake(Server.class, (method, args) -> switch (method) {
            case "getPlayer" -> player;
            case "getPluginManager" -> plugins;
            case "getScheduler" -> scheduler;
            default -> null;
        }));
        setOnline(Map.of(viewer, player));
    }

    @AfterEach
    void stop() throws ReflectiveOperationException {
        setServer(null);
        MetadataHandler.PLUGIN = null;
        setOnline(Map.of());
    }

    /** The player is online, but in no world: nobody is around the model. */
    private static void setOnline(Map<UUID, Player> players) throws ReflectiveOperationException {
        Field field = Onlookers.class.getDeclaredField("byId");
        field.setAccessible(true);
        field.set(null, players);
    }

    private static class TestModel extends ModeledEntity {
        private Location location;

        private TestModel() {
            super(null, null);
        }

        @Override
        public Location getLocation() {
            return location;
        }
    }

    private static class TestProp extends PropEntity {
        private Location location;
        private List<Thread> readers;

        private TestProp() {
            super(null, (Location) null);
        }

        @Override
        public Location getLocation() {
            return location;
        }

        @Override
        public Entity getUnderlyingEntity() {
            return null;
        }

        @Override
        public void showRealBlocksToPlayer(Player player) {
            readers.add(Thread.currentThread());
        }
    }

    /** The constructor needs a converted model, so it is left out. */
    private static <T> T raw(Class<T> type) throws ReflectiveOperationException {
        return type.cast(ReflectionFactory.getReflectionFactory().newConstructorForSerialization(type, Object.class.getDeclaredConstructor()).newInstance());
    }

    @SuppressWarnings("unchecked")
    private SkeletonWatchers watched(ModeledEntity model) throws ReflectiveOperationException {
        Skeleton skeleton = new Skeleton(new SkeletonBlueprint(List.of(),
                List.of(Map.of("name", "body", "origin", List.of(0D, 0D, 0D), "children", new ArrayList<>())), new HashMap<>(), Map.of(), "test", ""), null);
        skeleton.setModeledEntity(model);
        Field viewers = SkeletonWatchers.class.getDeclaredField("viewers");
        viewers.setAccessible(true);
        ((Set<UUID>) viewers.get(skeleton.getSkeletonWatchers())).add(viewer);
        return skeleton.getSkeletonWatchers();
    }

    private SkeletonWatchers watchedModel() throws ReflectiveOperationException {
        TestModel model = raw(TestModel.class);
        model.location = new Location(world, 0, 0, 0);
        return watched(model);
    }

    private interface Action {
        void run() throws Exception;
    }

    private static Thread start(String name, Action action) {
        Thread thread = new Thread(() -> {
            try {
                action.run();
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        }, name);
        // A deadlock must not keep the tests from ending
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    private static void assertEnds(Thread thread) throws InterruptedException {
        thread.join(5000);
        assertFalse(thread.isAlive(), thread.getName() + " hangs");
    }

    @Test
    void nobodyWaitsWhenAPluginIsDisabledWhileAWorkerHidesAModel() throws Exception {
        SkeletonWatchers watchers = watchedModel();
        AtomicInteger removed = new AtomicInteger();
        List<Long> waited = new ArrayList<>();
        Thread main = start("Server thread", () -> {
            synchronized (pluginManagerLock) {
                // Nobody is around anymore, so the one viewer loses the model
                start("Daedalus-Worker", watchers::refresh);
                assertTrue(hiding.await(5, TimeUnit.SECONDS));
                long start = System.nanoTime();
                watchers.close(removed::incrementAndGet);
                waited.add(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
            }
        });
        assertEnds(main);
        assertEquals(1, removed.get());
        assertTrue(waited.getFirst() < SkeletonWatchers.PATIENCE_MILLIS, "waited for " + waited + " ms");
    }

    @Test
    void aWorkerThatNeverLetsGoOnlyCostsAWarning() throws Exception {
        SkeletonWatchers watchers = watchedModel();
        AtomicInteger removed = new AtomicInteger();
        CountDownLatch holding = new CountDownLatch(1), release = new CountDownLatch(1);
        Thread worker = start("Daedalus-Worker", () -> watchers.exclusively(() -> {
            holding.countDown();
            try {
                release.await();
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }));
        assertTrue(holding.await(5, TimeUnit.SECONDS));
        assertEnds(start("Server thread", () -> watchers.close(removed::incrementAndGet)));
        assertEquals(0, removed.get());

        // Should it let go after all, the model still goes away, and only once
        release.countDown();
        assertEnds(worker);
        assertEquals(1, removed.get());
        AtomicInteger later = new AtomicInteger();
        watchers.exclusively(later::incrementAndGet);
        assertEquals(0, later.get());
        assertEquals(1, removed.get());
    }

    @Test
    void aWorkerLeavesTheBlocksBehindAPropToTheMainThread() throws Exception {
        TestProp prop = raw(TestProp.class);
        prop.location = new Location(world, 0, 0, 0);
        prop.readers = new ArrayList<>();
        SkeletonWatchers watchers = watched(prop);
        assertEnds(start("Daedalus-Worker", watchers::refresh));
        assertEquals(List.of(), prop.readers);
        assertEquals(1, scheduled.size());
        scheduled.getFirst().run();
        assertEquals(List.of(Thread.currentThread()), prop.readers);
    }
}
