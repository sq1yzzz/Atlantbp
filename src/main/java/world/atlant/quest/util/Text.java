package world.atlant.quest.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import java.util.Arrays;

public final class Text {
    public static Component c(String s, TagResolver... r) {
        return MiniMessage.miniMessage().deserialize(s == null ? "" : s, r).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
    public static ItemStack item(Material m, String name, boolean glint, String... lore) {
        ItemStack i = new ItemStack(m != null && m.isItem() && !m.isAir() ? m : Material.PAPER);
        i.editMeta(x -> {
            x.displayName(c(name));
            x.lore(Arrays.stream(lore).map(l -> c(l)).toList());
            x.addItemFlags(ItemFlag.values());
            if (glint) x.setEnchantmentGlintOverride(true);
        });
        return i;
    }
    public static String bar(double ratio, int len) {
        int n = (int) Math.round(Math.max(0, Math.min(1, ratio)) * len);
        return (n > 0 ? "<gradient:#00E5FF:#7B2FF7>" + "■".repeat(n) + "</gradient>" : "") + "<dark_gray>" + "■".repeat(len - n);
    }
    public static String time(long ms) {
        long s = Math.max(0, ms / 1000);
        return "%dд %02dч %02dм %02dс".formatted(s / 86400, s / 3600 % 24, s / 60 % 60, s % 60);
    }
}
