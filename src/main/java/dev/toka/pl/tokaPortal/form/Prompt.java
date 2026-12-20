package dev.toka.pl.tokaPortal.form;

import cn.nukkit.Player;
import cn.nukkit.form.element.ElementInput;
import cn.nukkit.form.element.ElementLabel;
import cn.nukkit.form.response.FormResponseCustom;
import cn.nukkit.form.window.FormWindowCustom;

import java.util.function.BiConsumer;

/** A window that shows a line of text and asks for one line, with an optional return action. */
public final class Prompt {
    private Prompt() {
    }

    public static void show(Player player, String title, String label, String input, String placeholder, BiConsumer<Player, String> action) {
        show(player, title, label, input, placeholder, action, p -> {});
    }

    public static void show(Player player, String title, String label, String input, String placeholder, BiConsumer<Player, String> action, java.util.function.Consumer<Player> cancel) {
        FormWindowCustom window = new FormWindowCustom(title);
        window.addElement(new ElementLabel(label));
        window.addElement(new ElementInput(input, placeholder));
        Registry.show(player, window, (p, event) -> {
            if (event.wasClosed()) { cancel.accept(p); return; }
            if (!event.wasClosed() && event.getResponse() instanceof FormResponseCustom response) action.accept(p, response.getInputResponse(1));
        });
    }
}
