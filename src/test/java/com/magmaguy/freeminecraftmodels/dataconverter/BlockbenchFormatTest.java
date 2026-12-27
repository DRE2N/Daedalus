package com.magmaguy.freeminecraftmodels.dataconverter;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class BlockbenchFormatTest {

    private static Map<?, ?> animator(String version) {
        Map<?, ?> model = new Gson().fromJson("{\"meta\":{\"format_version\":\"" + version + "\"},\"animations\":[{\"animators\":{\"a\":{\"name\":\"arm\",\"type\":\"bone\"}}}]}", Map.class);
        BlockbenchFormat.normalize(model);
        Map<?, ?> animation = (Map<?, ?>) ((List<?>) model.get("animations")).getFirst();
        return (Map<?, ?>) ((Map<?, ?>) animation.get("animators")).get("a");
    }

    @Test
    void bonesWithoutKeyframesGetAnEmptyList() {
        assertEquals(List.of(), animator("5.0").get("keyframes"));
        assertFalse(animator("4.10").containsKey("keyframes"));
    }
}
