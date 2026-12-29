package com.magmaguy.freeminecraftmodels.dataconverter;

import com.magmaguy.freeminecraftmodels.Daedalus;
import com.magmaguy.freeminecraftmodels.utils.MathToolkit;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Vector;

public class CubeBlueprint {
    private final Map<String, Object> cubeJSON;
    private Vector3f to;
    private Vector3f from;
    private boolean validatedData = false;
    private Vector3f boneOffset = new Vector3f();

    public CubeBlueprint(List<ParsedTexture> parsedTextures, Map<String, Object> cubeJSON, String modelName) {
        this.cubeJSON = cubeJSON;
        //Meshes, locators and the like, which Minecraft has no equivalent for
        if (cubeJSON.get("type") instanceof String type && !type.equals("cube")) return;
        if (!(cubeJSON.get("faces") instanceof Map<?, ?> faces)) return;
        //Minecraft refuses the entire model over a single face without a texture. Blockbench does not show such faces.
        faces.values().removeIf(face -> !(face instanceof Map<?, ?> data) || !(data.get("texture") instanceof Number));
        if (faces.isEmpty()) return;
        //Sanitize data from ModelEngine which is not used by Minecraft resource packs
        cubeJSON.remove("rescale");
        cubeJSON.remove("locked");
        cubeJSON.remove("type");
        cubeJSON.remove("uuid");
        cubeJSON.remove("color");
        cubeJSON.remove("autouv");
        cubeJSON.remove("name");
        cubeJSON.remove("box_uv");
        cubeJSON.remove("render_order");
        cubeJSON.remove("allow_mirror_modeling");
        cubeJSON.remove("erethon_paint");
        //Minecraft only takes whole numbers from 0 to 15, and refuses the entire model otherwise
        int glow = cubeJSON.remove("light_emission") instanceof Number number ? Math.clamp(number.intValue(), 0, 15) : 0;
        if (glow > 0) cubeJSON.put("light_emission", glow);
        //process face textures
        processFace(parsedTextures, (Map<String, Object>) cubeJSON.get("faces"), "north", modelName);
        processFace(parsedTextures, (Map<String, Object>) cubeJSON.get("faces"), "east", modelName);
        processFace(parsedTextures, (Map<String, Object>) cubeJSON.get("faces"), "south", modelName);
        processFace(parsedTextures, (Map<String, Object>) cubeJSON.get("faces"), "west", modelName);
        processFace(parsedTextures, (Map<String, Object>) cubeJSON.get("faces"), "up", modelName);
        processFace(parsedTextures, (Map<String, Object>) cubeJSON.get("faces"), "down", modelName);

        //The model is scaled up 4x to reach the maximum theoretical size for large models, thus needs to be scaled correctly here
        //Note that how much it is scaled relies on the scaling of the head slot, it's somewhat arbitrary and just
        //works out that this is the right amount to get the right final size.
        ArrayList<Double> fromList = (ArrayList<Double>) cubeJSON.get("from");
        if (fromList == null) return;
        from = new Vector3f(
                MathToolkit.roundFourDecimalPlaces(fromList.get(0).floatValue() * BoneBlueprint.ARMOR_STAND_HEAD_SIZE_MULTIPLIER),
                MathToolkit.roundFourDecimalPlaces(fromList.get(1).floatValue() * BoneBlueprint.ARMOR_STAND_HEAD_SIZE_MULTIPLIER),
                MathToolkit.roundFourDecimalPlaces(fromList.get(2).floatValue() * BoneBlueprint.ARMOR_STAND_HEAD_SIZE_MULTIPLIER));
        ArrayList<Double> toList = (ArrayList<Double>) cubeJSON.get("to");
        if (toList == null) {
            Daedalus.log("Cube " + cubeJSON.get("name") + " in model " + modelName + " does not have a 'to' property. This cube will not be processed correctly.");
            return;
        }
        to = new Vector3f(
                MathToolkit.roundFourDecimalPlaces(toList.get(0).floatValue() * BoneBlueprint.ARMOR_STAND_HEAD_SIZE_MULTIPLIER),
                MathToolkit.roundFourDecimalPlaces(toList.get(1).floatValue() * BoneBlueprint.ARMOR_STAND_HEAD_SIZE_MULTIPLIER),
                MathToolkit.roundFourDecimalPlaces(toList.get(2).floatValue() * BoneBlueprint.ARMOR_STAND_HEAD_SIZE_MULTIPLIER));
        validatedData = true;
    }

    private void processFace(List<ParsedTexture> parsedTextures, Map<String, Object> map, String faceName, String modelName) {
        setTextureData(parsedTextures, (Map<String, Object>) map.get(faceName), modelName);
    }

    private void setTextureData(List<ParsedTexture> parsedTextures, Map<String, Object> map, String modelName) {
        if (map == null) return;

        Double textureDouble = (Double) map.get("texture");
        int textureValue = (int) Math.round(textureDouble);
        map.put("texture", "#" + textureValue);
        map.put("tintindex", 0);
        if (map.get("rotation") == null)
            map.put("rotation", 0);
        else
            map.put("rotation", ((Double) map.get("rotation")).floatValue());
        ArrayList<Double> originalUV = (ArrayList<Double>) map.get("uv");
        //For some reason Minecraft really wants images to be 16x16 so here we scale the UV to fit that
        double uMultiplier = 16 / parsedTextures.get(textureValue).getTextureWidth();
        double vMultiplier = 16 / parsedTextures.get(textureValue).getTextureHeight();
        map.put("uv", List.of(
                MathToolkit.roundFourDecimalPlaces(originalUV.get(0) * uMultiplier),
                MathToolkit.roundFourDecimalPlaces(originalUV.get(1) * vMultiplier),
                MathToolkit.roundFourDecimalPlaces(originalUV.get(2) * uMultiplier),
                MathToolkit.roundFourDecimalPlaces(originalUV.get(3) * vMultiplier)));
    }

    public void shiftPosition() {
        from.sub(boneOffset);
        to.sub(boneOffset);
        cubeJSON.put("from", List.of(from.get(0), from.get(1), from.get(2)));
        cubeJSON.put("to", List.of(to.get(0), to.get(1), to.get(2)));
    }

    public void shiftRotation() {
        if (cubeJSON.get("origin") == null) {
            Daedalus.log("Cube in model " + cubeJSON.get("model") + " does not have an 'origin' property. Cannot shift rotation.");
            return;
        }
        Map<String, Object> newRotationData = new HashMap<>();

        double scaleFactor = 0.4;

        //Adjust the origin
        double xOrigin, yOrigin, zOrigin;
        List<Double> originData = (ArrayList<Double>) cubeJSON.get("origin");
        xOrigin = originData.get(0) * scaleFactor - boneOffset.get(0);
        yOrigin = originData.get(1) * scaleFactor - boneOffset.get(1);
        zOrigin = originData.get(2) * scaleFactor - boneOffset.get(2);

        List<Double> rotations = cubeJSON.get("rotation") instanceof List<?> list ? (List<Double>) list : List.of(0D, 0D, 0D);
        int turnedAxes = 0;
        int axis = 0;
        for (int i = 0; i < 3; i++) {
            if (rotations.get(i) == 0) continue;
            turnedAxes++;
            axis = i;
        }
        double angle = MathToolkit.roundFourDecimalPlaces(rotations.get(axis));
        if (turnedAxes > 1 || Math.abs(angle) > 45) {
            //Minecraft applies the axes in the same order as Blockbench
            newRotationData.put("x", rotations.get(0));
            newRotationData.put("y", rotations.get(1));
            newRotationData.put("z", rotations.get(2));
        } else {
            newRotationData.put("angle", angle);
            newRotationData.put("axis", List.of("x", "y", "z").get(axis));
        }
        newRotationData.put("origin", List.of(xOrigin, yOrigin, zOrigin));

        cubeJSON.put("rotation", newRotationData);
        cubeJSON.remove("origin");
    }

    public Vector3f getFrom() {
        return from;
    }

    public Vector3f getTo() {
        return to;
    }

    public Vector3f getBoneOffset() {
        return boneOffset;
    }

    public void setBoneOffset(Vector3f boneOffset) {
        this.boneOffset = boneOffset;
    }

    public Object getCubeJSON() {
        if (!validatedData) {
            Daedalus.log("Cube in model " + cubeJSON.get("model") + " does not have valid 'from' and 'to' properties. It will not be processed correctly.");
        }
        return cubeJSON;
    }

    public boolean isValidatedData() {
        return validatedData;
    }


    public String getCubeName() {
        return (String) cubeJSON.get("name");
    }
}

