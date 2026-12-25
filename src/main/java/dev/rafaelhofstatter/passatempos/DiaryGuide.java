package dev.rafaelhofstatter.passatempos;

import java.util.Collection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.fml.ModList;

final class DiaryGuide {
    // GuideME is optional. Keep its screen types out of the client class signature.
    static boolean open(Screen album, Item item) {
        if (!ModList.get().isLoaded("guideme")) return false;
        var page = Identifier.fromNamespaceAndPath(PassatemposKt.MOD_ID,
            BuiltInRegistries.ITEM.getKey(item).getPath()+".md");
        try {
            var guides = (Collection<?>) Class.forName("guideme.Guides").getMethod("getAll").invoke(null);
            var guide = Class.forName("guideme.Guide");
            var anchor = Class.forName("guideme.PageAnchor");
            var screen = Class.forName("guideme.internal.screen.GuideScreen");
            for (Object book : guides) {
                if (!(boolean)guide.getMethod("pageExists", Identifier.class).invoke(book, page)) continue;
                Object target = anchor.getMethod("page", Identifier.class).invoke(null, page);
                var reader = (Screen)screen.getMethod("openNew", guide, anchor).invoke(null, book, target);
                screen.getMethod("setReturnToOnClose", Screen.class).invoke(reader, album);
                Minecraft.getInstance().setScreen(reader);
                return true;
            }
        } catch (ReflectiveOperationException | LinkageError error) {
            com.mojang.logging.LogUtils.getLogger().warn("GuideME could not open {}", page, error);
        }
        return false;
    }
}
