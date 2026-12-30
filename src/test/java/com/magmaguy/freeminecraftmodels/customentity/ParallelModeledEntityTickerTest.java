package com.magmaguy.freeminecraftmodels.customentity;

import com.magmaguy.freeminecraftmodels.api.ModeledEntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParallelModeledEntityTickerTest {

    private ParallelModeledEntityTicker ticker;

    /** Does what the test wants instead of moving bones. */
    private static class TestModel extends ModeledEntity {
        private Runnable onTick;

        private TestModel() {
            super(null, null);
        }

        @Override
        public void tick() {
            onTick.run();
        }
    }

    /** The constructor needs a server and a converted model, so it is left out. */
    private static TestModel model(Runnable onTick) {
        try {
            TestModel model = (TestModel) ReflectionFactory.getReflectionFactory()
                    .newConstructorForSerialization(TestModel.class, Object.class.getDeclaredConstructor()).newInstance();
            model.onTick = onTick;
            return model;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Waits for one tick, and then makes sure that no other follows. */
    private static void assertTickedOnce(Semaphore ticks) throws InterruptedException {
        assertTrue(ticks.tryAcquire(5, TimeUnit.SECONDS));
        assertFalse(ticks.tryAcquire(100, TimeUnit.MILLISECONDS));
    }

    @AfterEach
    void cleanUp() {
        if (ticker != null) ticker.shutdown();
        ModeledEntity.loadedModeledEntities.clear();
    }

    @Test
    void modelsCanComeAndGoOnSeveralThreads() throws InterruptedException {
        int threadCount = 4;
        int modelsPerThread = 100;
        AtomicInteger failures = new AtomicInteger();
        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < threadCount; t++) {
            List<ModeledEntity> own = new ArrayList<>();
            for (int i = 0; i < modelsPerThread; i++) own.add(model(() -> { }));
            Thread thread = new Thread(() -> {
                try {
                    for (int round = 0; round < 500; round++) {
                        ModeledEntity.loadedModeledEntities.addAll(own);
                        ModeledEntity.getLoadedModeledEntities();
                        own.forEach(ModeledEntity.loadedModeledEntities::remove);
                    }
                    ModeledEntity.loadedModeledEntities.addAll(own);
                } catch (RuntimeException e) {
                    failures.incrementAndGet();
                }
            });
            // A plain HashSet can end in an endless loop here
            thread.setDaemon(true);
            threads.add(thread);
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join(20_000);
            assertFalse(thread.isAlive());
        }

        assertEquals(0, failures.get());
        assertEquals(threadCount * modelsPerThread, ModeledEntity.loadedModeledEntities.size());
        assertEquals(threadCount * modelsPerThread, new ArrayList<>(ModeledEntity.getLoadedModeledEntities()).size());
    }

    @Test
    void callersGetTheirOwnCopy() {
        ModeledEntity.loadedModeledEntities.add(model(() -> { }));
        HashSet<ModeledEntity> copy = ModeledEntityManager.getAllEntities();
        copy.clear();
        assertEquals(1, ModeledEntity.getLoadedModeledEntities().size());
    }

    @Test
    void aPendingModelIsNotAddedTwiceByARebalance() throws InterruptedException {
        ticker = new ParallelModeledEntityTicker(4);
        Semaphore ticks = new Semaphore(0);
        TestModel model = model(ticks::release);
        ModeledEntity.loadedModeledEntities.add(model);
        ticker.registerNewEntity(model);

        ticker.requestRebalance();
        ticker.dispatchWork();
        assertTickedOnce(ticks);
    }

    @Test
    void aRebalanceDropsRemovedModels() throws InterruptedException {
        ticker = new ParallelModeledEntityTicker(1);
        Semaphore removedTicks = new Semaphore(0);
        Semaphore loadedTicks = new Semaphore(0);
        ticker.registerNewEntity(model(removedTicks::release));
        ticker.dispatchWork();
        assertTickedOnce(removedTicks);

        ModeledEntity.loadedModeledEntities.add(model(loadedTicks::release));
        ticker.requestRebalance();
        ticker.dispatchWork();
        assertTickedOnce(loadedTicks);
        assertEquals(0, removedTicks.availablePermits());
    }

    @Test
    void aSlowPassIsNeitherOvertakenNorRebalanced() throws InterruptedException {
        ticker = new ParallelModeledEntityTicker(4);
        Semaphore started = new Semaphore(0);
        CountDownLatch release = new CountDownLatch(1);
        TestModel slow = model(() -> {
            started.release();
            try {
                release.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        ModeledEntity.loadedModeledEntities.add(slow);
        ticker.registerNewEntity(slow);

        ticker.dispatchWork();
        ticker.dispatchWork();
        assertTickedOnce(started);

        // Other models would move it to another partition
        for (int i = 0; i < 20; i++) ModeledEntity.loadedModeledEntities.add(model(() -> { }));
        ticker.requestRebalance();
        ticker.dispatchWork();
        assertFalse(started.tryAcquire(100, TimeUnit.MILLISECONDS));

        // It goes on once the slow pass is over
        release.countDown();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!started.tryAcquire(20, TimeUnit.MILLISECONDS)) {
            assertTrue(System.nanoTime() < deadline);
            ticker.dispatchWork();
        }
        assertEquals(5, ticker.getAveragePartitionSize());
    }

    @Test
    void aBrokenModelDoesNotStopTheOthers() throws InterruptedException {
        ticker = new ParallelModeledEntityTicker(1);
        Semaphore ticks = new Semaphore(0);
        ticker.registerNewEntity(model(() -> {
            throw new IllegalStateException("This model is broken on purpose");
        }));
        ticker.registerNewEntity(model(ticks::release));

        ticker.dispatchWork();
        assertTickedOnce(ticks);
    }

    @Test
    void stoppingDoesNotWaitForeverForAModel() throws InterruptedException {
        CountDownLatch busy = new CountDownLatch(1), release = new CountDownLatch(1);
        ParallelModeledEntityTicker stopped = new ParallelModeledEntityTicker(1);
        stopped.registerNewEntity(model(() -> {
            busy.countDown();
            // Like a thread that waits for a monitor, it does not care about being interrupted
            while (release.getCount() > 0) Thread.onSpinWait();
        }));
        stopped.dispatchWork();
        assertTrue(busy.await(5, TimeUnit.SECONDS));
        long start = System.nanoTime();
        assertFalse(stopped.shutdown());
        assertTrue(System.nanoTime() - start < TimeUnit.SECONDS.toNanos(10));
        release.countDown();
    }

    @Test
    void stoppingTellsThatAllThreadsAreDone() {
        ParallelModeledEntityTicker stopped = new ParallelModeledEntityTicker(2);
        stopped.registerNewEntity(model(() -> { }));
        stopped.dispatchWork();
        assertTrue(stopped.shutdown());
    }
}
