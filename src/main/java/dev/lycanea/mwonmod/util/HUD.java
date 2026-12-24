package dev.lycanea.mwonmod.util;

import dev.lycanea.mwonmod.Config;
import dev.lycanea.mwonmod.Mwonmod;
import dev.lycanea.mwonmod.util.region.Region;
import dev.lycanea.mwonmod.util.region.RegionLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.phys.Vec3;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class HUD {
    private static boolean auctionNotificationSent = false;

    public static void renderHUDOverlay(GuiGraphicsExtractor context) {
        Minecraft client = Minecraft.getInstance();
        if (Config.HANDLER.instance().debugMode) {
            List<String> debugLines = new ArrayList<>(List.of(
                    "DEBUG MODE",
                    "On Melon King: " + Mwonmod.onMelonKing())
            );
            if (GameState.housing_pos != null) debugLines.add("Housing Loc: " + GameState.housing_pos);
            if (GameState.currentPath != null) debugLines.add("Path: " + GameState.currentPath);
            if (GameState.currentMonarch != null) debugLines.add("Monarch: " + GameState.currentMonarch);
            if (GameState.coins != null) debugLines.add("Coins: " + GameState.coins);
            if (GameState.bank_gold != null) debugLines.add("Bank Gold: " + GameState.bank_gold);
            if (GameState.playerLocation != null) debugLines.add("Current Location: " + GameState.playerLocation);
            if (GameState.personal_bank != null) debugLines.add("Personal Bank: " + GameState.personal_bank);
            if (GameState.portable_bank != null) debugLines.add("Portable Bank: " + GameState.portable_bank);
            if (GameState.medals != null) debugLines.add("Medals: " + GameState.medals);
            if (GameState.trophies != null) debugLines.add("Trophies: " + GameState.trophies);
            if (GameState.karma != null) debugLines.add("Karma: " + GameState.karma);
            if (GameState.melonJoin != null) debugLines.add("Time Since Plot Join: " + Duration.between(GameState.melonJoin, LocalDateTime.now()).getSeconds());
            if (BossState.boss != null) debugLines.add("Current Boss: " + BossState.boss);

            if (Minecraft.getInstance().player != null) debugLines.add("DEBUG X: " + (Minecraft.getInstance().player.blockPosition().getX()/2048*2048+816));
            if (Minecraft.getInstance().player != null) debugLines.add("DEBUG Z: " + (Minecraft.getInstance().player.blockPosition().getZ()/2048*2048+512));
            Region currentRegion = RegionLoader.getCurrentRegion();
            if (currentRegion != null) {
                if (Minecraft.getInstance().player != null) debugLines.add("DEBUG 1: " + currentRegion.max.getX());
            }
//            if (GameState.conquest_difficulty != null) debugLines.add("Conquest Difficulty: " + GameState.conquest_difficulty);

            assert Minecraft.getInstance().player != null;
            BlockPos pos = Minecraft.getInstance().player.blockPosition().offset(-RegionLoader.plot_origin.x, 0, -RegionLoader.plot_origin.y);
            debugLines.add("Plotspace Position: " + pos.toShortString());

            int startY = context.guiHeight() /2 - debugLines.toArray().length*5;
            drawDebugLines(context, client, debugLines, startY, 10, 0xFF62B75D);
        }

        if (!Mwonmod.onMelonKing()) return;

        if (client.player != null && client.level != null) {
            long auctionwaitMillis = TimeUtils.auctionTime();
            if (!auctionNotificationSent && auctionwaitMillis <= 30000) {
                if (Config.HANDLER.instance().auctionDesktopNotification) {
                    Mwonmod.notification("Auction Alert", "There is an auction in 30 seconds.");
                }
                if (Config.HANDLER.instance().auctionTitleNotification) {
//                    client.player.showTitle(Title.title(Component.text("There is an auction in 30 seconds."), Component.text("")));
                    Minecraft.getInstance().gui.hud.resetTitleTimes();
                    Minecraft.getInstance().gui.hud.setSubtitle(net.minecraft.network.chat.Component.empty());
                    Minecraft.getInstance().gui.hud.setTitle(net.minecraft.network.chat.Component.literal("There is an auction in 30 seconds."));
                }
                auctionNotificationSent = true;
            }
            if (auctionNotificationSent && auctionwaitMillis > 30000) {
                auctionNotificationSent = false;
            }
            int timerOffset = 3;
            if (Config.HANDLER.instance().auctionTimer) {
                long auctionminutes = auctionwaitMillis / 60000;
                long auctionseconds = (auctionwaitMillis % 60000) / 1000;
                context.text(client.font, String.format("Next Auction:  00:%02d:%02d", auctionminutes, auctionseconds), 3, 3, 0xFFFFFFFF);
                timerOffset += 9;
            }
            if (Config.HANDLER.instance().flawlessTimer) {
                long flawlessWait = TimeUtils.flawlessTime();
                if (flawlessWait < 4428) {
                    context.text(client.font, String.format("Next Flawless: %02d:%02d:%02d", flawlessWait / 60 / 60, (flawlessWait + 1) / 60 % 60, (flawlessWait + 1)%60), 3, timerOffset, 0xFFFFFFFF);
                } else {
                    context.text(client.font, "Next Flawless: Now", 3, timerOffset, 0xFFFFFFFF);
                }
                timerOffset += 9;
            }
            if (Config.HANDLER.instance().eventTimer) {
                long eventWait = TimeUtils.eventTime();
                if (eventWait > 10800) {
                    context.text(client.font, String.format("Next Event: %02d:%02d:%02d", (eventWait - 10800) / 60 / 60, (eventWait - 10799) / 60 % 60, (eventWait - 10799)%60), 3, timerOffset, 0xFFFFFFFF);
                } else {
                    context.text(client.font, "Next Event: Now", 3, timerOffset, 0xFFFFFFFF);
                }
            }
        }

        if (!(client.player == null) && !(client.level == null) && Mwonmod.inventory_rundown) {
            Identifier texture = Identifier.fromNamespaceAndPath(Mwonmod.MOD_ID, "textures/gui/sprites/hud/inventory_fill_bar_empty.png");

            int barY = client.getWindow().getGuiScaledHeight() - 90;
            int barWidth = 146;
            int barHeight = 9;
            int barX = client.getWindow().getGuiScaledWidth() / 2 - (barWidth / 2);

            List<String> items = List.of("gold", "shard", "compressed_shard", "melon", "enchanted_melon", "super_enchanted_melon");
            InventoryScanResult result = Mwonmod.scanInventory(client.player, items);

            double emptyPercent = (double) result.emptySlots() / 36;
            double emptyWidth = (barWidth * emptyPercent);

            context.blit(RenderPipelines.GUI_TEXTURED, texture, barX, barY, 0, 0, barWidth, barHeight, barWidth, barHeight);

            texture = Identifier.fromNamespaceAndPath(Mwonmod.MOD_ID, "textures/gui/sprites/hud/inventory_fill_bar_other.png");

            context.blit(RenderPipelines.GUI_TEXTURED, texture, barX, barY, 0, 0, (int) (barWidth - emptyWidth), barHeight, barWidth, barHeight);
           

                double offset = 0;
                for (String entry : items) {
                    double percent = (double) result.itemSlots().get(entry) / 36;
                    double width = (barWidth * percent);
                    String texture_path = "textures/gui/sprites/hud/inventory_fill_bar_" + entry + ".png";

                texture = Identifier.fromNamespaceAndPath(Mwonmod.MOD_ID, texture_path);

                context.blit(RenderPipelines.GUI_TEXTURED, texture, (int) Math.round(barX + offset), barY, (int) Math.round(offset), 0, (int) Math.round(width), barHeight, barWidth, barHeight);
                offset += width;
            }

            if(Config.HANDLER.instance().showPercentageInInventoryOverview) {
                String inventoryOverviewText =
                                String.valueOf(Math.floor(emptyPercent * 100)).replace(".0", "") +
                                "% empty" +
                                " " +
                                "(" + result.emptySlots() + " slots)";
                
                Font font = Minecraft.getInstance().font;

                int x = (client.getWindow().getGuiScaledWidth() - font.width(inventoryOverviewText)) / 2;
                int y = barY - 3;
                context.text(font, inventoryOverviewText, x + 1, y, CommonColors.BLACK, false);
                context.text(font, inventoryOverviewText, x - 1, y, CommonColors.BLACK, false);
                context.text(font, inventoryOverviewText, x, y - 1, CommonColors.BLACK, false);
                context.text(font, inventoryOverviewText, x, y + 1, CommonColors.BLACK, false);
                context.text(font, inventoryOverviewText, x, y, CommonColors.GREEN, false);
            }
        }

        if (client.player == null) return;
        if (client.level == null) return;

        if (Config.HANDLER.instance().signUpgradeTooltip) {

            Vec3 hit = client.player.pick(4.5, 0, false).getLocation();
            String vecKey = serializeVec(hit);
            BlockEntity state = client.level.getBlockEntity(new BlockPos((int) hit.x, (int) hit.y, (int) hit.z)); // beta plot is +x and +z so blockpos offset isnt needed im p sure

            ArrayList<ClientTooltipComponent> signTooltip = new ArrayList<>();
            if (state instanceof SignBlockEntity signBlock) {
                for (Component[] textList : new Component[][] {signBlock.getText(SignTextSlot.FRONT).getMessages(true).toArray(new Component[0]), signBlock.getText(SignTextSlot.BACK).getMessages(true).toArray(new Component[0])}) {
                    if (textList.length == 4 && !textList[0].getString().trim().isEmpty()) {
                        String top = textList[0].getString().trim();
                        String m = textList[1].getString().trim();
                        String m2 = textList[2].getString().trim();
                        if (textList[3].getString().contains("Reserve")) return; // fixes Better Bankers in beneath showing the upgrade desc for Better Bankers the upgrade
                        if (!m2.isEmpty()) m += " " + m2;
                        if (m.contains("City Improvement:")) m = m2;

                        int color = 0xFFFFFFFF;

                        if (top.equals("[Right Click]")) color = 0xfcdb6d;
                        if (top.equals("Bought!")) color = CommonColors.GREEN;
                        if (top.equals("Can't Buy") || Pattern.compile(".\\d/.\\d").matcher(top).find())
                            color = CommonColors.SOFT_RED;
                        if (top.equals("Locked") || top.equals("Locked!") || top.equals("Path Locked!") || top.equals("Disabled"))
                            color = CommonColors.RED;


                        String mkey = m;
                        if (m.equals("Upgrade Town")) {
                            mkey = m + vecKey;
                        }
                        if (!Mwonmod.upgradeData.containsKey(mkey)) return;
                        String upgradeDesc = Mwonmod.upgradeData.get(mkey);
                        //Mod.log("n:" + mkey + " d: " + upgradeDesc);

                        upgradeDesc = upgradeDesc.replace(" queen ", " monarch ").replace(" king ", " monarch ");
                        List<FormattedCharSequence> otList = Minecraft.getInstance().font.split(FormattedText.of(upgradeDesc), client.getWindow().getGuiScaledWidth() / 3);

                        signTooltip = new ArrayList<>(List.of(ClientTooltipComponent.create(Component.literal(m).withColor(color).getVisualOrderText())));
                        for (FormattedCharSequence t : otList) {
                            Component nt = convertOrderedTextToTextWithStyle(t);
                            signTooltip.add(ClientTooltipComponent.create(Component.literal(nt.getString()).withColor(CommonColors.LIGHT_GRAY).getVisualOrderText()));
                        }
                    }
                }
            }

            if (!signTooltip.isEmpty()) {
                context.tooltip(client.font, signTooltip, client.getWindow().getGuiScaledWidth() / 2, client.getWindow().getGuiScaledHeight() / 2, DefaultTooltipPositioner.INSTANCE, null, false);
            }
        }
    }

    public static void drawDebugLines(GuiGraphicsExtractor context, Minecraft client, List<String> lines, int startY, int lineSpacing, int color) {
        int maxWidth = 0;
        for (String line : lines) {
            maxWidth = Math.max(maxWidth, client.font.width(line));
        }

        context.fill(0, startY - 2, maxWidth + 4, startY + (lines.size() * lineSpacing), 0x90000000);

        int y = startY;
        for (String line : lines) {
            context.text(client.fontFilterFishy, line, 0, y, color, false);
            y += lineSpacing;
        }
    }

    private static String serializeVec(Vec3 vec) {
        return "<" + (int) vec.x + ", " + (int) vec.y + ", " + (int) vec.z + ">";
    }

    public static net.minecraft.network.chat.Component convertOrderedTextToTextWithStyle(FormattedCharSequence orderedText) { // i lowkey dont even know where this came from
        List<net.minecraft.network.chat.Component> components = new ArrayList<>();
        StringBuilder currentText = new StringBuilder();
        final Style[] currentStyle = {Style.EMPTY};

        orderedText.accept((index, style, codePoint) -> {
            if (!style.equals(currentStyle[0])) {
                if (!currentText.isEmpty()) {
                    components.add(net.minecraft.network.chat.Component.literal(currentText.toString()).setStyle(currentStyle[0]));
                    currentText.setLength(0);
                }
                currentStyle[0] = style;
            }
            currentText.appendCodePoint(codePoint);
            return true;
        });

        if (!currentText.isEmpty()) {
            components.add(net.minecraft.network.chat.Component.literal(currentText.toString()).setStyle(currentStyle[0]));
        }

        return ComponentUtils.formatList(components, net.minecraft.network.chat.Component.empty());
    }
}
