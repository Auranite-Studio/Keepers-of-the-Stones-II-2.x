package com.auranite.keepersofthestonesthree.materials.client;

import com.auranite.keepersofthestonesthree.equipment.item.ElementalStoneItem;
import com.auranite.keepersofthestonesthree.materials.KeeperBoxMenu;
import com.auranite.keepersofthestonesthree.materials.MaterialItem;
import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = "kots", value = Dist.CLIENT)
public final class KeeperBoxScreen extends AbstractContainerScreen<KeeperBoxMenu> {
    private static final int[] X = {44, 66, 90, 133, 157, 179};
    private static final int WOOD = 0xFF7F422E;
    private static final int COPPER = 0xFF9C603C;
    private static final int BRONZE = 0xFFB8894E;
    private static final int GOLD = 0xFFDFB667;
    private static final int LIGHT = 0xFFF5EA81;
    private static final int SHADOW = 0xFF502A20;
    private int page;
    private int selected = -1;
    private Button confirm;

    @SubscribeEvent
    static void register(RegisterMenuScreensEvent event) {
        event.register(Kots3Blocks.BOX_MENU.get(), KeeperBoxScreen::new);
    }

    private KeeperBoxScreen(KeeperBoxMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 240;
        imageHeight = 260;
    }

    @Override
    protected void init() {
        super.init();
        confirm = addRenderableWidget(new Button(leftPos + 54, topPos + 213, 132, 20,
                Component.translatable("kots.box.confirm"), button -> {
            if (selected >= 0 && !menu.taken(selected)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
                selected = -1;
            }
        }, narration -> narration.get()) {
            @Override
            protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                boolean lit = isHoveredOrFocused();
                panel(graphics, getX(), getY(), getWidth(), getHeight(), lit);
                graphics.drawCenteredString(KeeperBoxScreen.this.font, getMessage(), getX() + getWidth() / 2,
                        getY() + 6, lit ? 0xFFFFF3CD : LIGHT);
            }
        });
        confirm.visible = false;
    }

    private static void panel(GuiGraphics g, int x, int y, int width, int height, boolean lit) {
        int right = x + width, bottom = y + height;
        g.fill(x + 3, y, right - 3, bottom, SHADOW);
        g.fill(x, y + 3, right, bottom - 3, SHADOW);
        g.fill(x + 2, y + 1, right - 2, bottom - 1, lit ? LIGHT : BRONZE);
        g.fill(x + 1, y + 2, right - 1, bottom - 2, lit ? GOLD : BRONZE);
        g.fill(x + 3, y + 1, right - 3, y + 2, lit ? LIGHT : GOLD);
        g.fill(x + 2, y + 3, right - 2, bottom - 3, lit ? COPPER : WOOD);
        g.fill(x + 3, y + 2, right - 3, y + 3, lit ? GOLD : COPPER);
        g.fill(x + 3, y + 1, x + 10, y + 2, LIGHT);
        g.fill(right - 10, bottom - 2, right - 3, bottom - 1, GOLD);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("kots", "textures/screens/" + name + ".png");
    }

    private static int x(int slot) {
        return X[slot % X.length];
    }

    private static int y(int slot) {
        return slot < X.length ? 103 : 140;
    }

    private int pageSize() {
        return Math.min(KeeperBoxMenu.PAGE_SIZE, Kots3Items.ELEMENTS.size() - page * KeeperBoxMenu.PAGE_SIZE);
    }

    private int hovered(double mouseX, double mouseY) {
        for (int slot = 0; slot < pageSize(); slot++) {
            if (isHovering(x(slot), y(slot), 16, 16, mouseX, mouseY)) return page * KeeperBoxMenu.PAGE_SIZE + slot;
        }
        return -1;
    }

    private boolean arrow(int direction, double mouseX, double mouseY) {
        return isHovering(204, direction < 0 ? 104 : 137, 18, 18, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int direction : new int[]{-1, 1}) {
                if (arrow(direction, mouseX, mouseY) && page + direction >= 0 && page + direction < KeeperBoxMenu.PAGES) {
                    page += direction;
                    selected = -1;
                    return true;
                }
            }
            int index = hovered(mouseX, mouseY);
            if (index >= 0 && !menu.taken(index)) {
                selected = index == selected ? -1 : index;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(texture("keepers_box_gui_part_" + (page + 1)), leftPos, topPos, 0, 0, 240, 260, 240, 260);
        for (int direction : new int[]{-1, 1}) {
            boolean locked = page + direction < 0 || page + direction >= KeeperBoxMenu.PAGES;
            String suffix = locked ? "_locked" : arrow(direction, mouseX, mouseY) ? "_active" : "";
            String name = direction < 0 ? "up" : "down";
            graphics.blit(texture("keepers_box_button_" + name + suffix), leftPos + 204,
                    topPos + (direction < 0 ? 104 : 137), 0, 0, 18, 18, 18, 18);
        }
        int hover = hovered(mouseX, mouseY);
        for (int slot = 0; slot < pageSize(); slot++) {
            int index = page * KeeperBoxMenu.PAGE_SIZE + slot;
            String element = Kots3Items.ELEMENTS.get(index);
            String suffix = "";
            if (!menu.taken(index) && (hover == index || selected == index)) {
                suffix = switch (element) {
                    case "heat", "colors", "shockwave" -> "_highlight";
                    default -> "_highlighted";
                };
            }
            int px = leftPos + x(slot), py = topPos + y(slot);
            graphics.blit(texture(element + "_element" + suffix), px, py, 0, 0, 16, 16, 16, 16);
            if (menu.taken(index)) {
                graphics.fill(px + 1, py + 1, px + 15, py + 15, 0xAA351C16);
                graphics.renderOutline(px + 9, py + 7, 5, 6, GOLD);
                graphics.fill(px + 8, py + 10, px + 15, py + 15, BRONZE);
                graphics.fill(px + 8, py + 10, px + 15, py + 11, LIGHT);
                graphics.fill(px + 11, py + 12, px + 12, py + 14, SHADOW);
            } else if (selected == index) {
                graphics.renderOutline(px - 1, py - 1, 18, 18, LIGHT);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int width = Math.max(132, font.width(title) + 22);
        panel(graphics, 120 - width / 2, 65, width, 28, false);
        graphics.drawCenteredString(font, title, 120, 71, LIGHT);
        for (int i = 0; i < KeeperBoxMenu.PAGES; i++) {
            int cx = 120 + (i - KeeperBoxMenu.PAGES / 2) * 10;
            int color = i == page ? LIGHT : BRONZE;
            graphics.fill(cx - 2, 85, cx + 3, 86, color);
            graphics.fill(cx - 1, 84, cx + 2, 87, color);
            graphics.fill(cx, 83, cx + 1, 88, color);
            if (i != page) graphics.fill(cx, 85, cx + 1, 86, WOOD);
        }
        int index = hovered(mouseX, mouseY);
        if (index < 0) index = selected;
        if (index < 0) return;
        Item stone = MaterialItem.item(Kots3Items.ELEMENTS.get(index) + "_stone");
        boolean taken = menu.taken(index);
        boolean placeholder = !(stone instanceof ElementalStoneItem);
        Component note = Component.translatable(taken ? "kots.box.taken" : "kots.box.placeholder");
        Component warning = Component.translatable("kots.box.final");
        boolean showWarning = !taken && selected == index;
        int rows = 1 + (taken || placeholder ? 1 : 0) + (showWarning ? 1 : 0);
        int textWidth = font.width(stone.getDescription());
        if (taken || placeholder) textWidth = Math.max(textWidth, font.width(note));
        if (showWarning) textWidth = Math.max(textWidth, font.width(warning));
        int halfWidth = Math.max(66, (textWidth + 21) / 2);
        panel(graphics, 120 - halfWidth, 167, halfWidth * 2, 9 + rows * 11, false);
        graphics.drawCenteredString(font, stone.getDescription(), 120, 173, LIGHT);
        if (taken || placeholder) graphics.drawCenteredString(font, note, 120, 184, GOLD);
        if (showWarning) graphics.drawCenteredString(font, warning, 120, 173 + (rows - 1) * 11, 0xFFFFE5B0);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (selected >= 0 && menu.taken(selected)) selected = -1;
        confirm.visible = selected >= 0;
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
