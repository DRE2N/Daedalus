# Erethon Tools for Blockbench

You decide how a creature looks and moves. The plugin paints, builds skeletons, makes cloth swing and finds what would break in the game.

**Install:** in Blockbench 5, File > Plugins, "Load Plugin from File", and choose `erethon_tools.js`. Everything is in the menu **Erethon** and the panel **Materials**.

## A creature from start to end

1. **New Creature**: two or four legs, height, proportions, build, weapon, cape. It comes with bones, materials, a hitbox, idle and walk.
2. Shape it. Add cubes anywhere, and **Put Loose Cubes into Bones** sorts them in. **Resize** changes the height, width and legs of a finished model.
3. Select cubes and click a **material**. Shadows, folds, wear and edges are painted for you. Own colour, brightness, trim and torn edges are below.
4. Paint faces and other details by hand on the layer **Details**. It stays when materials change, cubes grow or the detail level changes. Do not paint on the layer Materials, which is painted anew.
5. **Paint Everything Again** after moving cubes, so that the shadows fit.
6. Draw a cape, braid or tail as one cube, then **Make It Swing**.
7. **Add Animation** writes a draft: idle, walk, swing, stab, slam, bite, stagger, death. Change its key poses, then **Finish Animation** keeps the feet on the ground and lets cloth, hair and tails follow. Repeat that as often as you like. It replaces the keys of legs and swinging parts, so animate those by hand only afterwards.
8. **Check for the Game** lists problems and repairs most of them.

## Light and shadows

They are painted into the materials, with the sliders at the bottom of the panel **Materials**. They count for the whole model.

- **Shadows in corners**: how dark it gets where cubes meet. 100 is normal.
- **Light**: brightens the side it comes from, darkens the other, and throws shadows, such as that of a hat on a face. 40 to 60 suits most creatures.
- **Darker at the feet**: draws the eye to the head.

Painted shadows stay where they are when the creature moves, so keep the light soft on models that move a lot. Weapons throw none, and glowing materials stay bright. Cubes without a material are not shaded.

## Library

The panel **Library** comes with generated textures and keeps what you made yourself. Click an entry to use it, right-click it for more.

- **Texture**: bricks, planks, scales, chainmail, runes and more. It lies over the material and takes its colours, so any texture goes with any material. A **second material** fills joints, stripes, studs or cracks. Size, depth and other variants are in the panel **Materials**. **Use with its material** takes the material it was made for too. **New Texture** makes your own.
- **Part**: select bones or cubes, then **Save Selection as Part**. It keeps materials, painted details and swinging bones. It goes to the selected bone, or to the bone it came from, in the size of the creature. **Other side** mirrors it, for the second pauldron or wing.
- **Animation**: hold the mouse over it to see it move. It fits other creatures whose bones have the same names. It asks about other names, and the feet reach the ground on longer or shorter legs.
- **Pose**: the pose at the playhead, put into any animation at the playhead.
- **Creature**: a whole model, which also appears in **New Creature**.
- **Material**: **New material** starts from the selected cube. Own materials travel with the model, so others see them too. After changing one, open models offer an update.

What you save stays in Blockbench on this computer. **Export All** makes a file for others or as a backup, and **Import** reads it. The included textures cannot be changed, but copied.

## Good to know

- Materials of the group **Light** glow in the dark in the game. The glow belongs to the whole cube and comes from its main material, not from the second one. It needs a Daedalus that knows about it. Save older models once more with this plugin. "Paint it by hand from now on" ends the glow of a cube.
- Cubes without a material are never touched, so existing textures are safe. "Paint it by hand from now on" takes a cube out again.
- **Bone Purpose** says which bones are feet, cloth, hair or tails. New creatures have that already. In older models, a foot needs two leg bones above it.
- `idle`, `walk`, `attack`, `spawn` and `death` play by themselves. Skills start all others by name.
- `h_` before a bone's name makes it turn to where the creature looks.
- Everybody who works on a model needs the plugin. Saving without it forgets the materials, though the picture stays.

## For developers

Materials are in `../modelkit/materials.json`, which the Python kit uses too. Run `python materials.py` after changing them. The included textures are in `TEXTURES`, and how they are drawn in `GENERATORS`. Scripts can use the tools as `ErethonTools` in the console.
