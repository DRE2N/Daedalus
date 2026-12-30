package com.magmaguy.freeminecraftmodels.customentity;

public class ModeledEntitiesClock {

    /** A model takes about 0.01 to 0.04 ms, so one thread has time for more than a thousand. Every thread sends its own packet to each player. */
    public static final int THREAD_COUNT = Math.clamp(Runtime.getRuntime().availableProcessors() / 4, 1, 4);

    public static ParallelModeledEntityTicker ticker = null;

    private static volatile boolean stuck = false;

    private ModeledEntitiesClock() {
    }

    public static void start() {
        if (ticker != null) {
            return;
        }
        System.out.println("Starting Daedalus with " + THREAD_COUNT + " worker threads.");
        stuck = false;
        ticker = new ParallelModeledEntityTicker(THREAD_COUNT);

        for (ModeledEntity entity : ModeledEntity.getLoadedModeledEntities()) {
            ticker.registerNewEntity(entity);
        }

        ticker.start();
    }

    public static void register(ModeledEntity entity) {
        if (ticker != null) {
            ticker.registerNewEntity(entity);
        } else {
            System.err.println("Warning: ModeledEntity registered before clock has started.");
        }
    }

    public static void shutdown() {
        if (ticker != null) {
            System.out.println("Shutting down Daedalus ticking...");
            stuck = !ticker.shutdown();
            ticker = null;
            if (stuck) System.err.println("The threads of Daedalus did not stop. The displays of all models are left to the clients.");
        }
    }

    /** Whether a thread is still busy with a model although the clock was shut down. It may never let go of it. */
    public static boolean isStuck() {
        return stuck;
    }
}