package com.magmaguy.freeminecraftmodels.dataconverter;

import com.google.gson.Gson;
import com.magmaguy.freeminecraftmodels.Daedalus;
import com.magmaguy.freeminecraftmodels.MetadataHandler;
import com.magmaguy.freeminecraftmodels.utils.StringToResourcePackFilename;
import org.apache.commons.io.FileUtils;
import org.bukkit.Bukkit;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FileModelConverter {

    private static final HashMap<String, FileModelConverter> convertedFileModels = new HashMap<>();
    private static final HashMap<String, Integer> imageSize = new HashMap<>();
    private final HashMap<String, Object> values = new HashMap<>();
    private final HashMap<String, Object> outliner = new HashMap<>();
    //Store the texture with the identifier and the name of the texture file
    private final HashMap<Integer, String> textures = new HashMap<>();
    private String modelName;
    private SkeletonBlueprint skeletonBlueprint;
    private AnimationsBlueprint animationsBlueprint = null;
    private String ID;
    private boolean blockFormat;

    /**
     * In this instance, the file is the raw bbmodel file which is actually in a JSON format
     *
     * @param file bbmodel file to parse
     */
    public FileModelConverter(File file) {
        if (file.getName().contains(".bbmodel")) modelName = file.getName().replace(".bbmodel", "");
        else if (file.getName().contains(".fmmodel")) modelName = file.getName().replace(".fmmodel", "");
        else {
            Bukkit.getLogger().warning("File " + file.getName() + " should not be in the models folder!");
            return;
        }

        modelName = StringToResourcePackFilename.convert(modelName);

        Gson gson = new Gson();

        Reader reader;
        // create a reader
        try {
            reader = Files.newBufferedReader(Paths.get(file.getPath()));
        } catch (Exception ex) {
            Daedalus.log("Failed to read file " + file.getAbsolutePath());
            return;
        }

        // convert JSON file to map
        Map<?, ?> map = gson.fromJson(reader, Map.class);
        BlockbenchFormat.normalize(map);

        /* Just for debugging, this is very spammy
        // print map entries
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            System.out.println(entry.getKey() + "=" + entry.getValue());
        }
         */

        // close reader
        try {
            reader.close();
        } catch (Exception exception) {
            Daedalus.log("Failed to close reader for file!");
            return;
        }

        List<ParsedTexture> parsedTextures = parseTextures(map);

        //This parses the blocks
        List<Map> elementValues = (ArrayList<Map>) map.get("elements");
        for (Map element : elementValues) {
            values.put((String) element.get("uuid"), element);
        }

        //This creates the bones and skeleton
        List outlinerValues = (ArrayList) map.get("outliner");
        for (int i = 0; i < outlinerValues.size(); i++) {
            if (!(outlinerValues.get(i) instanceof Map<?, ?> element)) {
                //Bukkit.getLogger().warning("WTF format for model name " + modelName + ": " + outlinerValues.get(i));
                //I don't really know why Blockbench does this
                continue;
            } else {
                outliner.put((String) element.get("uuid"), element);
            }
        }

        ID = modelName;
        blockFormat = map.get("meta") instanceof Map<?, ?> meta && "java_block".equals(meta.get("model_format"));
        skeletonBlueprint = new SkeletonBlueprint(parsedTextures, outlinerValues, values, generateFileTextures(parsedTextures), modelName, null);//todo: pass path

        List animationList = (ArrayList) map.get("animations");
        if (animationList != null)
            animationsBlueprint = new AnimationsBlueprint(animationList, modelName, skeletonBlueprint);
        convertedFileModels.put(modelName, this);//todo: id needs to be more unique, add folder directory into it
    }

    public static void shutdown() {
        convertedFileModels.clear();
    }

    private List<ParsedTexture> parseTextures(Map<?, ?> map) {
        List<ParsedTexture> parsedTextures = new ArrayList<>();
        //This parses the textures, extracts them to the correct directory and stores their values for the bone texture references
        List<Map<?, ?>> texturesValues = (ArrayList<Map<?, ?>>) map.get("textures");
        for (int i = 0; i < texturesValues.size(); i++) {
            ParsedTexture parsedTexture = new ParsedTexture(texturesValues.get(i), modelName, i);
            if (parsedTexture.isValid()) parsedTextures.add(parsedTexture);
        }
        return parsedTextures;
    }

    private Map<String, Map<String, Object>> generateFileTextures(List<ParsedTexture> parsedTextures) {
        Map<String, Map<String, Object>> texturesMap = new HashMap<>();
        Map<String, Object> textureContents = new HashMap<>();
        for (ParsedTexture parsedTexture : parsedTextures) {
            textureContents.put("" + parsedTexture.getId(), "erethon:item/" + modelName + "/" + parsedTexture.getFilename().replace(".png", ""));
        }
        texturesMap.put("textures", textureContents);
        return texturesMap;
    }

    public static FileModelConverter getFileModelConverter(String modelName) {
        return convertedFileModels.get(modelName);
    }

    public static HashMap<String, FileModelConverter> getConvertedFileModels() {
        return convertedFileModels;
    }

    public String getModelName() {
        return modelName;
    }

    public SkeletonBlueprint getSkeletonBlueprint() {
        return skeletonBlueprint;
    }

    public AnimationsBlueprint getAnimationsBlueprint() {
        return animationsBlueprint;
    }

    /** Whether this is a "Java Block/Item" model, where the middle of the block is at 8, 8 instead of 0, 0. */
    public boolean isBlockFormat() {
        return blockFormat;
    }

    public String getID() {
        return ID;
    }
}
