package com.furglitch.vendingblock.config;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import com.furglitch.vendingblock.VendingBlock;

import me.shedaniel.autoconfig.ConfigData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;

@Config(name = VendingBlock.MOD_ID + "-server")
public class ConfigServer implements ConfigData {

    @ConfigEntry.Category("server")
    @ConfigEntry.Gui.PrefixText()
    @ConfigEntry.Gui.TransitiveObject
    public Admin admin = new Admin();
    public static class Admin {

        public enum BreakLevel {
            ALL("text.autoconfig.vendingblock.option.admin.breakLevel.all", 0),
            BLOCK_OWNER("text.autoconfig.vendingblock.option.admin.breakLevel.blockOwner", -1),
            MODERATOR("text.autoconfig.vendingblock.option.admin.breakLevel.moderator", 1),
            GAMEMASTER("text.autoconfig.vendingblock.option.admin.breakLevel.gamemaster", 2),
            ADMIN("text.autoconfig.vendingblock.option.admin.breakLevel.admin", 3),
            SERVER_OWNER("text.autoconfig.vendingblock.option.admin.breakLevel.serverOwner", 4);

            private final String key;
            private final int permissionLevel;

            BreakLevel(String key, int permissionLevel) {
                this.key = key;
                this.permissionLevel = permissionLevel;
            }

            /** @return true if a player who isn't the owner can break vendors at this level. */
            public boolean allows(Player player) {
                return permissionLevel == 0 || (permissionLevel > 0 && player.hasPermissions(permissionLevel));
            }

            @Override
            public String toString() {
                return this.key;
            }
        }

        @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
        private BreakLevel breakLevel = BreakLevel.BLOCK_OWNER;
            public BreakLevel getBreakLevel() { return breakLevel; }
            public void setBreakLevel(BreakLevel breakLevel) { this.breakLevel = breakLevel; }

        private List<String> blacklistProduct = new ArrayList<>(List.of(
            "vendingblock:vendor_key"
        ));
            public List<String> getBlacklistProduct() { return blacklistProduct; }
            public void setBlacklistProduct(List<String> blacklistProduct) { this.blacklistProduct = blacklistProduct; }

        private List<String> blacklistFacade = new ArrayList<>(List.of(
            "*copper_grate",
            "*piston",
            "#c:bookshelves",
            "#c:glass_blocks",
            "#minecraft:leaves",
            "minecraft:beacon",
            "minecraft:cobweb",
            "minecraft:glow_lichen",
            "minecraft:mangrove_roots",
            "minecraft:sculk_vein",
            "minecraft:vine"
        ));
            public List<String> getBlacklistFacade() { return blacklistFacade; }
            public void setBlacklistFacade(List<String> blacklistFacade) { this.blacklistFacade = blacklistFacade; }

        public boolean isProductBlacklisted(ItemStack stack) {
            return matches(blacklistProduct, stack);
        }

        public boolean isFacadeBlacklisted(ItemStack stack) {
            return matches(blacklistFacade, stack);
        }

        /** Entries are item ids, ids with * wildcards, or #tags (item or block tags). */
        private static boolean matches(List<String> patterns, ItemStack stack) {
            if (patterns == null || stack.isEmpty()) return false;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            Block block = stack.getItem() instanceof BlockItem blockItem ? blockItem.getBlock() : null;

            for (String pattern : patterns) {
                if (pattern.startsWith("#")) {
                    ResourceLocation tag = ResourceLocation.tryParse(pattern.substring(1));
                    if (tag == null) continue;
                    if (stack.is(TagKey.create(Registries.ITEM, tag))) return true;
                    if (block != null && block.defaultBlockState().is(TagKey.create(Registries.BLOCK, tag))) return true;
                    continue;
                }
                if (!pattern.contains(":") && !pattern.startsWith("*")) pattern = "minecraft:" + pattern;
                if (pattern.contains("*")
                    ? id.matches(Pattern.quote(pattern).replace("*", "\\E.*\\Q"))
                    : id.equals(pattern)) return true;
            }
            return false;
        }

        private boolean creativeKey = true;
            public boolean isCreativeKey() { return creativeKey; }
            public void setCreativeKey(boolean creativeKey) { this.creativeKey = creativeKey; }

        private int ledgerSize = 100;
            public int getLedgerSize() { return ledgerSize; }
            public void setLedgerSize(int ledgerSize) { this.ledgerSize = ledgerSize; }

        private Admin() {}

    }


    @ConfigEntry.Category("server")
    @ConfigEntry.Gui.PrefixText()
    @ConfigEntry.Gui.TransitiveObject
    public Animation animation = new Animation();
    public static class Animation {
        public enum ItemMode {
            STILL("text.autoconfig.vendingblock.option.animation.itemMode.still"),
            BOBBING("text.autoconfig.vendingblock.option.animation.itemMode.bobbing"),
            SPINNING("text.autoconfig.vendingblock.option.animation.itemMode.spinning"),
            FACING_PLAYER("text.autoconfig.vendingblock.option.animation.itemMode.facing_player");

            private final String key;

            ItemMode(String key) {
                this.key = key;
            }

            @Override
            public String toString() {
                return this.key;
            }
        }

        @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
        private ItemMode itemMode = ItemMode.SPINNING;
            public ItemMode getItemMode() { return itemMode; }
            public void setItemMode(ItemMode itemMode) { this.itemMode = itemMode; }

        private Animation() {}
    }

}
