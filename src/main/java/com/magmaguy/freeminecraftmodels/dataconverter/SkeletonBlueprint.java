package com.magmaguy.freeminecraftmodels.dataconverter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SkeletonBlueprint {
    //In BlockBench models are referred to by name for animations, and names are unique
    private final HashMap<String, BoneBlueprint> boneMap = new HashMap<>();
    private final List<BoneBlueprint> mainModel = new ArrayList<>();
    private String modelName = "Default Name";
    private HitboxBlueprint hitbox;
    private BoneBlueprint looseCubes;

    public SkeletonBlueprint(List<ParsedTexture> parsedTextures,
                             List outlinerJSON,
                             HashMap<String, Object> values,
                             Map<String, Map<String, Object>> textureReferences,
                             String modelName,
                             String pathName) {
        this.modelName = modelName;

        //Create a root bone for everything
        BoneBlueprint rootBone = new BoneBlueprint(modelName, null, this);
        List<BoneBlueprint> rootChildren = new ArrayList<>();

        List<String> loose = new ArrayList<>();
        for (int i = 0; i < outlinerJSON.size(); i++) {
            if (outlinerJSON.get(i) instanceof String cube && values.containsKey(cube)) loose.add(cube);
            if (!(outlinerJSON.get(i) instanceof Map<?, ?>)) continue;
            Map<String, Object> bone = (Map<String, Object>) outlinerJSON.get(i);
            String boneName = (String) bone.get("name");
            if (boneName == null) continue; // Skip bones without a name
            if (boneName.equalsIgnoreCase("hitbox"))
                hitbox = new HitboxBlueprint(bone, values, modelName, null);
            else {
                BoneBlueprint boneBlueprint = new BoneBlueprint(parsedTextures, bone, values, textureReferences, modelName, rootBone, this);
                rootChildren.add(boneBlueprint);
                if (boneBlueprint.getMetaBone() != null)
                    rootChildren.add(boneBlueprint.getMetaBone());
            }
        }

        if (!loose.isEmpty()) {
            Map<String, Object> bone = new HashMap<>(Map.of("name", "daedalus_loose_cubes", "origin", List.of(0D, 0D, 0D), "children", new ArrayList<>(loose)));
            looseCubes = new BoneBlueprint(parsedTextures, bone, values, textureReferences, modelName, rootBone, this);
        }

        rootBone.setBoneBlueprintChildren(rootChildren);
        mainModel.add(rootBone);
    }

    public HashMap<String, BoneBlueprint> getBoneMap() {
        return boneMap;
    }

    public List<BoneBlueprint> getMainModel() {
        return mainModel;
    }

    /** The cubes outside of any bone, or null. Animated models leave them out, props show them. */
    public BoneBlueprint getLooseCubes() {
        return looseCubes;
    }

    public String getModelName() {
        return modelName;
    }

    public HitboxBlueprint getHitbox() {
        return hitbox;
    }
}
