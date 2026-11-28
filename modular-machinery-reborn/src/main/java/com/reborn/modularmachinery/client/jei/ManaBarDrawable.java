package com.reborn.modularmachinery.client.jei;

import com.mojang.blaze3d.systems.RenderSystem;
import com.reborn.modularmachinery.ModularMachineryReborn;
import com.reborn.modularmachinery.magic.MagicFamily;
import com.reborn.modularmachinery.magic.MagicRequirement;
import com.reborn.modularmachinery.recipe.MachineRequirement;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.awt.Color;

/** The ModularMagic 5x63 mana gauge using the original widgets atlas. See NOTICE.md. */
final class ManaBarDrawable implements IDrawable {
    static final int WIDTH = 5, HEIGHT = 63, GAP = 4;
    private static final int FILL_HEIGHT = HEIGHT - 2;
    private static final int FULL_SCALE = 10_000;
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            ModularMachineryReborn.MOD_ID, "textures/gui/mana_widgets.png");

    private final long total;

    ManaBarDrawable(MagicRequirement requirement, int recipeTime) {
        this.total = totalAmount(requirement, recipeTime);
    }

    static boolean supports(MachineRequirement requirement) {
        return requirement instanceof MagicRequirement magic && magic.family == MagicFamily.MANA;
    }

    private static long totalAmount(MagicRequirement requirement, int recipeTime) {
        return (long) requirement.amount * (requirement.perTick() ? recipeTime : 1L);
    }

    static boolean contains(MachineRecipeLayout.Cell cell, double x, double y) {
        return x >= cell.x() && x < cell.x() + WIDTH && y >= cell.y() && y < cell.y() + HEIGHT;
    }

    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }

    @Override
    public void draw(GuiGraphics graphics, int x, int y) {
        int filled = total == 0 ? 0 : Math.max(1, (int) (Math.min(total, FULL_SCALE) * FILL_HEIGHT / FULL_SCALE));
        float[] previous = RenderSystem.getShaderColor().clone();
        try {
            graphics.setColor(1, 1, 1, 1);
            graphics.blit(TEXTURE, x, y, 0F, 0F, WIDTH, HEIGHT, 256, 256);
            graphics.blit(TEXTURE, x + 1, y + 1, 5F, 0F, 3, FILL_HEIGHT, 256, 256);
            if (filled > 0) {
                float saturation = (float) Math.min(1, Math.sin(Util.getMillis() / 200.0) * .5 + 1);
                int blue = Color.HSBtoRGB(.55F, saturation, 1);
                graphics.setColor((blue >> 16 & 255) / 255F, (blue >> 8 & 255) / 255F, (blue & 255) / 255F, 1);
                int empty = FILL_HEIGHT - filled;
                graphics.blit(TEXTURE, x + 1, y + 1 + empty, 5F, empty, 3, filled, 256, 256);
            }
        } finally {
            graphics.setColor(previous[0], previous[1], previous[2], previous[3]);
        }
    }

    static void addTooltip(ITooltipBuilder tooltip, MagicRequirement requirement, int recipeTime) {
        tooltip.add(Component.literal(requirement.describe()));
        if (requirement.perTick()) {
            tooltip.add(Component.translatable("jei.modular_machinery_reborn.resource.base_total",
                    Long.toString(totalAmount(requirement, recipeTime)), recipeTime));
        }
        tooltip.add(Component.translatable("tooltip.modular_machinery_reborn.mana.scale", Integer.toString(FULL_SCALE)));
        MachineRecipeText.addScriptTooltip(tooltip, requirement);
    }
}
