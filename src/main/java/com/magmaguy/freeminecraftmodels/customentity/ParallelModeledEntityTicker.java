package com.magmaguy.freeminecraftmodels.customentity;

import com.magmaguy.freeminecraftmodels.packets.PacketBatch;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/*
 * Models add a lot of entities, and we want to tick them in parallel.
 * We can do that as they are packet-based and don't have interactions with the world.
 *
 * Partitioning is necessary to avoid contention. This gets quite slow if we have thousands of entities,
 * so we only partition every 10 seconds.
 */
public class ParallelModeledEntityTicker {

    private static final long TICK_PERIOD_MS = 50;
    private static final long REBALANCE_PERIOD_SECONDS = 10;

    private final ScheduledExecutorService scheduler;
    private final ExecutorService workerPool;
    private final int numThreads;

    private ScheduledFuture<?> dispatcherTask;
    private ScheduledFuture<?> rebalanceTask;

    private final ConcurrentLinkedQueue<ModeledEntity> pendingAdditions = new ConcurrentLinkedQueue<>();
    private final List<List<ModeledEntity>> partitions = new ArrayList<>();
    /** Everything that is in a partition. A model must not be in two of them, or two threads tick it at once. */
    private final Set<ModeledEntity> assigned = new HashSet<>();
    /** The latest pass of every partition */
    private final Future<?>[] passes;
    private boolean rebalanceDue = false;
    private final AtomicBoolean failureReported = new AtomicBoolean(false);
    private final AtomicInteger nextPartitionIndex = new AtomicInteger(0);
    private final ReentrantLock rebalanceLock = new ReentrantLock();


    public ParallelModeledEntityTicker(int numThreads) {
        if (numThreads <= 0) throw new IllegalArgumentException("Number of threads must be positive.");
        this.numThreads = numThreads;
        this.passes = new Future<?>[numThreads];
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> new Thread(r, "Daedalus-Scheduler"));
        this.workerPool = Executors.newFixedThreadPool(numThreads, r -> new Thread(r, "Daedalus-Worker"));

        // Initialize empty partitions
        for (int i = 0; i < numThreads; i++) {
            partitions.add(new CopyOnWriteArrayList<>());
        }
    }

    public void registerNewEntity(ModeledEntity entity) {
        pendingAdditions.offer(entity);
    }

    public void start() {
        if (dispatcherTask != null && !dispatcherTask.isDone()) return;
        this.dispatcherTask = scheduler.scheduleAtFixedRate(this::dispatchWork, 0, TICK_PERIOD_MS, TimeUnit.MILLISECONDS);

        this.rebalanceTask = scheduler.scheduleAtFixedRate(this::requestRebalance, REBALANCE_PERIOD_SECONDS, REBALANCE_PERIOD_SECONDS, TimeUnit.SECONDS);
    }

    void requestRebalance() {
        rebalanceLock.lock();
        try {
            rebalanceDue = true;
        } finally {
            rebalanceLock.unlock();
        }
    }

    void dispatchWork() {
        rebalanceLock.lock();
        try {
            if (rebalanceDue) {
                // A model that moves while its old partition is still being ticked would be ticked twice at once
                for (int i = 0; i < numThreads; i++) if (isRunning(i)) return;
                rebalanceDue = false;
                rebalancePartitions();
            }
            processPendingAdditions();

            for (int i = 0; i < numThreads; i++) {
                final List<ModeledEntity> partition = partitions.get(i);
                // A slow pass skips ticks instead of being overtaken by the next one
                if (partition.isEmpty() || isRunning(i)) continue;
                passes[i] = workerPool.submit(() -> tick(partition));
            }
        } finally {
            rebalanceLock.unlock();
        }
    }

    private boolean isRunning(int partitionIndex) {
        return passes[partitionIndex] != null && !passes[partitionIndex].isDone();
    }

    /** Every player gets the changes of all models in here at once. */
    private void tick(List<ModeledEntity> partition) {
        try {
            PacketBatch.together(() -> partition.forEach(this::tick));
        } catch (Throwable t) {
            if (!failureReported.compareAndSet(false, true)) return;
            System.err.println("Error while sending the changes of models");
            t.printStackTrace();
        }
    }

    /** One broken model must not stop the ones after it. */
    private void tick(ModeledEntity entity) {
        try {
            entity.clockTick();
        } catch (Throwable t) {
            // It probably fails again in every tick, so only one is reported until the next rebalance
            if (!failureReported.compareAndSet(false, true)) return;
            System.err.println("Error while ticking model " + entity.getEntityID());
            t.printStackTrace();
        }
    }

    private void processPendingAdditions() {
        ModeledEntity entity;
        while ((entity = pendingAdditions.poll()) != null) {
            assign(entity);
        }
    }

    private void assign(ModeledEntity entity) {
        // A new model is loaded and pending at the same time, so a rebalance can find it before its turn comes
        if (!assigned.add(entity)) return;
        int partitionIndex = nextPartitionIndex.getAndIncrement() % numThreads;
        partitions.get(partitionIndex).add(entity);
    }

    private void rebalancePartitions() {
        rebalanceLock.lock();
        try {
            Set<ModeledEntity> allEntities = ModeledEntity.getLoadedModeledEntities();

            for (List<ModeledEntity> partition : partitions) {
                partition.clear();
            }
            assigned.clear();
            nextPartitionIndex.set(0);
            failureReported.set(false);

            for (ModeledEntity entity : allEntities) {
                assign(entity);
            }
        } catch (Exception e) {
            System.err.println("Error during modeled entity rebalance");
            e.printStackTrace();
        } finally {
            rebalanceLock.unlock();
        }
    }

    /**
     * Takes no longer than a few seconds.
     *
     * @return whether all threads have stopped
     */
    public boolean shutdown() {
        if (dispatcherTask != null) dispatcherTask.cancel(false);
        if (rebalanceTask != null) rebalanceTask.cancel(false);

        // Standard graceful shutdown logic
        scheduler.shutdown();
        workerPool.shutdown();
        try {
            if (!workerPool.awaitTermination(2, TimeUnit.SECONDS)) {
                workerPool.shutdownNow();
                workerPool.awaitTermination(1, TimeUnit.SECONDS);
            }
            if (!scheduler.awaitTermination(1, TimeUnit.SECONDS)) scheduler.shutdownNow();
        } catch (InterruptedException e) {
            workerPool.shutdownNow();
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        return workerPool.isTerminated();
    }

    public int getPendingCount() {
        return pendingAdditions.size();
    }

    public int getPartitionCount() {
        return partitions.size();
    }

    public int getAveragePartitionSize() {
        return partitions.stream().mapToInt(List::size).sum() / partitions.size();
    }

}