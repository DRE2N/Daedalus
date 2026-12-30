package com.magmaguy.freeminecraftmodels.customentity.core;

import com.magmaguy.freeminecraftmodels.config.DefaultConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PassIntervalTest {

    @AfterEach
    void reset() {
        DefaultConfig.calmUpdateInterval = 1;
        DefaultConfig.distantUpdateInterval = 1;
    }

    @Test
    void everyTickByDefault() {
        assertEquals(1, Skeleton.passInterval(true, 5));
        assertEquals(1, Skeleton.passInterval(true, 90));
    }

    @Test
    void onlyCalmModelsWait() {
        DefaultConfig.calmUpdateInterval = 2;
        DefaultConfig.distantUpdateInterval = 4;
        assertEquals(2, Skeleton.passInterval(true, 5));
        assertEquals(4, Skeleton.passInterval(true, 90));
        assertEquals(1, Skeleton.passInterval(false, 5));
        assertEquals(1, Skeleton.passInterval(false, 90));
    }

    @Test
    void distantModelsAreNeverFasterThanCloseOnes() {
        DefaultConfig.calmUpdateInterval = 3;
        assertEquals(3, Skeleton.passInterval(true, 90));
    }
}
