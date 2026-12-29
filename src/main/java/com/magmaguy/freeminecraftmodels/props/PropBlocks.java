package com.magmaguy.freeminecraftmodels.props;

import org.bukkit.block.data.BlockData;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/** Things built out of displayed blocks that another plugin knows. They can be placed as props like the models. */
public interface PropBlocks {

    /** One displayed block, seen from the bottom middle of the whole thing. */
    record Part(BlockData block, Transformation place) {
    }

    record Shape(double width, double height, List<Part> parts) {
    }

    Collection<String> ids();

    @Nullable Shape get(String id);
}
