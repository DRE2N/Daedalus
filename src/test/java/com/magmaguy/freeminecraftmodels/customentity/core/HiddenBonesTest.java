package com.magmaguy.freeminecraftmodels.customentity.core;

import com.magmaguy.freeminecraftmodels.MetadataHandler;
import com.magmaguy.freeminecraftmodels.dataconverter.SkeletonBlueprint;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HiddenBonesTest {

    /** Bones need the name of a plugin for their keys. */
    @BeforeAll
    static void namePlugin() {
        MetadataHandler.PLUGIN = (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[]{Plugin.class},
                (self, method, args) -> method.getReturnType() == String.class ? "daedalus" : null);
    }

    @AfterAll
    static void forgetPlugin() {
        MetadataHandler.PLUGIN = null;
    }

    private static Map<String, Object> bone(String name, Object... children) {
        return Map.of("name", name, "origin", List.of(0D, 0D, 0D), "children", new ArrayList<>(List.of(children)));
    }

    private final Skeleton skeleton = new Skeleton(new SkeletonBlueprint(List.of(),
            List.of(bone("body", bone("chain", bone("medal")), bone("chain_link")), bone("shard_1"), bone("shard_2")),
            new HashMap<>(), Map.of(), "test", ""), null);

    private Set<String> hidden() {
        return skeleton.getBones().stream().filter(Bone::isHidden).map(bone -> bone.getBoneBlueprint().getOriginalBoneName()).collect(Collectors.toSet());
    }

    @Test
    void whateverHangsOnAHiddenBoneIsHiddenToo() {
        assertEquals(Set.of(), hidden());
        skeleton.setBonesHidden("chain"::equals, true);
        assertEquals(Set.of("chain", "medal"), hidden());
        skeleton.setBonesHidden("medal"::equals, false);
        assertEquals(Set.of("chain", "medal"), hidden());
        skeleton.setBonesHidden("chain"::equals, false);
        assertEquals(Set.of(), hidden());
    }

    @Test
    void aPartHiddenOnItsOwnStaysHidden() {
        skeleton.setBonesHidden("medal"::equals, true);
        skeleton.setBonesHidden("chain"::equals, true);
        skeleton.setBonesHidden("chain"::equals, false);
        assertEquals(Set.of("medal"), hidden());
    }

    @Test
    void bonesCanBeChosenByTheBeginningOfTheirName() {
        skeleton.setBonesHidden(name -> name.startsWith("shard_"), true);
        assertEquals(Set.of("shard_1", "shard_2"), hidden());
    }
}
