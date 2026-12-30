package com.tunwell.buildcapture.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tunwell.buildcapture.capture.PlacementMode;
import com.tunwell.buildcapture.capture.StructureCatalog;
import com.tunwell.buildcapture.core.LibraryView;
import com.tunwell.buildcapture.network.ModNetwork;
import com.tunwell.buildcapture.network.StructureActionPacket;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The structure browser: search, place with a preview, import an .nbt file,
 * delete, and open the shared library folder.
 */
@OnlyIn(Dist.CLIENT)
public final class CaptureScreen extends Screen {
    private static final int PANEL_WIDTH = 468;
    private static final int PANEL_HEIGHT = 374;
    private static final int ROW_HEIGHT = 18;
    private static final int BG = 0xF5111D29;
    private static final int BORDER = 0xFF354F60;
    private static final int ROW_HOVER = 0x30FFFFFF;
    private static final int ROW_SELECTED = 0x604A90D9;
    private static final int TEXT = 0xFFFFFF;
    private static final int TEXT_DIM = 0xA0A0A0;

    private final List<StructureCatalog.Entry> rows = new ArrayList<>();
    private final Map<Block, Block> changes = new HashMap<>();
    private boolean grid = true;
    private int columns;
    private int cellHeight;
    private Button paletteButton;

    private TextFieldWidget searchField;
    private Button placeButton;
    private Button blueprintButton;
    private Button rotateButton;
    private Button importButton;
    private Button deleteButton;
    private Button folderButton;
    private Button undoButton;
    private Button unplaceButton;
    private Button historyButton;
    private Button favoriteButton;
    private Button renameButton;
    private Button browseFolderButton;
    private Button sortButton;
    private PlacementMode mode = PlacementMode.INCLUDE_AIR;

    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int listLeft;
    private int listTop;
    private int listWidth;
    private int listHeight;
    private int visibleRows;

    private String filter = "";
    private int scroll;
    private int appliedVersion = -1;
    @Nullable private String pendingRenamedSelection;
    private boolean requested;
    @Nullable
    private String selectedId;
    private int rotationSteps;
    @Nullable
    private String pendingDelete;
    private long pendingDeleteAt;
    private long lastClickAt;
    @Nullable
    private String lastClickId;

    private CaptureScreen() {
        super(new TranslationTextComponent("buildcapture.capture.gui.title"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new CaptureScreen());
    }

    @Override
    protected void init() {
        BrowserPreferences.activate();
        grid = BrowserPreferences.grid;
        panelWidth = Math.min(this.width - 8, PANEL_WIDTH);
        panelHeight = Math.min(this.height - 8, PANEL_HEIGHT);
        left = (this.width - panelWidth) / 2;
        top = (this.height - panelHeight) / 2;

        int inner = panelWidth - 16;
        listLeft = left + 8;
        listWidth = inner;
        listTop = top + 60;

        int statusY = top + panelHeight - 14;
        int bottom2 = statusY - 4 - 18;
        int middle = bottom2 - 20;
        int bottom1 = middle - 20;
        listHeight = Math.max(ROW_HEIGHT, bottom1 - 6 - listTop);
        layoutEntries();

        int searchWidth = inner - 222;
        searchField = new TextFieldWidget(this.font, left + 8, top + 18, searchWidth, 18,
                new TranslationTextComponent("buildcapture.capture.gui.search"));
        searchField.setMaxLength(64);
        searchField.setValue(filter);
        searchField.setSuggestion(filter.isEmpty() ? new TranslationTextComponent("buildcapture.capture.gui.search").getString() : null);
        searchField.setResponder(text -> {
            filter = text == null ? "" : text;
            searchField.setSuggestion(filter.isEmpty() ? new TranslationTextComponent("buildcapture.capture.gui.search").getString() : null);
            scroll = 0;
            rebuild();
        });
        addButton(searchField);

        addButton(new Button(listLeft + searchWidth + 6, top + 18, 54, 18, viewLabel(), button -> {
            grid = !grid;
            BrowserPreferences.grid = grid;
            BrowserPreferences.save();
            layoutEntries();
            scroll = Math.max(0, rows.indexOf(selected()) / columns);
            clampScroll();
            button.setMessage(viewLabel());
        }));

        favoriteButton = addButton(new Button(listLeft, top + 38, 24, 18,
                new StringTextComponent("☆"), button -> toggleFavorite()));
        addButton(new Button(listLeft + 28, top + 38, 78, 18, favoritesLabel(), button -> {
            BrowserPreferences.favoritesOnly = !BrowserPreferences.favoritesOnly;
            BrowserPreferences.save();
            button.setMessage(favoritesLabel());
            scroll = 0;
            rebuild();
        }));
        sortButton = addButton(new Button(listLeft + 110, top + 38, 94, 18, sortLabel(), button -> {
            BrowserPreferences.sort = BrowserPreferences.sort.next();
            BrowserPreferences.save();
            button.setMessage(sortLabel());
            scroll = 0;
            rebuild();
        }));
        browseFolderButton = addButton(new Button(listLeft + 208, top + 38, inner - 208, 18,
                folderLabel(), button -> minecraft.setScreen(new LibraryFolderScreen(this))));
        addButton(new Button(listLeft + searchWidth + 64, top + 18, 70, 18,
                new TranslationTextComponent("buildcapture.capture.gui.refresh"),
                button -> {
                    Thumbnails.clear();
                    ModNetwork.CHANNEL.sendToServer(StructureActionPacket.list());
                }));
        blueprintButton = addButton(new Button(listLeft + inner - 84, top + 18, 84, 18,
                new TranslationTextComponent(LiveBlueprint.current() == null
                        ? "buildcapture.plan.start" : "buildcapture.plan.manage"), button -> {
            if (LiveBlueprint.current() != null) {
                minecraft.setScreen(new BlueprintScreen(this, LiveBlueprint.current()));
            } else {
                previewSelected(true);
            }
        }));

        int buttonWidth = (inner - 12) / 4;
        placeButton = addButton(new Button(left + 8, bottom1, buttonWidth, 18,
                new TranslationTextComponent("buildcapture.capture.gui.place"),
                button -> previewSelected(false)));
        rotateButton = addButton(new Button(left + 8 + buttonWidth + 4, bottom1,
                buttonWidth, 18, rotateLabel(), button -> {
            rotationSteps = (rotationSteps + 1) % 4;
            button.setMessage(rotateLabel());
        }));
        addButton(new Button(listLeft + (buttonWidth + 4) * 2, bottom1, buttonWidth, 18,
                airLabel(), button -> {
            mode = mode.next();
            button.setMessage(airLabel());
        }));
        paletteButton = addButton(new Button(listLeft + (buttonWidth + 4) * 3, bottom1,
                buttonWidth, 18, paletteLabel(), button -> {
                    if (selectedId != null) minecraft.setScreen(new PaletteScreen(this, selectedId, changes));
                }));

        historyButton = addButton(new Button(listLeft, middle, buttonWidth, 18,
                new TranslationTextComponent("buildcapture.capture.gui.history"), button -> {
            if (selectedId != null) {
                ModNetwork.CHANNEL.sendToServer(StructureActionPacket.history(selectedId));
            }
        }));
        renameButton = addButton(new Button(listLeft + buttonWidth + 4, middle, buttonWidth, 18,
                new TranslationTextComponent(buttonWidth < 90 ? "buildcapture.browser.rename_short"
                        : "buildcapture.browser.rename"), button -> {
            if (selectedId != null) minecraft.setScreen(new RenameStructureScreen(this, selectedId));
        }));
        undoButton = addButton(new Button(listLeft + (buttonWidth + 4) * 2, middle, buttonWidth, 18,
                new TranslationTextComponent("buildcapture.capture.gui.undo"),
                button -> ModNetwork.CHANNEL.sendToServer(StructureActionPacket.undo())));
        unplaceButton = addButton(new Button(listLeft + (buttonWidth + 4) * 3, middle, buttonWidth, 18,
                new TranslationTextComponent("buildcapture.browser.undo", ClientStructureList.undoDepth()),
                button -> ModNetwork.CHANNEL.sendToServer(StructureActionPacket.unplace())));

        int closeWidth = 54;
        importButton = addButton(new Button(listLeft, bottom2, 72, 18,
                new TranslationTextComponent("buildcapture.capture.gui.import"),
                button -> ImportUploader.openFileDialog()));
        folderButton = addButton(new Button(listLeft + 76, bottom2, inner - 72 - 60 - closeWidth - 12, 18,
                new TranslationTextComponent(panelWidth < 400 ? "buildcapture.browser.open_folder_short"
                        : "buildcapture.capture.gui.folder"),
                button -> openFolder()));
        deleteButton = addButton(new Button(listLeft + inner - closeWidth - 64, bottom2, 60, 18,
                new TranslationTextComponent("buildcapture.capture.gui.delete"), button -> deleteSelected()));
        addButton(new Button(left + 8 + inner - closeWidth, bottom2, closeWidth, 18,
                new TranslationTextComponent("buildcapture.capture.gui.close"),
                button -> onClose()));

        folderButton.active = isLibraryDirectory(ClientStructureList.libraryPath());
        rebuild();
        tick();
        if (!requested) {
            requested = true;
            ModNetwork.CHANNEL.sendToServer(StructureActionPacket.list());
        }
    }

    private void layoutEntries() {
        columns = grid ? Math.max(1, listWidth / 89) : 1;
        visibleRows = Math.max(1, listHeight / (grid ? 63 : ROW_HEIGHT));
        cellHeight = grid ? listHeight / visibleRows : ROW_HEIGHT;
    }

    private ITextComponent viewLabel() {
        return new TranslationTextComponent(grid ? "buildcapture.capture.gui.list_view" : "buildcapture.capture.gui.grid_view");
    }

    private ITextComponent favoritesLabel() {
        return new TranslationTextComponent(BrowserPreferences.favoritesOnly
                ? "buildcapture.browser.favorites" : "buildcapture.browser.all");
    }

    private ITextComponent sortLabel() {
        return new TranslationTextComponent("buildcapture.browser.sort." + BrowserPreferences.sort.name().toLowerCase(Locale.ROOT));
    }

    private ITextComponent folderLabel() {
        String folder = BrowserPreferences.folder;
        return folder.isEmpty() ? new TranslationTextComponent("buildcapture.browser.folders")
                : new StringTextComponent(font.plainSubstrByWidth(folder, Math.max(20, listWidth - 220)));
    }

    void chooseFolder(String folder) {
        BrowserPreferences.folder = folder;
        BrowserPreferences.save();
        scroll = 0;
    }

    private void toggleFavorite() {
        if (selectedId == null) return;
        if (!BrowserPreferences.favorites.remove(selectedId)) {
            if (BrowserPreferences.favorites.size() >= 4096) return;
            BrowserPreferences.favorites.add(selectedId);
        }
        BrowserPreferences.save();
        rebuild();
    }

    public static void renamed(String from, String to) {
        BrowserPreferences.activate();
        if (BrowserPreferences.favorites.remove(from)) {
            BrowserPreferences.favorites.add(to);
            BrowserPreferences.save();
        }
        if (from.equals(PlacementPreview.id())) PlacementPreview.stop();
        Thumbnails.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CaptureScreen) {
            CaptureScreen screen = (CaptureScreen) mc.screen;
            if (from.equals(screen.selectedId)) {
                screen.pendingRenamedSelection = to;
                screen.selectedId = null;
                screen.changes.clear();
                screen.paletteButton.setMessage(screen.paletteLabel());
                screen.filter = "";
                screen.searchField.setValue("");
                screen.chooseFolder("");
                screen.browseFolderButton.setMessage(screen.folderLabel());
            }
        }
    }

    private ITextComponent paletteLabel() {
        return new TranslationTextComponent("buildcapture.palette.title")
                .append(changes.isEmpty() ? "" : " (" + changes.size() + ")");
    }

    void applyPalette(Map<Block, Block> replacements) {
        changes.clear();
        changes.putAll(replacements);
    }

    private ITextComponent airLabel() {
        return new TranslationTextComponent(mode.key);
    }

    public void showHistory(String id, List<String> world, List<String> library) {
        if (id.equals(selectedId)) {
            minecraft.setScreen(new HistoryScreen(this, id, world, library));
        }
    }

    private ITextComponent rotateLabel() {
        return new TranslationTextComponent("buildcapture.capture.gui.rotate", rotationSteps * 90);
    }

    @Override
    public void tick() {
        searchField.tick();
        if (appliedVersion != ClientStructureList.version()) {
            appliedVersion = ClientStructureList.version();
            folderButton.active = isLibraryDirectory(ClientStructureList.libraryPath());
            if (pendingRenamedSelection != null) {
                selectedId = pendingRenamedSelection;
                pendingRenamedSelection = null;
            }
            rebuild();
        }
        if (grid) {
            int end = Math.min(rows.size(), (scroll + visibleRows) * columns);
            for (int i = scroll * columns; i < end; i++) {
                StructureCatalog.Entry card = rows.get(i);
                if (card.size().getX() > 0) Thumbnails.request(card);
            }
        }
        if (pendingDelete != null && Util.getMillis() - pendingDeleteAt > 4000L) {
            pendingDelete = null;
            deleteButton.setMessage(
                    new TranslationTextComponent("buildcapture.capture.gui.delete"));
        }
        StructureCatalog.Entry entry = selected();
        placeButton.active = entry != null && entry.size().getX() > 0;
        paletteButton.active = placeButton.active;
        blueprintButton.active = LiveBlueprint.current() != null || placeButton.active;
        deleteButton.active = entry != null;
        historyButton.active = entry != null;
        undoButton.active = ClientStructureList.canUndo();
        unplaceButton.active = ClientStructureList.canUnplace();
        unplaceButton.setMessage(new TranslationTextComponent("buildcapture.browser.undo", ClientStructureList.undoDepth()));
        renameButton.active = entry != null;
        favoriteButton.active = entry != null;
        favoriteButton.setMessage(new StringTextComponent(selectedId != null
                && BrowserPreferences.favorites.contains(selectedId) ? "★" : "☆"));
    }

    private static boolean isLibraryDirectory(String path) {
        if (path.isEmpty()) {
            return false;
        }
        try {
            return Files.isDirectory(Paths.get(path));
        } catch (InvalidPathException exception) {
            // A server on another OS can send a path this client cannot parse.
            return false;
        }
    }

    private void rebuild() {
        rows.clear();
        rows.addAll(LibraryView.filter(ClientStructureList.entries(), filter, BrowserPreferences.folder,
                BrowserPreferences.favorites, BrowserPreferences.favoritesOnly, BrowserPreferences.sort));
        if (selectedId != null && selected() == null) {
            selectedId = null;
            changes.clear();
            paletteButton.setMessage(paletteLabel());
        }
        clampScroll();
    }

    private void clampScroll() {
        int maximum = Math.max(0, (rows.size() + columns - 1) / columns - visibleRows);
        scroll = Math.max(0, Math.min(scroll, maximum));
    }

    @Nullable
    private StructureCatalog.Entry selected() {
        if (selectedId == null) {
            return null;
        }
        for (StructureCatalog.Entry entry : rows) {
            if (entry.id().toString().equals(selectedId)) {
                return entry;
            }
        }
        return null;
    }

    private void select(StructureCatalog.Entry entry) {
        if (!entry.id().toString().equals(selectedId)) {
            changes.clear();
            paletteButton.setMessage(paletteLabel());
            pendingDelete = null;
            deleteButton.setMessage(new TranslationTextComponent("buildcapture.capture.gui.delete"));
        }
        selectedId = entry.id().toString();
        long now = Util.getMillis();
        boolean doubleClick = entry.id().toString().equals(lastClickId)
                && now - lastClickAt < 400L;
        lastClickId = entry.id().toString();
        lastClickAt = now;
        if (doubleClick) {
            previewSelected(false);
        }
    }

    private void previewSelected(boolean blueprint) {
        StructureCatalog.Entry entry = selected();
        if (entry == null) {
            return;
        }
        if (entry.size().getX() <= 0) {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.displayClientMessage(new TranslationTextComponent(
                        "buildcapture.capture.unreadable", entry.id().toString()), false);
            }
            return;
        }
        PlacementPreview.start(entry, rotationSteps, mode, blueprint, changes);
        onClose();
    }

    private void deleteSelected() {
        StructureCatalog.Entry entry = selected();
        if (entry == null) {
            return;
        }
        String id = entry.id().toString();
        long now = Util.getMillis();
        boolean confirmed = id.equals(pendingDelete) && now - pendingDeleteAt <= 4000L;
        if (!confirmed) {
            pendingDelete = id;
            pendingDeleteAt = now;
            deleteButton.setMessage(
                    new TranslationTextComponent("buildcapture.capture.gui.delete_confirm"));
            return;
        }
        pendingDelete = null;
        deleteButton.setMessage(new TranslationTextComponent("buildcapture.capture.gui.delete"));
        ModNetwork.CHANNEL.sendToServer(StructureActionPacket.delete(id));
    }

    private void openFolder() {
        String path = ClientStructureList.libraryPath();
        if (path.isEmpty()) {
            return;
        }
        Util.getPlatform().openFile(new File(path));
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        renderBackground(matrixStack);
        rect(matrixStack, left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, BORDER);
        rect(matrixStack, left, top, left + panelWidth, top + panelHeight, BG);
        fill(matrixStack, left, top, left + panelWidth, top + 2, 0xFF5DE8FF);

        String title = this.title.getString();
        this.font.drawShadow(matrixStack, title,
                left + (panelWidth - this.font.width(title)) / 2.0F, top + 7.0F, 0x5DE8FF);

        if (grid && !rows.isEmpty()) renderCards(matrixStack, mouseX, mouseY);
        else renderRows(matrixStack, mouseX, mouseY);
        int rowCount = (rows.size() + columns - 1) / columns;
        if (rowCount > visibleRows) {
            int bar = listTop + scroll * listHeight / rowCount;
            fill(matrixStack, listLeft + listWidth + 2, bar, listLeft + listWidth + 4,
                    bar + Math.max(2, visibleRows * listHeight / rowCount), 0xFF5DE8FF);
        }

        String status = statusText();
        this.font.drawShadow(matrixStack, this.font.plainSubstrByWidth(status, listWidth),
                listLeft, top + panelHeight - 13.0F, TEXT_DIM);

        super.render(matrixStack, mouseX, mouseY, partialTicks);
        if (favoriteButton.isHovered()) {
            renderTooltip(matrixStack, new TranslationTextComponent("buildcapture.browser.favorite_hint"), mouseX, mouseY);
        } else if (browseFolderButton.isHovered()) {
            renderTooltip(matrixStack, new TranslationTextComponent("buildcapture.browser.folder_hint"), mouseX, mouseY);
        } else if (sortButton.isHovered()) {
            renderTooltip(matrixStack, new TranslationTextComponent("buildcapture.browser.sort_hint"), mouseX, mouseY);
        } else if (renameButton.isHovered()) {
            renderTooltip(matrixStack, new TranslationTextComponent("buildcapture.browser.rename_title"), mouseX, mouseY);
        }
        int hovered = entryAt(mouseX, mouseY);
        if (grid && hovered >= 0) {
            StructureCatalog.Entry entry = rows.get(hovered);
            renderTooltip(matrixStack, new StringTextComponent(entry.id() + "  " + kilobytes(entry.bytes())), mouseX, mouseY);
        }
    }

    private int entryAt(double x, double y) {
        if (x < listLeft || x >= listLeft + listWidth || y < listTop || y >= listTop + cellHeight * visibleRows) return -1;
        int column = (int) ((x - listLeft) * columns / listWidth);
        int index = (scroll + (int) ((y - listTop) / cellHeight)) * columns + column;
        return index < rows.size() ? index : -1;
    }

    private void renderCards(MatrixStack stack, int mouseX, int mouseY) {
        int hover = entryAt(mouseX, mouseY);
        for (int cell = 0; cell < visibleRows * columns; cell++) {
            int index = scroll * columns + cell;
            if (index >= rows.size()) break;
            StructureCatalog.Entry entry = rows.get(index);
            int x = listLeft + cell % columns * listWidth / columns;
            int y = listTop + cell / columns * cellHeight;
            int w = listWidth / columns - 3;
            int h = cellHeight - 3;
            String id = entry.id().toString();
            boolean selected = id.equals(selectedId);
            fill(stack, x, y, x + w, y + h, selected ? 0xFF5DE8FF : index == hover ? 0xFF8FB0C4 : 0xFF2C455B);
            fill(stack, x + 1, y + 1, x + w - 1, y + h - 1, selected ? 0xFF1F4058 : 0xFF192D3D);
            int side = Math.min(w - 6, h - 25);
            int center = x + w / 2;
            String key = Thumbnails.key(entry);
            if (!Thumbnails.draw(stack, key, center - side / 2, y + 2, side)) {
                String label = entry.size().getX() == 0 ? "!" : Thumbnails.loaded(key) ? "—" : "···";
                drawCenteredString(stack, font, label, center, y + side / 2, TEXT_DIM);
            }
            int dot = entry.inWorld() && entry.inLibrary() ? 0xFF4CC38A : entry.inWorld() ? 0xFF5AA9E6 : 0xFFE0C341;
            fill(stack, x + 4, y + 4, x + 8, y + 8, dot);
            if (BrowserPreferences.favorites.contains(id)) font.drawShadow(stack, "★", x + w - 12, y + 3, 0xFFD75E);
            String name = entry.id().getNamespace().equals("buildcapture") ? entry.id().getPath() : id;
            drawCenteredString(stack, font, font.plainSubstrByWidth(name, w - 6), center, y + h - 21, selected ? 0x5DE8FF : TEXT);
            BlockPos size = entry.size();
            String dimensions = size.getX() > 0 ? size.getX() + "×" + size.getY() + "×" + size.getZ()
                    : new TranslationTextComponent("buildcapture.capture.gui.unreadable").getString();
            drawCenteredString(stack, font, font.plainSubstrByWidth(dimensions, w - 6), center, y + h - 11, 0xADC2CD);
        }
    }

    private void renderRows(MatrixStack matrixStack, int mouseX, int mouseY) {
        if (rows.isEmpty()) {
            String empty = new TranslationTextComponent(
                    "buildcapture.capture.gui.empty").getString();
            this.font.drawShadow(matrixStack, empty, listLeft + 4.0F, listTop + 4.0F, TEXT_DIM);
            return;
        }
        for (int row = 0; row < visibleRows; row++) {
            int index = scroll + row;
            if (index >= rows.size()) {
                break;
            }
            StructureCatalog.Entry entry = rows.get(index);
            int rowY = listTop + row * ROW_HEIGHT;
            boolean hovered = mouseX >= listLeft && mouseX < listLeft + listWidth
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            if (entry.id().toString().equals(selectedId)) {
                rect(matrixStack, listLeft, rowY, listLeft + listWidth, rowY + ROW_HEIGHT - 1,
                        ROW_SELECTED);
            } else if (hovered) {
                rect(matrixStack, listLeft, rowY, listLeft + listWidth, rowY + ROW_HEIGHT - 1,
                        ROW_HOVER);
            }

            BlockPos size = entry.size();
            String meta = size.getX() > 0
                    ? size.getX() + "x" + size.getY() + "x" + size.getZ()
                            + "  " + kilobytes(entry.bytes())
                    : new TranslationTextComponent("buildcapture.capture.gui.unreadable")
                            .getString();
            int metaWidth = this.font.width(meta);
            String id = this.font.plainSubstrByWidth((BrowserPreferences.favorites.contains(entry.name()) ? "★ " : "") + entry.id(),
                    Math.max(24, listWidth - metaWidth - 26));
            this.font.drawShadow(matrixStack, id, listLeft + 12.0F, rowY + 5.0F, TEXT);
            this.font.drawShadow(matrixStack, meta,
                    listLeft + listWidth - 4 - metaWidth, rowY + 5.0F, TEXT_DIM);

            int dot = entry.inWorld() && entry.inLibrary() ? 0xFF4CC38A
                    : entry.inWorld() ? 0xFF5AA9E6 : 0xFFE0C341;
            rect(matrixStack, listLeft + 4, rowY + 7, listLeft + 8, rowY + 11, dot);
        }
    }

    private String statusText() {
        if (ClientStructureList.total() > ClientStructureList.entries().size()) {
            return new TranslationTextComponent("buildcapture.browser.truncated", ClientStructureList.entries().size(),
                    ClientStructureList.total()).getString();
        }
        double progress = ImportUploader.progress();
        if (progress >= 0.0D) {
            return new TranslationTextComponent("buildcapture.capture.gui.uploading",
                    ImportUploader.currentName(), (int) Math.round(progress * 100.0D))
                    .getString();
        }
        if (pendingDelete != null) {
            return new TranslationTextComponent("buildcapture.capture.gui.delete_wait",
                    pendingDelete).getString();
        }
        StructureCatalog.Entry entry = selected();
        if (entry == null) {
            return new TranslationTextComponent("buildcapture.capture.gui.hint").getString();
        }
        BlockPos size = entry.size();
        return new TranslationTextComponent("buildcapture.capture.gui.selected",
                entry.id().toString(), size.getX(), size.getY(), size.getZ(),
                entry.inWorld() ? new TranslationTextComponent(
                        "buildcapture.capture.gui.world").getString()
                        : new TranslationTextComponent(
                                "buildcapture.capture.gui.library").getString()).getString();
    }

    private static String kilobytes(long bytes) {
        if (bytes < 1024L) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024L) {
            return (bytes + 1023L) / 1024L + " KB";
        }
        return (bytes + 1024L * 1024L - 1) / (1024L * 1024L) + " MB";
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = entryAt(mouseX, mouseY);
        if (button == 0 && index >= 0) {
            select(rows.get(index));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!rows.isEmpty() && delta != 0.0D) {
            scroll -= (int) Math.signum(delta);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(null);
        }
    }

    /** Solid rectangle helper, so the screen does not depend on GuiScreen internals. */
    private static void rect(MatrixStack matrixStack, int x1, int y1, int x2, int y2, int color) {
        float alpha = (color >> 24 & 255) / 255.0F;
        float red = (color >> 16 & 255) / 255.0F;
        float green = (color >> 8 & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;

        Matrix4f matrix = matrixStack.last().pose();
        RenderSystem.disableTexture();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        buffer.vertex(matrix, x1, y2, 0.0F).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, x2, y2, 0.0F).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, x2, y1, 0.0F).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, x1, y1, 0.0F).color(red, green, blue, alpha).endVertex();
        tessellator.end();
        RenderSystem.enableTexture();
        RenderSystem.disableBlend();
    }
}
