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

## Good to know

- Cubes without a material are never touched, so existing textures are safe. "Paint it by hand from now on" takes a cube out again.
- **Bone Purpose** says which bones are feet, cloth, hair or tails. New creatures have that already. In older models, a foot needs two leg bones above it.
- `idle`, `walk`, `attack`, `spawn` and `death` play by themselves. Skills start all others by name.
- `h_` before a bone's name makes it turn to where the creature looks.
- Everybody who works on a model needs the plugin. Saving without it forgets the materials, though the picture stays.

## For developers

Scripts can use the tools as `ErethonTools` in the console.
