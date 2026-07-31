package dev.meowmayo.mmdungeons.features;

import dev.meowmayo.mmdungeons.config.DungeonConfig;
import dev.meowmayo.mmcore.config.settings.TextSetting;
import dev.meowmayo.mmcore.config.settings.ToggleSetting;
import dev.meowmayo.mmcore.events.MMPacketEvents;
import dev.meowmayo.mmdungeons.mixin.client.AbstractContainerScreenAccessor;
import dev.meowmayo.mmdungeons.tracker.DungeonTracker;
import dev.meowmayo.mmcore.utils.ChatUtils;
import dev.meowmayo.mmcore.utils.MathUtils;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Terminals {
    private static ToggleSetting startsWithSolver = (ToggleSetting) DungeonConfig.config.getSetting("Starts With Solver");
    private static ToggleSetting allColorSolver = (ToggleSetting) DungeonConfig.config.getSetting("All Colors Solver");
    private static ToggleSetting clickInOrderSolver = (ToggleSetting) DungeonConfig.config.getSetting("Click In Order Solver");
    private static ToggleSetting rubiksSolver = (ToggleSetting) DungeonConfig.config.getSetting("Rubiks Cube Solver");
    private static ToggleSetting announceMelody = (ToggleSetting) DungeonConfig.config.getSetting("Announce Melody");
    private static TextSetting melodyMessage = (TextSetting) DungeonConfig.config.getSetting("Announce Melody Message");
    private static ToggleSetting drawLine = (ToggleSetting) DungeonConfig.config.getSetting("Draw Line on Solvers");

    private static Minecraft mc = Minecraft.getInstance();

    private static TerminalType.MatchResult terminal = null;
    private static String searchLetter = null;
    private static String searchColor = null;

    private static boolean renderLong = false;
    private static AbstractContainerMenu currentContainer = null;
    private static int lastClickedSlotIndex = -1;

    private static Queue<Integer> pathQueue = new LinkedList<>();

    private static final int[] rubixGridSlots = {12, 13, 14, 21, 22, 23, 30, 31, 32};
    private static Integer[] rubixClicks = null;

    private static final List<Item> RUBIX_ORDER = Arrays.asList(
            Items.STAINED_GLASS_PANE.green(),
            Items.STAINED_GLASS_PANE.blue(),
            Items.STAINED_GLASS_PANE.red(),
            Items.STAINED_GLASS_PANE.orange(),
            Items.STAINED_GLASS_PANE.yellow()
    );

    public enum TerminalType {
        Numbers("Click in order!", false),
        Melody("Click the button on time!", false),
        Rubix("Change all to same color!", false),
        Panes("Correct all the panes!", false),
        Prefix("^What starts with: '(.)'\\?$", true),
        Color("^Select all the ([\\w\\s]+) items!$",  true),

        NONE(null,  false);

        private final String titlePart;
        private Pattern titleRegex = null;
        private final boolean regex;

        TerminalType(String titlePart, boolean regex) {
            this.titlePart = titlePart;
            this.regex = regex;

            if (regex) {
                titleRegex = Pattern.compile(titlePart);
            }
        }

        public static class MatchResult {
            public final TerminalType type;
            public final String extraData;

            public MatchResult(TerminalType type, String data) {
                this.type = type;
                this.extraData = data;
            }
        }

        public static MatchResult fromTitle(String title) {
            for (TerminalType type : values()) {
                if (type == NONE) continue;

                if (type.regex) {
                    Matcher m = type.titleRegex.matcher(title);
                    if (m.find()) return new MatchResult(type, m.group(1));
                } else {
                    if (title.equals(type.titlePart)) return new MatchResult(type, null);
                }
            }
            return new MatchResult(TerminalType.NONE, null);
        }
    }

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(DungeonTracker.getTier().equals("M7") || DungeonTracker.getTier().equals("F7"))) return;
            if (DungeonTracker.getPhase() != 5) return;

            if (screen instanceof AbstractContainerScreen<?> gui) {
                ScreenEvents.afterExtract(gui).register((screenInstance, drawContext, mouseX, mouseY, tickDelta) -> {
                    if (terminal == null || terminal.type == TerminalType.NONE || terminal.type == TerminalType.Melody) return;

                    if (terminal.type == TerminalType.Rubix && rubixClicks != null) {
                        renderRubix(drawContext, gui.getMenu());
                    } else if (!pathQueue.isEmpty()) {
                        renderPath(drawContext, gui.getMenu());
                    }

                });
            } else {
                reset();
            }
        });

        MMPacketEvents.RECEIVE.register(packet -> {
            if (!(DungeonTracker.getTier().equals("M7") || DungeonTracker.getTier().equals("F7"))) return;
            if (DungeonTracker.getPhase() != 5) return;

            if (packet instanceof ClientboundOpenScreenPacket osp) {
                if (terminal == null) {
                    String windowName = osp.getTitle().getString();
                    terminal = TerminalType.fromTitle(windowName);

                    if (terminal.type == TerminalType.NONE) {
                        terminal = null;
                        return;
                    }

                    if (terminal.type == TerminalType.Prefix) {
                        searchLetter = terminal.extraData;
                        renderLong = true;
                    }

                    if (terminal.type == TerminalType.Color) {
                        searchColor = terminal.extraData;
                        renderLong = true;
                    }

                    if (terminal.type == TerminalType.Melody && announceMelody.getValue()) {
                        ChatUtils.partyChat(melodyMessage.getValue());
                    }

                    mc.execute(() -> {
                        if (mc.player == null) return;
                        currentContainer = mc.player.containerMenu;
                        solveTerminal();
                    });
                } else {
                    if (mc.player == null) return;
                    currentContainer = mc.player.containerMenu;
                    mc.execute(Terminals::updateTerminal);
                }
            }

            if (packet instanceof ClientboundContainerSetSlotPacket) {
                if (terminal != null) {
                    mc.execute(Terminals::updateTerminal);
                }
            }

            if (packet instanceof ClientboundContainerClosePacket) {
                reset();
            }
        });

        MMPacketEvents.SEND.register(packet -> {
            if (!(DungeonTracker.getTier().equals("M7") || DungeonTracker.getTier().equals("F7"))) return;
            if (DungeonTracker.getPhase() != 5) return;

            if (packet instanceof ServerboundContainerClosePacket) {
                reset();
            }
        });
    }

    private static void reset() {
        // terminal info
        terminal = null;
        searchLetter = null;
        searchColor = null;
        renderLong = false;

        currentContainer = null;

        rubixClicks = null;
        pathQueue.clear();

        lastClickedSlotIndex = -1;
    }

    private static void renderPath(GuiGraphicsExtractor graphics, AbstractContainerMenu menu) {
        if (pathQueue.isEmpty()) return;

        if (mc.gui.screen() == null) return;
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) mc.gui.screen();
        int left = accessor.getLeftPos();
        int top = accessor.getTopPos();

        int node = 0;
        Slot s1 = null, s2 = null, s3 = null;

        for (Integer idx : pathQueue) {
            Slot s = menu.getSlot(idx);
            int color = 0xff4affe7;

            if (node == 0) { s1 = s; color = 0xff00ff00; }
            else if (node == 1) { s2 = s; color = 0xffffff00; }
            else if (node == 2) { s3 = s; color = 0xffff0000; }

            graphics.fill(left + s.x, top + s.y, left + s.x + 16, top + s.y + 16, color);

            node++;
            if (!renderLong && node == 3) break;
        }

        if (drawLine.getValue() && s1 != null && s2 != null) {
            drawDiagonalLine(graphics,
                    left + s1.x + 8, top + s1.y + 8,
                    left + s2.x + 8, top + s2.y + 8,
                    2, 0xFFFF0000);

            if (s3 != null) {
                drawDiagonalLine(graphics,
                        left + s2.x + 8, top + s2.y + 8,
                        left + s3.x + 8, top + s3.y + 8,
                        2, 0x99EDC826);
            }
        }
    }

    private static void drawDiagonalLine(GuiGraphicsExtractor graphics, float x1, float y1, float x2, float y2, int thickness, int color) {
        Matrix3x2fStack matrices = graphics.pose();

        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        float angle = (float) Math.atan2(dy, dx);

        matrices.pushMatrix();

        matrices.translate(x1, y1);

        matrices.rotate(angle);

        graphics.fill(0, -thickness / 2, (int)length, thickness / 2, color);

        matrices.popMatrix();
    }

    private static void renderRubix(GuiGraphicsExtractor graphics, AbstractContainerMenu menu) {
        if (rubixClicks == null) return;

        if (mc.gui.screen() == null) return;
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) mc.gui.screen();
        int left = accessor.getLeftPos();
        int top = accessor.getTopPos();

        for (int i = 0; i < rubixClicks.length; i++) {
            int val = rubixClicks[i];
            if (val == 0) continue;

            Slot s = menu.getSlot(rubixGridSlots[i]);

            String symbol;
            int color;

            switch (val) {
                case -2 -> { symbol = "<<"; color = 0xFFFF5555; } // dr
                case -1 -> { symbol = "<";  color = 0xFFFF7777; } // sr
                case 1  -> { symbol = ">";  color = 0xFF55FFFF; } // sl
                case 2  -> { symbol = ">>"; color = 0xFF77FFFF; } // dl
                default -> { symbol = "";   color = 0xFFFFFFFF; }
            }

            graphics.pose().pushMatrix();

            int textWidth = mc.font.width(symbol);
            float xPos = left + s.x + 8 - (textWidth / 2f);
            float yPos = top + s.y + 5;

            graphics.text(mc.font, symbol, (int)xPos, (int)yPos, color, true);

            graphics.pose().popMatrix();
        }
    }

    private static void solveTerminal() {
        if (terminal == null || terminal.type == TerminalType.NONE || currentContainer == null) return;

        switch (terminal.type) {
            case Color, Prefix -> {
                if (terminal.type == TerminalType.Prefix && !startsWithSolver.getValue()) return;
                if (terminal.type == TerminalType.Color && !allColorSolver.getValue()) return;

                lastClickedSlotIndex = -1;

                regeneratePath();
            }

            case Numbers -> {
                if (!clickInOrderSolver.getValue()) return;
                solveNumbers();
            }

            case Rubix -> {
                if (!rubiksSolver.getValue()) return;
                solveRubix();
            }
        }

    }

    public static void updateTerminal() {
        if (terminal == null || (pathQueue.isEmpty() && rubixClicks == null) || currentContainer == null) return;

        switch (terminal.type) {
            case Color, Prefix -> {
                if (pathQueue.isEmpty()) return;
                int head = pathQueue.peek();
                if (isSlotClickedEnch(currentContainer, head)) {
                    pathQueue.remove();
                    lastClickedSlotIndex = head;

                    if (pathQueue.isEmpty()) reset();
                    return;
                }

                boolean misorderDetected = false;
                for (int slotIdx : pathQueue) {
                    if (isSlotClickedEnch(currentContainer, slotIdx)) {
                        lastClickedSlotIndex = slotIdx;
                        misorderDetected = true;
                        break;
                    }
                }

                if (misorderDetected) {
                    regeneratePath();
                }
            }

            case Numbers -> {
                if (pathQueue.isEmpty()) return;
                int head = pathQueue.peek();
                if (isSlotClickedGreen(currentContainer, head)) {
                    pathQueue.remove();
                    lastClickedSlotIndex = head;

                    if (pathQueue.isEmpty()) reset();
                }
            }

            case Rubix -> {
                solveRubix();
            }
        }

    }

    private static void regeneratePath() {
        List<Integer> unvisited = new ArrayList<>();
        int chestSize = currentContainer.slots.size() - 36;

        for (int i = 0; i < chestSize; i++) {
            if (!isSlotClickedEnch(currentContainer, i) && matchesCriteria(currentContainer.getSlot(i).getItem())) {
                unvisited.add(i);
            }
        }

        if (unvisited.isEmpty()) {
            pathQueue.clear();
            return;
        }

        calculateOptimalPathFrom(unvisited, lastClickedSlotIndex);

        if (pathQueue.size() > 4) {
            optimize2Opt();
        }
    }

    private static void calculateOptimalPathFrom(List<Integer> unvisited, int startIdx) {
        pathQueue.clear();
        if (unvisited.isEmpty()) return;

        float curX, curY;
        if (startIdx != -1 && startIdx < currentContainer.slots.size()) {
            Slot s = currentContainer.getSlot(startIdx);
            curX = s.x + 8;
            curY = s.y + 8;
        } else {
            int chestSize = currentContainer.slots.size() - 36;
            Slot middleBottom = currentContainer.getSlot(chestSize - 5);
            curX = middleBottom.x + 8;
            curY = middleBottom.y + 8;
        }

        while (!unvisited.isEmpty()) {
            Integer closest = null;
            double minSqDist = Double.MAX_VALUE;

            for (Integer index : unvisited) {
                Slot s = currentContainer.getSlot(index);
                double dSq = Math.pow(curX - (s.x + 8), 2) + Math.pow(curY - (s.y + 8), 2);

                if (dSq < minSqDist) {
                    minSqDist = dSq;
                    closest = index;
                }
            }

            if (closest != null) {
                Slot s = currentContainer.getSlot(closest);
                curX = s.x + 8;
                curY = s.y + 8;
                pathQueue.add(closest);
                unvisited.remove(closest);
            }
        }
    }

    private static void optimize2Opt() {
        List<Integer> list = new ArrayList<>(pathQueue);
        boolean improved = true;

        while (improved) {
            improved = false;
            for (int i = 0; i < list.size() - 1; i++) {
                for (int j = i + 2; j < list.size() - 1; j++) {
                    Slot a = currentContainer.getSlot(list.get(i));
                    Slot b = currentContainer.getSlot(list.get(i + 1));
                    Slot c = currentContainer.getSlot(list.get(j));
                    Slot d = currentContainer.getSlot(list.get(j + 1));

                    double currentDist = MathUtils.get2dDistance(a.x, a.y, b.x, b.y)
                            + MathUtils.get2dDistance(c.x, c.y, d.x, d.y);

                    double newDist = MathUtils.get2dDistance(a.x, a.y, c.x, c.y)
                            + MathUtils.get2dDistance(b.x, b.y, d.x, d.y);

                    if (newDist < currentDist) {
                        Collections.reverse(list.subList(i + 1, j + 1));
                        improved = true;
                    }
                }
            }
        }

        pathQueue.clear();
        pathQueue.addAll(list);
    }

    private static void solveNumbers() {
        List<Integer> targets = new ArrayList<>();
        int chestSize = currentContainer.slots.size() - 36;

        for (int i = 0; i < chestSize; i++) {
            ItemStack stack = currentContainer.getSlot(i).getItem();
            if (stack.is(Items.STAINED_GLASS_PANE.red())) {
                targets.add(i);
            }
        }

        targets.sort(Comparator.comparingInt(i -> currentContainer.getSlot(i).getItem().getCount()));

        pathQueue.clear();
        pathQueue.addAll(targets);
    }

    private static void solveRubix() {
        if (rubixClicks == null) {
            rubixClicks = new Integer[9];
        }

        Map<net.minecraft.world.item.Item, Integer> counts = new HashMap<>();

        for (int slotId : rubixGridSlots) {
            net.minecraft.world.item.Item item = currentContainer.getSlot(slotId).getItem().getItem();
            if (RUBIX_ORDER.contains(item)) {
                counts.put(item, counts.getOrDefault(item, 0) + 1);
            }
        }

        net.minecraft.world.item.Item targetItem = counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse(Items.STAINED_GLASS_PANE.orange());

        int targetIdx = RUBIX_ORDER.indexOf(targetItem);

        for (int i = 0; i < rubixGridSlots.length; i++) {
            net.minecraft.world.item.Item current = currentContainer.getSlot(rubixGridSlots[i]).getItem().getItem();

            if (current == targetItem || !RUBIX_ORDER.contains(current)) {
                rubixClicks[i] = 0;
                continue;
            }

            int currentIdx = RUBIX_ORDER.indexOf(current);
            int forward = (targetIdx - currentIdx + 5) % 5;
            int backward = (currentIdx - targetIdx + 5) % 5;

            rubixClicks[i] = (forward <= backward) ? forward : -backward;
        }
    }

    private static boolean matchesCriteria(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;

        String itemName = ChatFormatting.stripFormatting(stack.getHoverName().getString().toLowerCase());

        if (terminal.type == TerminalType.Prefix) {
            if (searchLetter == null) return false;
            return itemName.startsWith(searchLetter.toLowerCase());
        }

        if (terminal.type == TerminalType.Color) {
            if (searchColor == null) return false;
            return isItemTargetColor(stack);
        }

        return false;
    }

    private static boolean isItemTargetColor(ItemStack stack) {
        if (stack == null) return false;

        String itemName = ChatFormatting.stripFormatting(stack.getHoverName().getString().toLowerCase());
        String target = searchColor.toLowerCase().trim();

        // exceptions?
        if (target.equals("white") && (itemName.contains("bone meal") || itemName.equals("wool"))) return true;
        if (target.equals("black") && itemName.contains("ink sac")) return true;
        if (target.equals("blue") && itemName.contains("lapis lazuli")) return true;
        if (target.equals("yellow") && itemName.contains("dandelion yellow")) return true;
        if (target.equals("silver") && itemName.contains("light gray dye")) return true;
        if (target.equals("red") && itemName.contains("rose red")) return true;
        if (target.equals("brown") && itemName.contains("cocoa bean")) return true;
        if (target.equals("green") && (itemName.contains("cactus green"))) return true;

        return itemName.startsWith(target);
    }

    private static boolean isSlotClickedEnch(AbstractContainerMenu chest, int idx) { // slop of the finest quality!
        Slot slot = chest.getSlot(idx);
        if (!slot.hasItem()) {
            return true;
        }

        ItemStack stack = slot.getItem();

        if (stack.isEnchanted()) return true;

        if (stack.is(Items.WRITTEN_BOOK)) {
            return false;
        }

        if (stack.has(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE)) {
            return Boolean.TRUE.equals(stack.get(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
        }
        return false;
    }

    private static boolean isSlotClickedGreen(AbstractContainerMenu chest, int idx) {
        Slot slot = chest.getSlot(idx);
        if (!slot.hasItem()) {
            return true;
        }

        ItemStack stack = slot.getItem();

        return stack.is(Items.STAINED_GLASS_PANE.lime());
    }
}