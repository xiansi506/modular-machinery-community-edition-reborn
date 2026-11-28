package com.reborn.modularmachinery.client.preview;

import com.reborn.modularmachinery.ModularMachineryReborn;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The panel texture and every sprite region this UI draws from it.
 *
 * <p>{@code guiblueprint_new.png} is the original's own panel art, shipped byte-for-byte: the 184×220 panel
 * occupies the top-left corner and a column of button sprites runs down the right-hand side starting at
 * {@code x = 184}, in 15-pixel steps. Each 13×13 button has four states at
 * {@code x = 184, 199, 214, 229}: normal, hovered, mouse-down, and the persistent "clicked" state a toggle
 * button shows while it is on.
 *
 * <p><b>Provenance.</b> Every coordinate below is copied from the original's own widget code — mostly
 * {@code MachineStructurePreviewPanel}'s button assembly (:102-183) plus {@code IngredientList} (:39-44, :60)
 * and {@code LayerRenderScrollbar} (:30-67, :18-22) — and then checked against the shipped PNG to confirm the
 * region really holds the sprite the original expected (the chevrons at y=121/132, the plus/minus boxes at
 * y=60/75, the 18×18 slot at (184,194) and the 9×90 track at (244,0) are all present). <b>Nothing here is
 * guessed</b>; sprites the original never exposed a coordinate for are simply not used.
 */
public final class PreviewAtlas {

    /** The original's {@code guiblueprint_new.png}, shared with the JEI category's background. */
    public static final ResourceLocation TEXTURE =
            new ResourceLocation(ModularMachineryReborn.MOD_ID, "textures/gui/guiblueprint_new.png");

    /** The full 184×220 panel, as the original's {@code GuiScreenBlueprint} blitted it. */
    public static final Sprite PANEL = new Sprite(0, 0, PreviewLayout.PANEL_WIDTH, PreviewLayout.PANEL_HEIGHT);

    // ----- 13x13 toggles and buttons, rows taken from MachineStructurePreviewPanel -------------------------

    /**
     * {@code toggleFormed}（旧版 {@code rightTopMenu} 的第一行，:167-176）：切换“成型后”预览。
     *
     * <p>这是同一张 {@code guiblueprint_new.png} 上 {@code (184, 0)} 起的一行，四个状态按 15 像素递进；
     * 旧版确实把它画成 toggle（未成型时点它会隐藏组件），所以这里四态齐全。
     */
    public static final Sprite FORMED = new Sprite(184, 0, 13, 13);
    public static final Sprite FORMED_HOVERED = new Sprite(199, 0, 13, 13);
    public static final Sprite FORMED_PRESSED = new Sprite(214, 0, 13, 13);
    public static final Sprite FORMED_ACTIVE = new Sprite(229, 0, 13, 13);

    /** Original preview-options menu row. */
    public static final Sprite MENU = new Sprite(184, 15, 13, 13);
    public static final Sprite MENU_HOVERED = new Sprite(199, 15, 13, 13);
    public static final Sprite MENU_ACTIVE = new Sprite(214, 15, 13, 13);

    /** {@code machineExtraInfo} (:155-159). The original had no "clicked" art because it was not a toggle. */
    public static final Sprite MACHINE_INFO = new Sprite(184, 214, 13, 13);
    public static final Sprite MACHINE_INFO_HOVERED = new Sprite(199, 214, 13, 13);

    /** {@code resetCenter} (:178-183). */
    public static final Sprite RESET_CENTER = new Sprite(184, 229, 13, 13);
    public static final Sprite RESET_CENTER_HOVERED = new Sprite(199, 229, 13, 13);
    public static final Sprite RESET_CENTER_PRESSED = new Sprite(214, 229, 13, 13);

    /** {@code enableCycleReplaceableBlocks} (:127-137). */
    public static final Sprite CYCLE_BLOCKS = new Sprite(184, 105, 13, 13);
    public static final Sprite CYCLE_BLOCKS_HOVERED = new Sprite(199, 105, 13, 13);
    public static final Sprite CYCLE_BLOCKS_PRESSED = new Sprite(214, 105, 13, 13);
    public static final Sprite CYCLE_BLOCKS_ACTIVE = new Sprite(229, 105, 13, 13);

    /** {@code toggleLayerRender} (:110-118): 3D preview ↔ slice preview. */
    public static final Sprite LAYER_TOGGLE = new Sprite(184, 30, 13, 13);
    public static final Sprite LAYER_TOGGLE_HOVERED = new Sprite(199, 30, 13, 13);
    public static final Sprite LAYER_TOGGLE_PRESSED = new Sprite(214, 30, 13, 13);
    public static final Sprite LAYER_TOGGLE_ACTIVE = new Sprite(229, 30, 13, 13);

    /**
     * {@code dynamicPatternPlus} (:137-146) 与 {@code dynamicPatternSubtract} (:147-156)：
     * 增减动态结构长度的两个按钮，只在机器真的有动态结构时才出现在按钮条上。
     *
     * <p>坐标是旧版自己的 {@code setTexture(184, 60)} / {@code (184, 75)} 加 15 的两级偏移，
     * 而本项目的 {@code guiblueprint_new.png} 与旧版**逐字节相同**（6961 字节，SHA-256 一致），
     * 所以这三组 UV 是照抄而不是估的。
     */
    public static final Sprite DYNAMIC_PLUS = new Sprite(184, 60, 13, 13);
    public static final Sprite DYNAMIC_PLUS_HOVERED = new Sprite(199, 60, 13, 13);
    public static final Sprite DYNAMIC_PLUS_PRESSED = new Sprite(214, 60, 13, 13);
    public static final Sprite DYNAMIC_MINUS = new Sprite(184, 75, 13, 13);
    public static final Sprite DYNAMIC_MINUS_HOVERED = new Sprite(199, 75, 13, 13);
    public static final Sprite DYNAMIC_MINUS_PRESSED = new Sprite(214, 75, 13, 13);

    // ----- 9x9 layer arrows and the 9x90 track, from LayerRenderScrollbar ----------------------------------

    public static final Sprite LAYER_UP = new Sprite(184, 121, 9, 9);
    public static final Sprite LAYER_UP_HOVERED = new Sprite(195, 121, 9, 9);
    public static final Sprite LAYER_UP_PRESSED = new Sprite(206, 121, 9, 9);
    public static final Sprite LAYER_DOWN = new Sprite(184, 132, 9, 9);
    public static final Sprite LAYER_DOWN_HOVERED = new Sprite(195, 132, 9, 9);
    public static final Sprite LAYER_DOWN_PRESSED = new Sprite(206, 132, 9, 9);

    /** The scrollbar background the original drew itself, {@code drawScrollbarBg} (:102-110). */
    public static final Sprite LAYER_TRACK = new Sprite(244, 0, 9, 90);
    /** The scrollbar thumb, {@code scrollbar.getScroll()} (:62-66). */
    public static final Sprite LAYER_THUMB = new Sprite(184, 158, 7, 15);
    public static final Sprite LAYER_THUMB_HOVERED = new Sprite(193, 158, 7, 15);
    public static final Sprite LAYER_THUMB_PRESSED = new Sprite(202, 158, 7, 15);

    // ----- ingredient grid ---------------------------------------------------------------------------------

    /** The 18×18 slot {@code IngredientList} drew for every item and fluid ({@code :60}, {@code :72}). */
    public static final Sprite INGREDIENT_SLOT = new Sprite(184, 194, 18, 18);
    static final Sprite COMPONENT_THUMB = new Sprite(184, 143, PreviewLayout.COMPONENT_TRACK_WIDTH, PreviewLayout.COMPONENT_THUMB_HEIGHT);
    static final Sprite COMPONENT_THUMB_HOVERED = new Sprite(194, 143, PreviewLayout.COMPONENT_TRACK_WIDTH, PreviewLayout.COMPONENT_THUMB_HEIGHT);
    static final Sprite COMPONENT_THUMB_PRESSED = new Sprite(204, 143, PreviewLayout.COMPONENT_TRACK_WIDTH, PreviewLayout.COMPONENT_THUMB_HEIGHT);

    private PreviewAtlas() {
    }

    /** A source rectangle in the panel texture, drawn at its own size. */
    public record Sprite(int u, int v, int width, int height) {

        /** Blits this sprite at panel coordinates {@code (x, y)}, which the caller has already offset. */
        public void draw(GuiGraphics graphics, int x, int y) {
            graphics.blit(TEXTURE, x, y, this.u, this.v, this.width, this.height);
        }
    }
}
