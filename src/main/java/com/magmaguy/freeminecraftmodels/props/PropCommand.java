package com.magmaguy.freeminecraftmodels.props;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Everything about props that needs a name or happens rarely. The rest is in the {@link PropEditor}. */
public final class PropCommand implements TabExecutor {

    private static final List<String> ACTIONS = List.of("place", "edit", "copy", "remove", "animate", "reset", "cancel");
    private final PropEditor editor;

    public PropCommand(PropEditor editor) {
        this.editor = editor;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Props can only be placed in the game.");
            return true;
        }
        switch (args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT)) {
            case "place" -> place(player, args);
            case "edit" -> withProp(player, prop -> editor.edit(player, prop));
            case "copy" -> withProp(player, prop -> editor.copy(player, prop));
            case "remove" -> withProp(player, prop -> {
                editor.forget(prop);
                prop.display.remove();
                tell(player, "Removed " + prop.model + ".", NamedTextColor.GREEN);
            });
            case "animate" -> withProp(player, prop -> animate(player, prop, args));
            case "reset" -> withProp(player, prop -> {
                prop.rotation.identity();
                prop.scale = 1;
                prop.update();
            });
            case "cancel" -> {
                if (!editor.cancel(player)) tell(player, "You are not editing a prop.", NamedTextColor.RED);
            }
            default -> help(player);
        }
        return true;
    }

    private void place(Player player, String[] args) {
        String id = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        if (Props.blocks(id) != null) {
            if (args.length > 2) tell(player, id + " is built of blocks and has no animations.", NamedTextColor.RED);
            else editor.place(player, id);
            return;
        }
        PropModel model = PropModel.get(id);
        if (model == null) {
            tell(player, args.length < 2 ? "Usage: /prop place <name> [animation]" : "There is no prop named " + args[1] + ".", NamedTextColor.RED);
            return;
        }
        String animation = args.length > 2 ? name(args, 2) : null;
        if (animation != null && !model.animations().contains(animation)) {
            unknownAnimation(player, model, animation);
            return;
        }
        editor.place(player, model, animation);
    }

    private void animate(Player player, Prop prop, String[] args) {
        PropModel model = prop.blocks ? null : PropModel.get(prop.model);
        if (model == null || model.animations().isEmpty()) {
            tell(player, prop.model + " has no animations.", NamedTextColor.RED);
            return;
        }
        String animation = args.length > 1 ? name(args, 1) : model.usualAnimation();
        if (args.length == 2 && args[1].equalsIgnoreCase("off")) animation = null;
        else if (!model.animations().contains(animation)) {
            unknownAnimation(player, model, animation);
            return;
        }
        prop.animate(animation);
        tell(player, animation == null ? prop.model + " stands still now." : prop.model + " plays \"" + animation + "\" now.", NamedTextColor.GREEN);
    }

    private static void unknownAnimation(Player player, PropModel model, String animation) {
        tell(player, model.id() + " has no animation \"" + animation + "\". It has: "
                + (model.animations().isEmpty() ? "none" : String.join(", ", model.animations())), NamedTextColor.RED);
    }

    /** Blockbench allows spaces in the names of animations. */
    private static String name(String[] args, int from) {
        return String.join(" ", List.of(args).subList(from, args.length));
    }

    private void withProp(Player player, java.util.function.Consumer<Prop> action) {
        Prop prop = editor.edited(player);
        if (prop == null) prop = Prop.find(player);
        if (prop == null) tell(player, "Look at a prop first.", NamedTextColor.RED);
        else if (editor.isEditedByOther(player, prop)) tell(player, "Somebody else is editing this prop.", NamedTextColor.RED);
        else action.accept(prop);
    }

    private static void help(Player player) {
        player.sendMessage(Component.text("Props", NamedTextColor.GOLD));
        line(player, "place <name> [animation]", "put a new prop where you look");
        line(player, "edit", "move, rotate or scale the prop you look at");
        line(player, "copy", "place the same prop again");
        line(player, "remove", "delete the prop you look at");
        line(player, "animate [animation|off]", "play an animation of the model");
        line(player, "reset", "back to normal size and rotation");
        line(player, "cancel", "stop editing and undo it");
    }

    private static void line(Player player, String usage, String description) {
        player.sendMessage(Component.text("/prop " + usage, NamedTextColor.YELLOW).append(Component.text("  " + description, NamedTextColor.GRAY)));
    }

    static void tell(Player player, String text, NamedTextColor color) {
        player.sendMessage(Component.text(text, color));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) return matching(ACTIONS, args[0]);
        if (args.length == 2 && args[0].equalsIgnoreCase("place")) return matching(Props.ids(), args[1]);
        if (args.length == 3 && args[0].equalsIgnoreCase("place")) {
            String id = args[1].toLowerCase(Locale.ROOT);
            PropModel model = Props.blocks(id) != null ? null : PropModel.get(id);
            return model == null ? List.of() : matching(model.animations(), args[2]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("animate") && sender instanceof Player player) {
            Prop prop = editor.edited(player) != null ? editor.edited(player) : Prop.find(player);
            PropModel model = prop == null || prop.blocks ? null : PropModel.get(prop.model);
            if (model == null) return List.of();
            List<String> options = new java.util.ArrayList<>(model.animations());
            options.add("off");
            return matching(options, args[1]);
        }
        return List.of();
    }

    /** Also finds "stone_bench" for "bench". */
    private static List<String> matching(Collection<String> options, String typed) {
        String search = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).contains(search)).toList();
    }
}
