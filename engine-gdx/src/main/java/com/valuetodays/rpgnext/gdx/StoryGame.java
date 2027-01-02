package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.content.MapObjectCatalog;
import com.valuetodays.rpgnext.core.content.SceneEnvironment;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.GameMessage;
import java.util.ArrayList;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.EventDefinition.ShowProp;
import com.valuetodays.rpgnext.core.event.EventDefinition.TaskHint;
import com.valuetodays.rpgnext.core.event.TaskInteractionMarkers;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import com.valuetodays.rpgnext.core.content.SaveFile;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import com.valuetodays.rpgnext.core.MovementConfig;

/** P01 playable prologue presentation. Simple original shapes are temporary art, not final assets. */
public final class StoryGame extends ApplicationAdapter {
    private static final float WIDTH = 960;
    private static final float HEIGHT = 540;
    private static final Color SHOP_GLOW = Color.valueOf("b9adf0");
    private static final Color SHOP_READY = Color.valueOf("e5dcff");
    private static final Color SHOP_LABEL = Color.valueOf("302744");
    private static final Color RESOURCE_PANEL = Color.valueOf("172c30");
    private final ResourceFeedbackPlayback resourceFeedback = new ResourceFeedbackPlayback();
    private final BattleReturnInput battleReturn = new BattleReturnInput();
    private final List<GameMessage> frameMessages = new ArrayList<>();
    private boolean isolatedRewrite;
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT);
    private final ExplorationCamera explorationCamera = new ExplorationCamera();
    private ExplorationCamera openingCamera;
    private OpeningPlan openingPlan;
    private final GlyphLayout propMeasure = new GlyphLayout();
    private final GlyphLayout dialogueTextLayout = new GlyphLayout();
    private final GlyphLayout equipmentTextLayout = new GlyphLayout();
    private OpeningCinematic openingCinematic;
    private OrthographicCamera mapCamera;
    private final DoubleSupplier dpiScale;
    private GameSession session;
    private SpriteBatch batch;
    private Texture pixel;
    private BitmapFont font;
    private StoryArtPlan artPlan;
    private StoryArt art;
    private ActorSpriteArt actorArt;
    private BattleEffectArt battleEffectArt;
    private BattleActorArt battleActorArt;
    private StaticImageArt staticImageArt;
    private double battleVisualSeconds;
    private TiledAtlasArt tiledArt;
    private ChapterOneTiledMaps chapterMaps;
    private Map<String, List<ChapterPortals.Marker>> portals = Map.of();
    private float portalAngle;
    private double weatherElapsed;
    private StoryAudio audio;
    private BattlePlayback playback;
    private float sceneFade;
    private float endingElapsed;
    private float ambienceVolume;
    private final Color screenOverlay = new Color();
    private final boolean desktopSmoke;
    private final Path contentDirectory;
    private final IsolatedStoryRun isolatedRun;
    private final Supplier<MovementConfig> manualTiming;
    private int smokeFrames;
    private boolean smokePassed;
    private boolean smokeDisposed;
    private int smokeKey = -1;
    private String smokeRevision;
    private String smokeAudio;
    private Path smokeEvidenceDirectory;
    private float fontScale;
    private String startupError;
    private int itemCursor;
    private int storyItemCursor;
    private boolean storyItemsView;
    private int itemTarget;
    private int menuCursor;
    private int characterCursor;
    private int slotCursor;
    private int gearCursor;
    private boolean choosingGear;
    private boolean illustrationView;
    private int subCursor;
    private MenuPage menuPage = MenuPage.MAIN;
    private enum MenuPage { MAIN, CHARACTERS, SETTINGS, SAVE, EXIT }
    private static final List<String> MENU_ENTRIES = List.of("人物", "物品", "设置", "存档", "退出");
    private int shopCursor;
    private String tradeMessage = "";
    private String saveMessage = "";
    private boolean autoPending;
    private Path saveDirectory;

    public StoryGame(DoubleSupplier dpiScale) {
        this(dpiScale, false);
    }

    public StoryGame(DoubleSupplier dpiScale, boolean desktopSmoke) {
        this(dpiScale, desktopSmoke, null);
    }

    public StoryGame(DoubleSupplier dpiScale, boolean desktopSmoke, Path contentDirectory) {
        this(dpiScale, desktopSmoke, contentDirectory, null, () -> null);
    }

    /** Package-private development presentation seam; no production launcher option. */
    StoryGame(DoubleSupplier dpiScale, IsolatedStoryRun isolatedRun) {
        this(dpiScale, false, null, java.util.Objects.requireNonNull(isolatedRun), () -> null);
    }

    static StoryGame development(DoubleSupplier dpiScale, Path contentDirectory, IsolatedStoryRun room,
                                 Supplier<MovementConfig> manualTiming) {
        return new StoryGame(dpiScale, false, contentDirectory, room, manualTiming);
    }

    private StoryGame(DoubleSupplier dpiScale, boolean desktopSmoke, Path contentDirectory,
                      IsolatedStoryRun isolatedRun, Supplier<MovementConfig> manualTiming) {
        this.manualTiming = java.util.Objects.requireNonNull(manualTiming);
        this.dpiScale = java.util.Objects.requireNonNull(dpiScale);
        this.desktopSmoke = desktopSmoke;
        this.contentDirectory = contentDirectory;
        this.isolatedRun = isolatedRun;
        if (isolatedRun != null) {
            saveDirectory = isolatedRun.saveDirectory();
        } else if (!desktopSmoke) {
            saveDirectory = Path.of(System.getProperty("user.home"), ".rpg-next", "saves");
        }
    }

    /** Package-private companion to development(), for a desktop host after create(). */
    GameSession liveSession() {
        return startupError == null ? session : null;
    }

    // Actual world center after tracking, neighbor clamping and screen shake.
    float worldCenterX() { return mapCamera.position.x; }
    float worldCenterY() { return mapCamera.position.y; }

    public boolean smokePassed() { return smokePassed && smokeDisposed; }
    public String smokeRevision() { return smokeRevision; }
    public String smokeAudio() { return smokeAudio; }

    /** Headless package check: chapter Tiled data, map content, art mapping and audio. */
    public static String verifyPackagedContent() throws IOException {
        String revision = verifyContent(null);
        BlockoutMapPreviewGame.verifyPackagedMaps();
        return revision;
    }

    /** Same content loader as the real game, without requiring a graphics context. */
    public static String verifyContent(Path contentDirectory) throws IOException {
        var content = StoryContentBundle.load(contentDirectory);
        for (var track : StoryAudioPlan.Track.values()) {
            if (StoryWave.music(track).length <= 44) {
                throw new IllegalStateException("Empty soundtrack");
            }
        }
        System.out.println("CONTENT_CHECK_PASS revision=" + content.manifest().revision()
            + " initialMapName=" + content.chapter().views().get(content.chapter().initialMap()).name()
            + " openingSeconds=" + content.opening().totalSeconds());
        return content.manifest().revision();
    }

    public static void exportContent(Path destination) throws IOException {
        StoryContentBundle.exportBundled(destination);
    }

    @Override public void create() {
        batch = new SpriteBatch();
        mapCamera = new OrthographicCamera(ExplorationCamera.VIEW_WIDTH, ExplorationCamera.VIEW_HEIGHT);
        var p = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        p.setColor(Color.WHITE);
        p.fill();
        pixel = new Texture(p);
        p.dispose();
        try {
            if (desktopSmoke) {
                saveDirectory = Files.createTempDirectory("rpg-next-smoke-saves-");
                String evidence = System.getenv("RPG_NEXT_DESKTOP_EVIDENCE");
                if (evidence != null && !evidence.isBlank()) {
                    smokeEvidenceDirectory = Path.of(evidence).toAbsolutePath();
                    Files.createDirectories(smokeEvidenceDirectory);
                }
            }
            var content = isolatedRun == null ? StoryContentBundle.load(contentDirectory) : isolatedRun.content();
            smokeRevision = content.manifest().revision();
            chapterMaps = content.maps();
            openingPlan = content.opening();
            session = isolatedRun == null ? GameSession.forChapter(content.base(), content.chapter()) : isolatedRun.session();
            portals = content.portals();
            artPlan = content.art();
            art = new StoryArt();
            actorArt = new ActorSpriteArt(content.actorSprites(), artPlan, art);
            battleEffectArt = new BattleEffectArt(content.battleEffects());
            battleActorArt = new BattleActorArt(content.battleActors());
            staticImageArt = new StaticImageArt(content.staticImages());
            tiledArt = new TiledAtlasArt(content.atlases());
            refreshFont();
            audio = new StoryAudio(content.audioAssets());
        } catch (IOException | RuntimeException failure) {
            startupError = "Unable to load game content, Tiled maps, art or Chinese font. See application log.";
            Gdx.app.error("StoryGame", startupError, failure);
            font = new BitmapFont();
        }
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    private void refreshFont() {
        float scale = HudLayout.normalizeScale(dpiScale.getAsDouble());
        if (font == null || fontScale != scale) {
            var next = StoryFont.create(session.content(), session.chapterMapContent(), scale,
                isolatedRun == null ? List.of() : isolatedRun.stations().values().stream()
                    .map(IsolatedStoryRun.Station::label).toList());
            if (font != null) {
                font.dispose();
            }
            font = next;
            fontScale = scale;
        }
    }

    @Override public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            viewport.update(width, height, true);
        }
    }

    private boolean edge(int key) {
        return desktopSmoke ? smokeKey == key : Gdx.input.isKeyJustPressed(key);
    }

    private Direction arrow(boolean pressed) {
        int[] keys = {Keys.LEFT, Keys.RIGHT, Keys.UP, Keys.DOWN};
        Direction[] directions = {Direction.LEFT, Direction.RIGHT, Direction.UP, Direction.DOWN};
        for (int i = 0; i < keys.length; i++) {
            boolean active = pressed || desktopSmoke ? edge(keys[i]) : Gdx.input.isKeyPressed(keys[i]);
            if (active) {
                return directions[i];
            }
        }
        return null;
    }

    private void save(boolean automatic) {
        try {
            SaveFile.write(slot(automatic, true), session.snapshot());
            if (!automatic) {
                saveMessage = "存档成功";
            }
        } catch (IOException | RuntimeException failure) {
            saveMessage = "存档失败";
            Gdx.app.error("Save", saveMessage, failure);
        }
    }

    private Path slot(boolean automatic, boolean writing) {
        return SaveFile.slot(saveDirectory, automatic,
            session.usesStoryVariables(), writing);
    }

    private void load(boolean automatic) {
        try {
            session.restore(SaveFile.read(slot(automatic, false)));
            autoPending = false;
            saveMessage = "";
        } catch (IOException | RuntimeException failure) {
            saveMessage = "读档失败";
            Gdx.app.error("Save", saveMessage, failure);
        }
    }

    private void update() {
        if (isolatedRun != null && edge(Keys.R) && session.mode() == GameSession.Mode.EXPLORING
            && session.canSave()) {
            try {
                session = isolatedRun.reset();
                autoPending = false;
                resourceFeedback.clear();
                saveMessage = "";
                tradeMessage = "";
                playback = null;
                sceneFade = 0;
            } catch (IOException failure) {
                throw new java.io.UncheckedIOException("Unable to reset isolated session", failure);
            }
            return;
        }
        if (edge(Keys.M) && audio != null) {
            audio.toggleMute();
        }
        if (openingCinematic != null) {
            updateOpeningCinematic();
            return;
        }
        switch (session.mode()) {
            case TITLE -> {
                if (edge(Keys.L)) {
                    load(false);
                } else if (edge(Keys.A)) {
                    load(true);
                } else if (edge(Keys.ENTER)) {
                    openingCamera = new ExplorationCamera();
                    openingCinematic = new OpeningCinematic(openingPlan);
                } else if (edge(Keys.Q) || edge(Keys.ESCAPE)) {
                    Gdx.app.exit();
                }
            }
            case PAUSED -> updatePauseMenu();
            case BATTLE -> updateBattle();
            case INVENTORY -> updateInventory();
            case SHOP -> updateShop();
            case ENDING -> {
                if (edge(Keys.ENTER) || edge(Keys.ESCAPE)) {
                    session.leaveEnding();
                }
            }
            case EXPLORING -> {
                boolean choosing = session.runtime().choicePrompt() != null || session.runtime().dialogueChoice() != null;
                if (edge(Keys.ESCAPE) && !choosing) {
                    session.pause();
                    menuPage = MenuPage.MAIN;
                    menuCursor = 0;
                    saveMessage = "";
                    return;
                }
                boolean inDialogue = session.runtime().dialogue() != null || session.runtime().prop() != null;
                boolean skipping = session.runtime().canSkipParallel();
                boolean confirm = (inDialogue || choosing) && (edge(Keys.SPACE) || edge(Keys.ENTER) || edge(Keys.E))
                    || skipping && (edge(Keys.SPACE) || edge(Keys.ENTER));
                confirm = battleReturn.filterConfirm(session, confirm);
                boolean cancel = choosing && edge(Keys.ESCAPE);
                boolean interact = !inDialogue && !choosing && !skipping && edge(Keys.E);
                long beforeLoad = session.runtime().mapLoadId();
                var input = resourceFeedback.explorationInput(
                    new RuntimeCoordinator.Input(arrow(true), arrow(false), interact, confirm, List.of(), cancel),
                    inDialogue || choosing || skipping);
                if (!inDialogue && !choosing && !skipping && !input.blockPlayerControl()) {
                    var timing = manualTiming.get();
                    if (timing != null) {
                        input = input.withManualStepTiming(timing);
                    }
                }
                if (isolatedRun == null) {
                    session.update(Gdx.graphics.getDeltaTime(), input);
                } else {
                    var result = isolatedRun.update(Gdx.graphics.getDeltaTime(), input);
                    isolatedRewrite = result.rebuilt();
                    if (result.message() != null) {
                        frameMessages.add(result.message());
                    }
                }
                if ((!isolatedRewrite && session.runtime().mapLoadId() != beforeLoad) || session.mode() == GameSession.Mode.ENDING) {
                    autoPending = true;
                }
                if (autoPending && session.canSave()) {
                    save(true);
                    autoPending = false;
                }
                if (session.mode() == GameSession.Mode.SHOP) {
                    shopCursor = 0;
                    tradeMessage = "";
                }
            }
        }
    }

    private void updateOpeningCinematic() {
        var update = openingCinematic.advance(Gdx.graphics.getDeltaTime(),
            edge(Keys.ENTER) || edge(Keys.SPACE) || edge(Keys.ESCAPE));
        for (var cue : update.cues()) {
            audio.cue(cue);
        }
        if (update.completed()) {
            openingCinematic = null;
            // Preserve the original game initialization path; the cinematic owns no domain state.
            session.newGame();
            autoPending = false;
            saveMessage = "";
        }
    }

    private int moveCursor(int current, int count) {
        if (edge(Keys.UP)) {
            return Math.floorMod(current - 1, count);
        }
        if (edge(Keys.DOWN)) {
            return Math.floorMod(current + 1, count);
        }
        return current;
    }

    private void updatePauseMenu() {
        if (edge(Keys.ESCAPE)) {
            if (menuPage == MenuPage.CHARACTERS && illustrationView) {
                illustrationView = false;
                return;
            }
            if (menuPage == MenuPage.CHARACTERS && choosingGear) {
                choosingGear = false;
                saveMessage = "";
                return;
            }
            if (menuPage == MenuPage.MAIN) {
                session.resume();
            } else {
                menuPage = MenuPage.MAIN;
                saveMessage = "";
            }
            return;
        }
        boolean confirm = edge(Keys.ENTER) || edge(Keys.SPACE);
        switch (menuPage) {
            case MAIN -> {
                menuCursor = moveCursor(menuCursor, MENU_ENTRIES.size());
                if (!confirm) {
                    return;
                }
                subCursor = 0;
                saveMessage = "";
                switch (menuCursor) {
                    case 0 -> {
                        characterCursor = 0;
                        slotCursor = 0;
                        gearCursor = 0;
                        choosingGear = false;
                        illustrationView = false;
                        menuPage = MenuPage.CHARACTERS;
                    }
                    case 1 -> {
                        session.openInventory();
                        if (session.mode() == GameSession.Mode.INVENTORY) {
                            itemCursor = 0;
                            itemTarget = 0;
                            storyItemsView = false;
                            storyItemCursor = 0;
                            tradeMessage = "";
                        } else {
                            saveMessage = "当前无法使用物品";
                        }
                    }
                    case 2 -> menuPage = MenuPage.SETTINGS;
                    case 3 -> menuPage = MenuPage.SAVE;
                    case 4 -> menuPage = MenuPage.EXIT;
                    default -> throw new IllegalStateException("Invalid menu selection");
                }
            }
            case CHARACTERS -> updateCharacters(confirm);
            case SETTINGS -> {
                if (confirm) {
                    audio.toggleMute();
                }
            }
            case SAVE -> {
                subCursor = moveCursor(subCursor, 3);
                if (confirm) {
                    if (subCursor == 0) {
                        if (session.canSave()) {
                            save(false);
                        } else {
                            saveMessage = "当前无法存档";
                        }
                    } else {
                        load(subCursor == 2);
                    }
                }
            }
            case EXIT -> {
                subCursor = moveCursor(subCursor, 2);
                if (confirm) {
                    if (subCursor == 0) {
                        menuPage = MenuPage.MAIN;
                    } else {
                        Gdx.app.exit();
                    }
                }
            }
        }
    }

    private CharacterState selectedCharacter() {
        return session.party().get(characterCursor);
    }

    private void updateCharacters(boolean confirm) {
        if (choosingGear) {
            var options = ItemPresentation.equipmentActions(session, selectedCharacter().growth().id(), Slot.values()[slotCursor]);
            if (options.isEmpty()) {
                choosingGear = false;
                return;
            }
            gearCursor = moveCursor(Math.min(gearCursor, options.size() - 1), options.size());
            if (confirm) {
                try {
                    session.applyItemOption(options.get(gearCursor));
                    saveMessage = "操作成功";
                } catch (IllegalArgumentException | ArithmeticException | IllegalStateException rejected) {
                    saveMessage = "当前无法更换装备";
                }
                choosingGear = false;
            }
            return;
        }
        if (edge(Keys.LEFT)) {
            characterCursor = Math.floorMod(characterCursor - 1, session.party().size());
            saveMessage = "";
        } else if (edge(Keys.RIGHT)) {
            characterCursor = (characterCursor + 1) % session.party().size();
            saveMessage = "";
        }
        String illustration = artPlan.characterArt().illustration(selectedCharacter().growth().id());
        if (illustrationView) {
            if (edge(Keys.P) || illustration == null) {
                illustrationView = false;
            }
            return;
        }
        if (edge(Keys.P) && illustration != null) {
            illustrationView = true;
            return;
        }
        int nextSlot = moveCursor(slotCursor, Slot.values().length);
        if (nextSlot != slotCursor) {
            slotCursor = nextSlot;
            saveMessage = "";
        }
        if (confirm) {
            var options = ItemPresentation.equipmentActions(session, selectedCharacter().growth().id(), Slot.values()[slotCursor]);
            if (options.isEmpty()) {
                saveMessage = session.canManageEquipment() ? "没有可用装备" : "当前无法更换装备";
            } else {
                choosingGear = true;
                gearCursor = 0;
                saveMessage = "";
            }
        }
    }

    private void updateShop() {
        var options = session.tradeOptions();
        if (edge(Keys.ESCAPE)) {
            session.closeShop();
        } else if (!options.isEmpty()) {
            shopCursor = Math.min(shopCursor, options.size() - 1);
            if (edge(Keys.UP)) {
                shopCursor = Math.floorMod(shopCursor - 1, options.size());
                tradeMessage = "";
            } else if (edge(Keys.DOWN)) {
                shopCursor = (shopCursor + 1) % options.size();
                tradeMessage = "";
            } else if (edge(Keys.ENTER)) {
                var option = options.get(shopCursor);
                try {
                    session.trade(option.itemId(), option.buy(), 1);
                    tradeMessage = "";
                } catch (IllegalArgumentException | ArithmeticException rejected) {
                    tradeMessage = "";
                    frameMessages.add(GameMessage.warn("交易失败：银两、物品不足或超限"));
                }
                shopCursor = Math.min(shopCursor, session.tradeOptions().size() - 1);
            }
        }
    }

    // A missing optional icon keeps the old text position and never becomes an input target.
    private void iconText(String image, String label, float x, float top, float width, Color color) {
        if (image != null) {
            staticImageArt.contain(batch, image, x, top - 28, 32, 32);
            x += 38;
            width -= 38;
        }
        text(label, x, top, width, Align.left, color);
    }

    private void detailIcon(String itemId, float x, float y) {
        String image = artPlan.iconArt().item(itemId);
        if (image != null) {
            staticImageArt.contain(batch, image, x, y, 64, 64);
        }
    }

    private void drawResourceFeedback() {
        boolean shop = session.mode() == GameSession.Mode.SHOP;
        float y = shop ? 65 : 407;
        float height = shop ? 31 : 39;
        for (var row : resourceFeedback.visibleRows()) {
            drawMessage(row, y, height);
            y += shop ? 33 : -41;
        }
    }

    private void drawMessage(ResourceFeedbackPlayback.Row row, float y, float height) {
        var accent = GameMessagePresentation.accent(row.message().level());
        rect(224, y, 512, height, RESOURCE_PANEL);
        rect(224, y, 4, height, accent);
        text(row.body(), 236, y + height - 5, 488, Align.center, accent);
    }

    private void shopScreen() {
        text(session.shop().name() + "  /  银两 " + session.silver(), 24, 510, 912, Align.center, Color.valueOf("eacb92"));
        var options = session.tradeOptions();
        int start = Math.max(0, Math.min(shopCursor - 3, options.size() - 7));
        rect(24, 200, 410, 278, Color.valueOf("172c30"));
        rect(450, 200, 486, 278, Color.valueOf("172c30"));
        for (int i = start; i < Math.min(start + 7, options.size()); i++) {
            var option = options.get(i);
            float top = 458 - (i - start) * 34;
            if (i == shopCursor) {
                rect(36, top - 28, 386, 32, Color.valueOf("395a56"));
            }
            iconText(artPlan.iconArt().item(option.itemId()),
                (option.buy() ? "购买 " : "出售 ") + session.content().inventory().item(option.itemId()).name()
                + "    " + option.price(), 44, top, 370, Color.WHITE);
        }
        if (!options.isEmpty()) {
            var option = options.get(Math.min(shopCursor, options.size() - 1));
            var item = session.content().inventory().item(option.itemId());
            text(item.name(), 468, 452, 370, Align.left, Color.valueOf("eacb92"));
            text(ItemPresentation.shopQuantity(option.price(), session.bag().count(item.id())),
                468, 414, 370, Align.left, Color.WHITE);
            itemDetails(item, 468, 382, 26);
            detailIcon(item.id(), 854, 405);
        }
        text("上下选择  Enter 交易一件  Esc 离开", 44, 49, 872, Align.left, Color.LIGHT_GRAY);
    }

    private void itemDetails(com.valuetodays.rpgnext.core.item.ItemDefinition item, float x, float y) {
        itemDetails(item, x, y, 32);
    }

    private void itemDetails(com.valuetodays.rpgnext.core.item.ItemDefinition item, float x, float y, float spacing) {
        if (item instanceof Equipment gear) {
            var rows = EquipmentRows.details(session, gear, false);
            var data = font.getData();
            float sx = data.scaleX;
            float sy = data.scaleY;
            try {
                for (float scale = 1; ; scale *= .9f) {
                    data.setScale(sx * scale, sy * scale);
                    boolean fits = true;
                    for (var row : rows) {
                        if (equipmentRowHeight(row, scale) > spacing && scale > .45f) {
                            fits = false;
                            break;
                        }
                    }
                    if (fits) {
                        for (var row : rows) {
                            drawEquipmentRow(row, x, y, scale, Color.LIGHT_GRAY);
                            y -= spacing;
                        }
                        return;
                    }
                }
            } finally {
                data.setScale(sx, sy);
            }
        }
        for (var line : ItemPresentation.styledDetails(session, item)) {
            richText(line, x, y, 450, Align.left, Color.LIGHT_GRAY);
            y -= spacing;
        }
    }

    private boolean hasStoryItemIcons() {
        return session.storyItems().stream().anyMatch(item -> artPlan.sceneArt().storyIcon(item.id()) != null);
    }

    private void updateInventory() {
        if (storyItemsView) {
            if (edge(Keys.ESCAPE) || edge(Keys.J) || !hasStoryItemIcons()) {
                storyItemsView = false;
            } else {
                storyItemCursor = moveCursor(Math.min(storyItemCursor, session.storyItems().size() - 1),
                    session.storyItems().size());
            }
            return;
        }
        if (edge(Keys.J) && hasStoryItemIcons()) {
            storyItemsView = true;
            storyItemCursor = 0;
            return;
        }
        var rows = ItemPresentation.rows(session);
        if (edge(Keys.ESCAPE)) {
            session.closeInventory();
        } else if (!rows.isEmpty()) {
            itemCursor = Math.min(itemCursor, rows.size() - 1);
            int next = moveCursor(itemCursor, rows.size());
            if (next != itemCursor) {
                itemCursor = next;
                itemTarget = 0;
                tradeMessage = "";
                return;
            }
            var actions = ItemPresentation.actions(session, rows.get(itemCursor));
            if (actions.isEmpty()) {
                itemTarget = 0;
                return;
            }
            itemTarget = Math.min(itemTarget, actions.size() - 1);
            if (edge(Keys.LEFT)) {
                itemTarget = Math.floorMod(itemTarget - 1, actions.size());
            } else if (edge(Keys.RIGHT)) {
                itemTarget = (itemTarget + 1) % actions.size();
            } else if (edge(Keys.ENTER)) {
                try {
                    session.applyItemOption(actions.get(itemTarget));
                    tradeMessage = "操作成功";
                } catch (IllegalArgumentException | ArithmeticException rejected) {
                    tradeMessage = "当前无法使用物品";
                }
                itemCursor = Math.max(0, Math.min(itemCursor, ItemPresentation.rows(session).size() - 1));
                itemTarget = 0;
            }
        }
    }

    private void inventoryScreen() {
        if (storyItemsView && hasStoryItemIcons()) {
            storyItemScreen();
            return;
        }
        var story = session.storyItems().stream().map(item -> item.name()).collect(java.util.stream.Collectors.joining("、"));
        String storyHeader = hasStoryItemIcons() ? "  /  J 剧情物品 (" + session.storyItems().size() + ")"
            : (story.isEmpty() ? "" : "  /  剧情：" + story);
        text("共享背包  /  银两 " + session.silver() + storyHeader,
            24, 511, 912, Align.center, Color.valueOf("eacb92"));
        rect(24, 100, 410, 378, Color.valueOf("172c30"));
        rect(450, 100, 486, 378, Color.valueOf("172c30"));
        var rows = ItemPresentation.rows(session);
        if (rows.isEmpty()) {
            text("没有物品", 44, 450, 370, Align.left, Color.LIGHT_GRAY);
        } else {
            int selected = Math.min(itemCursor, rows.size() - 1);
            int start = Math.max(0, Math.min(selected - 3, rows.size() - 10));
            for (int i = start; i < Math.min(start + 10, rows.size()); i++) {
                var row = rows.get(i);
                float top = 458 - (i - start) * 34;
                if (i == selected) {
                    rect(36, top - 28, 386, 32, Color.valueOf("395a56"));
                }
                iconText(artPlan.iconArt().item(row.itemId()), session.content().inventory().item(row.itemId()).name()
                    + " x" + row.quantity(), 44, top, 370, Color.WHITE);
            }
            var row = rows.get(selected);
            var item = session.content().inventory().item(row.itemId());
            text(item.name(), 468, 452, 450, Align.left, Color.valueOf("eacb92"));
            itemDetails(item, 468, 417);
            detailIcon(item.id(), 854, 115);
            var actions = ItemPresentation.actions(session, row);
            if (actions.isEmpty()) {
                text(item instanceof Equipment ? "请在人物菜单中装备" : "当前没有可用操作",
                    468, 220, 450, Align.left, Color.LIGHT_GRAY);
            } else {
                var option = actions.get(Math.min(itemTarget, actions.size() - 1));
                var member = session.characters().get(option.actorId());
                text("使用 / " + member.growth().name() + " (" + (Math.min(itemTarget, actions.size() - 1) + 1) + "/" + actions.size() + ")",
                    468, 230, 450, Align.left, Color.valueOf("eacb92"));
            }
        }
        text(tradeMessage, 44, 86, 872, Align.left, Color.valueOf("eacb92"));
        text("上下物品  左右人物  Enter 确认  Esc 返回", 44, 49, 872, Align.left, Color.WHITE);
    }

    /** Read-only custody/quest ledger; never merges these items into the tradeable bag. */
    private void storyItemScreen() {
        var items = session.storyItems();
        int selected = Math.min(storyItemCursor, items.size() - 1);
        int start = Math.max(0, Math.min(selected - 3, items.size() - 9));
        text("剧情物品  (" + (selected + 1) + "/" + items.size() + ")", 24, 511, 912, Align.center,
            Color.valueOf("eacb92"));
        rect(24, 100, 410, 378, Color.valueOf("172c30"));
        rect(450, 100, 486, 378, Color.valueOf("172c30"));
        for (int i = start; i < Math.min(start + 9, items.size()); i++) {
            float top = 458 - (i - start) * 40;
            if (i == selected) {
                rect(36, top - 28, 386, 32, Color.valueOf("395a56"));
            }
            var item = items.get(i);
            iconText(artPlan.sceneArt().storyIcon(item.id()), item.name(), 44, top, 370, Color.WHITE);
        }
        var item = items.get(selected);
        text(item.name(), 468, 452, 450, Align.left, Color.valueOf("eacb92"));
        String image = artPlan.sceneArt().storyIcon(item.id());
        if (image != null) {
            staticImageArt.contain(batch, image, 661, 325, 64, 64);
        }
        text(item.kind() == com.valuetodays.rpgnext.core.content.StoryJournal.Kind.CUSTODY
            ? "托管物品，不可交易" : "任务物品，不可交易", 468, 285, 450, Align.left, Color.WHITE);
        text("上下选择  J / Esc 返回", 44, 49, 872, Align.left, Color.WHITE);
    }

    private void updateBattle() {
        var b = session.battle();
        if (playback != null && !playback.finished()) {
            if (edge(Keys.SPACE)) {
                playback.skip();
            } else {
                var impacts = playback.advance(Gdx.graphics.getDeltaTime());
                // On a long frame, use only the most recent impact rather than stack many sounds.
                if (!impacts.isEmpty()) {
                    audio.impact(impacts.getLast(), artPlan.battlePresentation().impactCue(impacts.getLast()));
                }
            }
            if (playback.finished() && (b.result() == BattleEngine.Result.VICTORY || b.result() == BattleEngine.Result.DEFEAT)) {
                audio.cue(b.result() == BattleEngine.Result.VICTORY ? StoryAudioPlan.Cue.VICTORY : StoryAudioPlan.Cue.DEFEAT);
            }
            // Consume this frame's input even if playback finished. No accidental next-round/result confirmation.
            return;
        }
        if (b.result() != BattleEngine.Result.ONGOING) {
            if (edge(Keys.ENTER) || edge(Keys.SPACE)) {
                boolean victory = b.result() == BattleEngine.Result.VICTORY;
                battleReturn.acknowledge(session);
                playback = null;
                autoPending = victory;
                if (autoPending && session.canSave()) {
                    save(true);
                    autoPending = false;
                }
            }
            return;
        }
        if (b.pendingTransition() != null) {
            if (edge(Keys.ENTER) || edge(Keys.SPACE)) {
                session.confirmBattlePhase(b.pendingTransition());
                playback = null;
            }
            return;
        }
        var selection = session.selection();
        if (edge(Keys.ESCAPE)) {
            selection.menuBack();
        } else if (edge(Keys.UP)) {
            selection.menuMove(-1);
            audio.cue(StoryAudioPlan.Cue.SELECT);
        } else if (edge(Keys.DOWN)) {
            selection.menuMove(1);
            audio.cue(StoryAudioPlan.Cue.SELECT);
        } else if (edge(Keys.ENTER) || edge(Keys.SPACE)) {
            if (selection.ready()) {
                var initial = b.combatants();
                var result = session.resolveRound(selection.commands());
                playback = new BattlePlayback(initial, result.actions(), b.combatants(), artPlan.battlePresentation());
            } else if (selection.menuChoose()) {
                audio.cue(StoryAudioPlan.Cue.CONFIRM);
            }
        }
    }

    @Override public void render() {
        if (startupError == null) {
            try {
                refreshFont();
                var previousMode = session.mode();
                var previousRuntime = session.runtime();
                long previousMap = session.runtime() == null ? -1 : session.runtime().mapLoadId();
                var previousDialogue = session.runtime() == null ? null : session.runtime().dialogue();
                if (desktopSmoke) {
                    smokeKey = switch (smokeFrames) {
                        case 1 -> Keys.ENTER;
                        case 2 -> Keys.SPACE;
                        case 40, 60 -> Keys.ESCAPE;
                        case 65, 66 -> Keys.M;
                        default -> -1;
                    };
                }
                isolatedRewrite = false;
                frameMessages.clear();
                update();
                long feedbackMap = session.runtime() == null ? -1 : session.runtime().mapLoadId();
                if ((!isolatedRewrite && previousRuntime != session.runtime()) || session.mode() == GameSession.Mode.TITLE) {
                    resourceFeedback.clear();
                }
                var receipts = session.drainResourceFeedback();
                frameMessages.addAll(session.drainMessages());
                boolean visible = session.mode() == GameSession.Mode.EXPLORING || session.mode() == GameSession.Mode.SHOP;
                // Paused, obscured or transitioned frames cannot spend a message's visible time.
                double visibleSeconds = visible && previousMode == session.mode() && sceneFade == 0
                    && (previousMap == feedbackMap || isolatedRewrite) ? Gdx.graphics.getDeltaTime() : 0;
                if (session.mode() != GameSession.Mode.TITLE && session.mode() != GameSession.Mode.ENDING) {
                    resourceFeedback.advance(visibleSeconds, receipts, frameMessages,
                        session.mode() == GameSession.Mode.EXPLORING && previousMode != GameSession.Mode.SHOP);
                } else {
                    resourceFeedback.clear();
                }
                endingElapsed = session.mode() == GameSession.Mode.ENDING
                    ? endingElapsed + Gdx.graphics.getDeltaTime() : 0;
                var nextDialogue = session.runtime() == null ? null : session.runtime().dialogue();
                var theme = session.runtime() == null ? null : artPlan.theme(session.runtime().map().id());
                if (openingCinematic != null) {
                    var frame = openingCinematic.frame();
                    audio.track(frame.music());
                    audio.rain(frame.rainVolume());
                } else {
                    var route = StoryAudioPlan.route(session.mode(), theme, session.environment());
                    audio.track(route.fallback(), route.music());
                    float volume = route.ambienceVolume();
                    if (session.mode() == GameSession.Mode.EXPLORING && "AUTO".equals(route.ambience())) {
                        volume = Math.max(volume, ambienceVolume - Gdx.graphics.getDeltaTime() * .32f);
                    }
                    ambienceVolume = volume;
                    audio.ambience(route.ambience(), volume);
                }
                if (session.runtime() != null) {
                    for (String id : session.runtime().drainSceneSounds()) {
                        audio.scene(id);
                    }
                }
                if (nextDialogue != null && nextDialogue != previousDialogue) {
                    audio.cue(StoryAudioPlan.Cue.CONFIRM);
                }
                long nextMap = session.runtime() == null ? -1 : session.runtime().mapLoadId();
                if (isolatedRewrite) {
                    // Re-arming a test counter is not a map transfer or a visual fade.
                    sceneFade = 0;
                } else if (previousMode == session.mode() && previousMap != nextMap
                    && session.runtime() != null && session.runtime().scriptedArrival()) {
                    sceneFade = 0;
                } else if (previousMode != session.mode() || previousMap != nextMap) {
                    sceneFade = .24f;
                    audio.cue(StoryAudioPlan.Cue.TRANSFER);
                } else {
                    sceneFade = Math.max(0, sceneFade - Gdx.graphics.getDeltaTime());
                }
            } catch (RuntimeException failure) {
                startupError = "Game error. See application log. Esc to exit.";
                if (audio != null) {
                    audio.close();
                }
                Gdx.app.error("StoryGame", startupError, failure);
                if (font != null) {
                    font.dispose();
                }
                font = new BitmapFont();
            }
        }
        Gdx.gl.glClearColor(.055f, .09f, .105f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        if (startupError != null) {
            text(startupError, 40, 470, 880, Align.left, Color.WHITE);
            if (edge(Keys.ESCAPE)) {
                Gdx.app.exit();
            }
        } else if (openingCinematic != null) {
            openingScreen();
        } else if (session.mode() == GameSession.Mode.TITLE) {
            menu(false);
        } else if (session.mode() == GameSession.Mode.BATTLE) {
            battleScreen();
        } else if (session.mode() == GameSession.Mode.INVENTORY) {
            inventoryScreen();
        } else if (session.mode() == GameSession.Mode.SHOP) {
            shopScreen();
        } else if (session.mode() == GameSession.Mode.ENDING) {
            endingScreen();
        } else {
            exploration();
            var cue = session.runtime().screenView();
            if (cue.blackout() > 0) {
                rect(0, 0, WIDTH, HEIGHT, screenOverlay.set(0, 0, 0, (float) cue.blackout()));
            }
            if (cue.flash() > 0) {
                rect(0, 0, WIDTH, HEIGHT, screenOverlay.set(1, 1, 1, (float) cue.flash()));
            }
            if (session.mode() == GameSession.Mode.PAUSED) {
                menu(true);
            }
        }
        if (startupError == null && openingCinematic == null
            && (session.mode() == GameSession.Mode.EXPLORING || session.mode() == GameSession.Mode.SHOP)) {
            drawResourceFeedback();
        }
        if (startupError == null && sceneFade > 0) {
            rect(0, 0, WIDTH, HEIGHT, new Color(.025f, .04f, .045f, .75f * sceneFade / .24f));
        }
        batch.end();
        if (startupError == null && openingCinematic == null) {
            battleReturn.rendered(session, clearDialogueFrame(), confirmKeyActive());
        }
        if (desktopSmoke) {
            if (startupError != null) {
                Gdx.app.exit();
            } else {
                try {
                    verifySmokeFrame();
                } catch (IOException | RuntimeException failure) {
                    Gdx.app.error("DesktopSmoke", "Frame " + smokeFrames + " failed", failure);
                    Gdx.app.exit();
                }
                smokeFrames++;
            }
        }
    }

    private boolean clearDialogueFrame() {
        if (session.mode() != GameSession.Mode.EXPLORING || sceneFade != 0 || session.runtime() == null) {
            return false;
        }
        var cue = session.runtime().screenView();
        return cue.blackout() == 0 && cue.flash() == 0;
    }

    private boolean confirmKeyActive() {
        return confirmKeyActive(Keys.E) || confirmKeyActive(Keys.ENTER) || confirmKeyActive(Keys.SPACE);
    }

    private boolean confirmKeyActive(int key) {
        return edge(key) || (!desktopSmoke && Gdx.input.isKeyPressed(key));
    }

    /** Real GL frame checks; keyboard actions go through the normal update path, not OS input. */
    private void verifySmokeFrame() throws IOException {
        int error = Gdx.gl.glGetError();
        if (error != GL20.GL_NO_ERROR) {
            throw new IllegalStateException("GL error " + error);
        }
        switch (smokeFrames) {
            case 0 -> captureSmoke("title", GameSession.Mode.TITLE);
            case 1 -> {
                if (openingCinematic == null || session.mode() != GameSession.Mode.TITLE || session.runtime() != null) {
                    throw new IllegalStateException("New-game intro must remain presentation-only before skip");
                }
            }
            case 2 -> {
                if (openingCinematic != null || session.mode() != GameSession.Mode.EXPLORING
                    || session.runtime() == null
                    || !session.chapterMapContent().initialMap().equals(session.runtime().map().id())) {
                    throw new IllegalStateException("Skipping the intro must enter the unchanged chapter opening");
                }
            }
            case 39 -> captureSmoke("exploration", GameSession.Mode.EXPLORING);
            case 59 -> captureSmoke("menu", GameSession.Mode.PAUSED);
            case 70 -> {
                if (session.mode() != GameSession.Mode.EXPLORING || !session.canSave()) {
                    throw new IllegalStateException("Smoke did not return to stable exploration");
                }
                var snapshot = session.snapshot();
                save(false);
                Path file = slot(false, true);
                if (!snapshot.equals(SaveFile.read(file))) {
                    throw new IllegalStateException("Smoke disk save mismatch");
                }
                load(false);
                if (!snapshot.equals(session.snapshot()) || !saveMessage.isEmpty()) {
                    throw new IllegalStateException("Smoke disk restore mismatch");
                }
            }
            case 71 -> {
                // Capture the next rendered frame, not the framebuffer from before load().
                smokeAudio = audio.smokeStatus();
                captureSmoke("restored", GameSession.Mode.EXPLORING);
                System.out.println("DESKTOP_FRAME_EVIDENCE map=" + session.runtime().map().id()
                    + " frames=" + (smokeFrames + 1) + " audio=" + smokeAudio
                    + " framebuffer=" + Gdx.graphics.getBackBufferWidth() + "x" + Gdx.graphics.getBackBufferHeight()
                    + " dpiScale=" + fontScale + " renderer=" + Gdx.gl.glGetString(GL20.GL_RENDERER));
                smokePassed = true;
                Gdx.app.exit();
            }
            default -> { }
        }
    }

    private void captureSmoke(String name, GameSession.Mode expected) throws IOException {
        if (session.mode() != expected || font == null || tiledArt == null || actorArt == null) {
            throw new IllegalStateException("Unexpected smoke state: " + name + " " + session.mode());
        }
        int w = Gdx.graphics.getBackBufferWidth();
        int h = Gdx.graphics.getBackBufferHeight();
        if (w < 1 || h < 1) {
            throw new IllegalStateException("Missing framebuffer");
        }
        var image = Pixmap.createFromFrameBuffer(0, 0, w, h);
        try {
            int first = image.getPixel(w / 2, h / 2);
            boolean distinct = false;
            for (int y = 0; y < h && !distinct; y += Math.max(1, h / 24)) {
                for (int x = 0; x < w; x += Math.max(1, w / 24)) {
                    if (image.getPixel(x, y) != first) {
                        distinct = true;
                        break;
                    }
                }
            }
            if (!distinct) {
                throw new IllegalStateException("Uniform framebuffer: " + name);
            }
            if (smokeEvidenceDirectory != null) {
                PixmapIO.writePNG(Gdx.files.absolute(smokeEvidenceDirectory.resolve(name + ".png").toString()),
                    image, java.util.zip.Deflater.DEFAULT_COMPRESSION, true);
            }
        } finally {
            image.dispose();
        }
    }

    private void rect(float x, float y, float w, float h, Color color) {
        batch.setColor(color);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    /** Solid debug-only counters, below actual production interaction icons. */
    private void drawIsolatedStationBases(float size) {
        for (var station : isolatedRun.stations().values()) {
            float x = station.tile().x() * size;
            float y = station.tile().y() * size;
            rect(x, y, size, size, Color.valueOf("4a615d"));
            rect(x + 3, y + 3, size - 6, size - 6, Color.valueOf("637971"));
            rect(x + 3, y + 3, size - 6, 4, Color.valueOf("324945"));
        }
    }

    /** Authoring labels only; real icons, conditions, transactions and receipts remain production paths. */
    private void drawIsolatedStations(float size) {
        for (var station : isolatedRun.stations().values()) {
            float x = station.tile().x() * size;
            float y = station.tile().y() * size;
            Color edge = Color.valueOf("b0aa7c");
            rect(x, y, size, 2, edge);
            rect(x, y + size - 2, size, 2, edge);
            rect(x, y, 2, size, edge);
            rect(x + size - 2, y, 2, size, edge);
            float center = x + size / 2;
            rect(center - 47, y - 26, 94, 25, Color.valueOf("172c30"));
            text(station.label(), center - 47, y - 1, 94, Align.center, Color.WHITE);
        }
    }

    private static String taskLabel(TaskHint kind) {
        return switch (kind) {
            case MAIN -> "主线";
            case SIDE -> "支线";
            case DISCOVERY -> "调查";
            case NONE -> throw new IllegalArgumentException("No visible task hint");
        };
    }

    private void drawMapObjects(List<MapObjectCatalog.Definition> objects, com.valuetodays.rpgnext.core.TileMap grid) {
        float size = grid.tileSize();
        for (var object : objects) {
            var anchor = GroundAnchor.atTile(grid, object.tile().x(), object.tile().y());
            boolean opened = session.mapObjectOpened(object);
            String image = object.imageFor(opened);
            if (image != null) {
                staticImageArt.anchored(batch, image, anchor.x(), anchor.y());
            } else if (object.kind() == MapObjectCatalog.Kind.CHEST) {
                float x = object.tile().x() * size;
                float y = object.tile().y() * size;
                if (opened) {
                    art.drawOpenedChest(batch, x, y, size);
                } else {
                    art.drawChest(batch, x, y, size);
                }
            } else {
                // Neutral, deliberately temporary world-object silhouette (not a task HUD or a chest).
                rect(anchor.x() - size * .24f, anchor.y(), size * .48f, size * .45f, Color.valueOf("35454a"));
                rect(anchor.x() - size * .19f, anchor.y() + size * .05f, size * .38f, size * .35f, Color.valueOf("b2c4bf"));
            }
        }
    }

    private void drawTaskMarkers(List<TaskInteractionMarkers.Marker> markers,
                                 List<MapObjectCatalog.Definition> objects, float size) {
        for (var marker : markers) {
            var tile = marker.anchor();
            float x = (tile.x() + .5f) * size;
            // Above the NPC name, or centered on the single real region target above foreground art.
            boolean objectAnchor = objects.stream().anyMatch(object -> tile.equals(object.tile())
                && marker.eventId().equals(object.eventId()));
            float y = (tile.y() + (marker.actorAnchor() ? 2.7f : objectAnchor ? 1.35f : .5f)) * size;
            drawTaskSymbol(marker.kind(), x, y, size * .65f);
        }
    }

    private void drawTaskLegend(float top) {
        var kinds = List.of(TaskHint.MAIN, TaskHint.SIDE, TaskHint.DISCOVERY);
        for (int i = 0; i < kinds.size(); i++) {
            var kind = kinds.get(i);
            float x = 586 + i * 100;
            drawTaskSymbol(kind, x, top - 10, 16);
            text(taskLabel(kind), x + 15, top, 72, Align.left, Color.LIGHT_GRAY);
        }
    }

    /** Deliberately distinct silhouettes: main diamond, side triangle, discovery dot.
     * The six-pointed portal art and outlined shop tile remain unchanged. */
    private void drawTaskSymbol(TaskHint kind, float x, float y, float size) {
        var dark = Color.valueOf("282627");
        Color color = switch (kind) {
            case MAIN -> Color.valueOf("f3ce63");
            case SIDE -> Color.valueOf("8dd6ee");
            case DISCOVERY -> Color.valueOf("e5e0c8");
            case NONE -> throw new IllegalArgumentException("No visible task hint");
        };
        drawTaskSilhouette(kind, x, y, size, dark);
        drawTaskSilhouette(kind, x, y, size * .72f, color);
    }

    private void drawTaskSilhouette(TaskHint kind, float x, float y, float size, Color color) {
        switch (kind) {
            case MAIN -> {
                float w = size * .7071f;
                batch.setColor(color);
                batch.draw(pixel, x - w / 2, y - w / 2, w / 2, w / 2, w, w,
                    1, 1, 45, 0, 0, 1, 1, false, false);
                batch.setColor(Color.WHITE);
            }
            case SIDE -> {
                for (int row = 0; row < 6; row++) {
                    float w = size * (6 - row) / 6;
                    rect(x - w / 2, y - size / 2 + row * size / 6, w, size / 6, color);
                }
            }
            case DISCOVERY -> {
                rect(x - size * .3f, y - size / 2, size * .6f, size, color);
                rect(x - size / 2, y - size * .3f, size, size * .6f, color);
            }
            case NONE -> throw new IllegalArgumentException("No visible task hint");
        }
    }

    private void drawShopMarkers(float size) {
        var markers = session.shopMarkers();
        if (markers.isEmpty()) {
            return;
        }
        for (var marker : markers) {
            for (var tile : marker.tiles()) {
                float x = tile.x() * size;
                float y = tile.y() * size;
                float edge = Math.max(2, size * .06f);
                Color color = tile.equals(marker.readyTile()) ? SHOP_READY : SHOP_GLOW;
                rect(x + edge, y + edge, size - 2 * edge, edge, color);
                rect(x + edge, y + size - 2 * edge, size - 2 * edge, edge, color);
                rect(x + edge, y + edge, edge, size - 2 * edge, color);
                rect(x + size - 2 * edge, y + edge, edge, size - 2 * edge, color);
            }
            var labelTile = marker.labelTile();
            float center = (labelTile.x() + .5f) * size;
            float y = (labelTile.y() + 1) * size;
            String label = marker.readyTile() == null ? "商店" : "E 交易";
            rect(center - 44, y + 2, 88, 23, SHOP_LABEL);
            text(label, center - 44, y + 23, 88, Align.center, SHOP_READY);
        }
    }

    private void text(String value, float x, float top, float width, int align, Color color) {
        font.setColor(color);
        font.draw(batch, value, x, top, width, align, true);
    }

    private void richText(UiRichText value, float x, float top, float width, int align, Color color) {
        boolean previous = font.getData().markupEnabled;
        try {
            font.getData().markupEnabled = true;
            text(value.markup(), x, top, width, align, color);
        } finally {
            font.getData().markupEnabled = previous;
        }
    }

    private void layoutDialogue(UiRichText value, float width) {
        boolean previous = font.getData().markupEnabled;
        try {
            font.getData().markupEnabled = true;
            dialogueTextLayout.setText(font, value.markup(), Color.WHITE, width, Align.left, true);
        } finally {
            font.getData().markupEnabled = previous;
        }
    }

    private float propHeight(String value, float width) {
        propMeasure.setText(font, value, Color.WHITE, width, Align.center, true);
        return Math.max(font.getLineHeight(), propMeasure.height + Math.abs(font.getDescent()));
    }

    private void drawPropPanel(ShowProp prop) {
        var data = font.getData();
        float sx = data.scaleX;
        float sy = data.scaleY;
        try {
            // Widen first. Only exceptionally tall, explicitly broken text needs a smaller font.
            for (int pass = 0; ; pass++) {
                propMeasure.setText(font, prop.title());
                float natural = propMeasure.width;
                propMeasure.setText(font, prop.text());
                float width = PropPanelLayout.textWidth(Math.max(natural, propMeasure.width), pass);
                var panel = PropPanelLayout.measure(width, propHeight(prop.title(), width), propHeight(prop.text(), width));
                if (panel.height() > 360) {
                    if (pass >= 2) {
                        float scale = Math.min(.95f, 254 / (panel.height() - 100));
                        data.setScale(data.scaleX * scale, data.scaleY * scale);
                    }
                    continue;
                }
                rect(panel.left(), panel.bottom(), panel.width(), panel.height(), Color.valueOf("172c30"));
                if (prop.imageId() == null) {
                    art.drawProp(batch, prop.style(), panel.iconLeft(), panel.iconBottom(), panel.icon());
                } else {
                    staticImageArt.contain(batch, prop.imageId(), panel.iconLeft(), panel.iconBottom(),
                        panel.icon(), panel.icon());
                }
                text(prop.title(), panel.textLeft(), panel.titleTop(), width, Align.center, Color.valueOf("eacb92"));
                text(prop.text(), panel.textLeft(), panel.bodyTop(), width, Align.center, Color.WHITE);
                return;
            }
        } finally {
            data.setScale(sx, sy);
        }
    }

    private void endingScreen() {
        rect(0, 0, WIDTH, HEIGHT, Color.BLACK);
        text(session.content().ending().title(), 120, 390, 720, Align.center, Color.valueOf("eacb92"));
        if (endingElapsed < 1.2f) {
            return;
        }
        text(session.content().ending().text(), 150, 340, 660, Align.center, Color.WHITE);
        var route = session.chapterMapContent().journal().route();
        String message = route.entries().isEmpty() ? ChapterPortals.ENDING_MESSAGE : route.endingMessage();
        text(message, 120, 200, 720, Align.center, Color.valueOf("eacb92"));
        text("Enter / Esc  返回菜单", 120, 130, 720, Align.center, Color.LIGHT_GRAY);
    }

    private void menu(boolean paused) {
        rect(0, 0, WIDTH, HEIGHT, new Color(.06f, .12f, .14f, paused ? .96f : 1));
        if (!paused) {
            rect(210, 70, 540, 400, new Color(.11f, .20f, .21f, 1));
            text(session.content().title(), 0, 438, WIDTH, Align.center, Color.valueOf("eacb92"));
            text("Enter  开始新游戏", 0, 342, WIDTH, Align.center, Color.WHITE);
            text("L  读取手动存档    A  读取自动存档", 0, 290, WIDTH, Align.center, Color.WHITE);
            text("Q  退出游戏", 0, 186, WIDTH, Align.center, Color.LIGHT_GRAY);
            text(saveMessage, 0, 123, WIDTH, Align.center, Color.valueOf("eacb92"));
            text("M  " + audio.label(), 0, 93, WIDTH, Align.center, Color.LIGHT_GRAY);
            return;
        }
        if (menuPage == MenuPage.CHARACTERS) {
            characterScreen();
            return;
        }
        rect(205, 60, 550, 420, Color.valueOf("1c3435"));
        String heading = switch (menuPage) {
            case MAIN -> "游戏菜单";
            case SETTINGS -> "设置";
            case SAVE -> "存档";
            case EXIT -> "退出游戏";
            case CHARACTERS -> "人物";
        };
        text(heading, 215, 455, 530, Align.center, Color.valueOf("eacb92"));
        List<String> entries = switch (menuPage) {
            case MAIN -> MENU_ENTRIES;
            case SETTINGS -> List.of(audio.label() + "  /  切换声音");
            case SAVE -> List.of("手动存档", "读取手动存档", "读取自动存档");
            case EXIT -> List.of("取消", "确认退出");
            case CHARACTERS -> List.of();
        };
        int selected = menuPage == MenuPage.MAIN ? menuCursor : subCursor;
        for (int i = 0; i < entries.size(); i++) {
            float top = 395 - i * 49;
            if (i == selected) {
                rect(275, top - 30, 410, 40, Color.valueOf("395a56"));
            }
            text(entries.get(i), 280, top, 400, Align.center, Color.WHITE);
        }
        if (menuPage == MenuPage.EXIT) {
            text("未保存进度可能丢失", 220, 245, 520, Align.center, Color.LIGHT_GRAY);
        }
        text(saveMessage, 220, 138, 520, Align.center, Color.valueOf("eacb92"));
        text("上下选择  Enter 确认  Esc 返回", 220, 102, 520, Align.center, Color.LIGHT_GRAY);
    }

    private void characterScreen() {
        var member = selectedCharacter();
        String illustration = artPlan.characterArt().illustration(member.growth().id());
        if (illustrationView && illustration != null) {
            characterIllustrationScreen(member, illustration);
            return;
        }
        var stats = member.battleEntry().definition();
        var slot = Slot.values()[slotCursor];
        var current = member.equipment().get(slot);
        text("人物  /  " + member.growth().name() + "  (" + (characterCursor + 1) + "/" + session.party().size() + ")",
            24, 511, 912, Align.center, Color.valueOf("eacb92"));
        rect(24, 80, 410, 398, Color.valueOf("172c30"));
        rect(450, 80, 486, 398, Color.valueOf("172c30"));
        String portrait = artPlan.characterArt().portrait(member.growth().id(), null);
        if (portrait == null) {
            actorArt.drawPerson(batch, member.growth().id(), Direction.DOWN, 0, 77, 363, 43);
        } else {
            staticImageArt.contain(batch, portrait, 45, 385, 64, 64);
        }
        text(member.growth().name() + "  Lv." + member.level(), 130, 452, 292, Align.left, Color.WHITE);
        text("经验 " + member.experience(), 130, 424, 292, Align.left, Color.LIGHT_GRAY);
        text("HP " + member.hp() + "/" + stats.maxHp() + "  MP " + member.mp() + "/" + stats.maxMp(),
            130, 396, 292, Align.left, Color.LIGHT_GRAY);
        text("攻击 " + stats.attack() + "  防御 " + stats.defense() + "  速度 " + stats.speed(),
            40, 350, 382, Align.left, Color.LIGHT_GRAY);
        text("武学：" + member.battleEntry().skills().stream().map(skill -> skill.name())
            .collect(java.util.stream.Collectors.joining(" / ")), 40, 321, 382, Align.left, Color.LIGHT_GRAY);
        for (int i = 0; i < Slot.values().length; i++) {
            var part = Slot.values()[i];
            var gear = member.equipment().get(part);
            float top = 274 - i * 42;
            if (i == slotCursor) {
                rect(36, top - 28, 386, 36, Color.valueOf("395a56"));
            }
            drawSlot(part, gear, 44, top, 370, Color.WHITE);
        }
        if (!choosingGear) {
            drawSlot(slot, current, 468, 452, 450, Color.valueOf("eacb92"));
            if (current != null) {
                itemDetails(current, 468, 412);
                detailIcon(current.id(), 854, 105);
            }
            text("Enter 查看可用装备", 468, 242, 450, Align.left, Color.LIGHT_GRAY);
        } else {
            var options = ItemPresentation.equipmentActions(session, member.growth().id(), slot);
            if (!options.isEmpty()) {
                drawEquipmentSelection(member, slot, options);
            }
        }
        text(saveMessage, 44, 74, 872, Align.left, Color.valueOf("eacb92"));
        text(choosingGear ? "上下选择装备  Enter 确认  Esc 返回" : "左右人物  上下部位  Enter 更换  Esc 返回",
            44, 38, !choosingGear && illustration != null ? 710 : 872, Align.left, Color.LIGHT_GRAY);
        if (!choosingGear && illustration != null) {
            text("P 查看立绘", 754, 38, 162, Align.right, Color.LIGHT_GRAY);
        }
    }

    private void drawSlot(Slot part, Equipment gear, float x, float top, float width, Color color) {
        drawMark(EquipmentRows.slotMark(part), x, top, 1);
        text(ItemPresentation.slot(part) + "  /  " + (gear == null ? "未装备" : gear.name()),
            x + 24, top, width - 24, Align.left, color);
    }

    private void drawMark(EquipmentRows.Mark mark, float left, float top, float scale) {
        Color tint = Color.valueOf(mark.color);
        float unit = 2.5f * scale;
        for (int y = 0; y < 7; y++) {
            for (int col = 0; col < 7; col++) {
                if ((mark.pixels[y] & (64 >> col)) != 0) {
                    rect(left + col * unit, top - (y + 1) * unit, unit, unit, tint);
                }
            }
        }
    }

    private float prefixWidth(EquipmentRows.Cell cell) {
        if (cell.prefix().isEmpty()) {
            return 0;
        }
        equipmentTextLayout.setText(font, cell.prefix());
        return equipmentTextLayout.width + 3;
    }

    private float equipmentRowHeight(EquipmentRows.Row row, float scale) {
        float height = 0;
        for (int i = 0; i < row.cells().size(); i++) {
            var cell = row.cells().get(i);
            height = Math.max(height, equipmentTextHeight(cell.text().markup(),
                row.width(i, scale) - prefixWidth(cell), true));
            if (cell.mark() != null) {
                height = Math.max(height, 18 * scale);
            }
        }
        return height;
    }

    private void drawEquipmentRow(EquipmentRows.Row row, float x, float top, float scale, Color color) {
        for (int i = 0; i < row.cells().size(); i++) {
            var cell = row.cells().get(i);
            float left = x + i * row.stride();
            float prefix = prefixWidth(cell);
            if (prefix > 0) {
                text(cell.prefix(), left, top, prefix, Align.left, color);
            }
            if (cell.mark() != null) {
                drawMark(cell.mark(), left + prefix, top, scale);
            }
            richText(cell.text(), left + prefix + row.inset(i, scale), top, row.width(i, scale) - prefix,
                Align.left, color);
        }
    }

    private void drawEquipmentSelection(CharacterState member, Slot slot, List<GameSession.ItemOption> options) {
        int selected = Math.min(gearCursor, options.size() - 1);
        var option = options.get(selected);
        var gear = (Equipment) session.content().inventory().item(option.itemId());
        String heading = "选择" + ItemPresentation.slot(slot) + "  (" + (selected + 1) + "/" + options.size() + ")";
        var details = EquipmentRows.details(session, gear, true);
        var preview = EquipmentRows.preview(ItemPresentation.styledEquipmentPreview(member, gear, option.unequip()));
        var data = font.getData();
        float originalX = data.scaleX;
        float originalY = data.scaleY;
        try {
            // Prefer the ordinary font size and fewer visible list rows to squeezing wrapped text.
            // Only unusually tall content needs a smaller font within this panel.
            for (float scale = 1f; ; scale *= .9f) {
                data.setScale(originalX * scale, originalY * scale);
                float rowScale = scale;
                var layout = EquipmentPanelLayout.plan(options.size(), selected,
                    equipmentTextHeight(heading, 450, false),
                    i -> equipmentOptionHeight(options.get(i)),
                    details.stream().map(line -> equipmentRowHeight(line, rowScale)).toList(),
                    preview.stream().map(line -> equipmentRowHeight(line, rowScale)).toList());
                if (layout.isEmpty()) {
                    continue;
                }
                var panel = layout.orElseThrow();
                text(heading, 468, panel.heading().top(), 450, Align.left, Color.valueOf("eacb92"));
                for (int offset = 0; offset < panel.options().size(); offset++) {
                    int i = panel.start() + offset;
                    var row = panel.options().get(offset);
                    var candidate = options.get(i);
                    if (i == selected) {
                        rect(462, row.bottom() - 2, 462, row.height() + 5, Color.valueOf("395a56"));
                    }
                    iconText(artPlan.iconArt().item(candidate.itemId()), equipmentOptionLabel(candidate),
                        468, row.top(), 450, Color.WHITE);
                }
                for (int i = 0; i < details.size(); i++) {
                    drawEquipmentRow(details.get(i), 468, panel.details().get(i).top(), scale, Color.LIGHT_GRAY);
                }
                for (int i = 0; i < preview.size(); i++) {
                    drawEquipmentRow(preview.get(i), 468, panel.preview().get(i).top(), scale, Color.valueOf("eacb92"));
                }
                break;
            }
        } finally {
            data.setScale(originalX, originalY);
        }
    }

    private String equipmentOptionLabel(GameSession.ItemOption option) {
        var gear = (Equipment) session.content().inventory().item(option.itemId());
        return option.unequip() ? "卸下 " + gear.name() : gear.name() + "  x" + session.bag().count(gear.id());
    }

    private float equipmentOptionHeight(GameSession.ItemOption option) {
        boolean icon = artPlan.iconArt().item(option.itemId()) != null;
        float height = equipmentTextHeight(equipmentOptionLabel(option), icon ? 412 : 450, false);
        return icon ? Math.max(32, height) : height;
    }

    /** Use the same width, markup and wrapping as the actual draw, including font descent. */
    private float equipmentTextHeight(String value, float width, boolean markup) {
        boolean previous = font.getData().markupEnabled;
        try {
            font.getData().markupEnabled = markup;
            equipmentTextLayout.setText(font, value, Color.WHITE, width, Align.left, true);
            return Math.max(font.getLineHeight(), equipmentTextLayout.height + Math.abs(font.getDescent()));
        } finally {
            font.getData().markupEnabled = previous;
        }
    }

    private void characterIllustrationScreen(CharacterState member, String illustration) {
        text("人物  /  " + member.growth().name() + "  (" + (characterCursor + 1) + "/" + session.party().size() + ")",
            24, 511, 912, Align.center, Color.valueOf("eacb92"));
        rect(264, 80, 432, 398, Color.valueOf("172c30"));
        staticImageArt.contain(batch, illustration, 368, 104, 224, 336);
        text("左右人物  P / Esc 返回", 44, 38, 872, Align.center, Color.LIGHT_GRAY);
    }

    private void applyExplorationViewport() {
        float scaleX = viewport.getScreenWidth() / WIDTH;
        float scaleY = viewport.getScreenHeight() / HEIGHT;
        int x = viewport.getScreenX() + Math.round(ExplorationCamera.VIEW_LEFT * scaleX);
        int y = viewport.getScreenY() + Math.round(ExplorationCamera.VIEW_BOTTOM * scaleY);
        int width = Math.round(ExplorationCamera.VIEW_WIDTH * scaleX);
        int height = Math.round(ExplorationCamera.VIEW_HEIGHT * scaleY);
        Gdx.gl.glViewport(x, y, width, height);
    }

    private void drawTiledLayers(TiledBlockoutMap tiledMap, TileMap grid, Set<String> layerNames) {
        drawTiledLayers(tiledMap, grid, layerNames, explorationCamera);
    }

    private void drawTiledLayers(TiledBlockoutMap tiledMap, TileMap grid, Set<String> layerNames,
                                 ExplorationCamera camera) {
        drawTiledLayers(tiledMap, grid, layerNames, camera.x(), camera.y());
    }

    private void drawTiledLayers(TiledBlockoutMap tiledMap, TileMap grid, Set<String> layerNames,
                                 float centerX, float centerY) {
        float size = grid.tileSize();
        int firstX = ExplorationCamera.firstVisibleTile(centerX, ExplorationCamera.VIEW_WIDTH,
            grid.columns(), grid.tileSize());
        int endX = ExplorationCamera.endVisibleTile(centerX, ExplorationCamera.VIEW_WIDTH,
            grid.columns(), grid.tileSize());
        int firstY = ExplorationCamera.firstVisibleTile(centerY, ExplorationCamera.VIEW_HEIGHT,
            grid.rows(), grid.tileSize());
        int endY = ExplorationCamera.endVisibleTile(centerY, ExplorationCamera.VIEW_HEIGHT,
            grid.rows(), grid.tileSize());
        for (var layer : tiledMap.tileLayers()) {
            if (!layerNames.contains(layer.name())) {
                continue;
            }
            for (int y = firstY; y < endY; y++) {
                int row = grid.rows() - 1 - y;
                for (int x = firstX; x < endX; x++) {
                    int gid = layer.gidAt(row * grid.columns() + x);
                    if (gid > 0) {
                        tiledArt.drawTile(batch, tiledMap, gid, x * size, y * size, size);
                    }
                }
            }
        }
    }

    private void drawWeather() {
        drawWeather(session.environment());
    }

    private void drawWeather(SceneEnvironment.State state) {
        weatherElapsed = (weatherElapsed + Math.max(0, Gdx.graphics.getDeltaTime())) % 10;
        float left = ExplorationCamera.VIEW_LEFT;
        float bottom = ExplorationCamera.VIEW_BOTTOM;
        float width = ExplorationCamera.VIEW_WIDTH;
        float height = ExplorationCamera.VIEW_HEIGHT;
        float alpha = WeatherOverlay.nightAlpha(state);
        if (alpha > 0) {
            rect(left, bottom, width, height, new Color(.04f, .07f, .16f, alpha));
        }
        var rain = new Color(.72f, .84f, .92f, .40f);
        for (var drop : WeatherOverlay.drops(state, weatherElapsed)) {
            rect(left + drop.x() * width, bottom + drop.y() * height, 1.4f, drop.length() * height, rain);
        }
    }

    private void openingScreen() {
        var frame = openingCinematic.frame();
        if (frame.titleCard()) {
            rect(0, 0, WIDTH, HEIGHT, Color.BLACK);
            text(frame.subtitle(), 0, 306, WIDTH, Align.center, Color.valueOf("eacb92"));
            text("Enter / Space / Esc  跳过序章", 0, 90, WIDTH, Align.center, Color.LIGHT_GRAY);
            return;
        }

        var tiledMap = chapterMaps.map(frame.mapId());
        var grid = tiledMap.collision().grid();
        openingCamera.update(grid, new GroundAnchor(frame.cameraX(), frame.cameraY()), frame.mapId(),
            frame.mapVisit(), Gdx.graphics.getDeltaTime());
        mapCamera.position.set(openingCamera.x(), openingCamera.y(), 0f);
        mapCamera.update();

        batch.end();
        applyExplorationViewport();
        batch.setProjectionMatrix(mapCamera.combined);
        batch.begin();
        drawTiledLayers(tiledMap, grid, Set.of("Ground", "Ground Decoration", "Entities"), openingCamera);
        if (frame.shadowAlpha() > 0) {
            drawOpeningShadow(frame);
        }
        if (frame.heroVisible()) {
            int spriteFrame = StoryArtPlan.walkFrame(frame.walking(), frame.walkProgress());
            actorArt.drawPerson(batch, "player", frame.facing(), spriteFrame,
                frame.heroX(), frame.heroY(), grid.tileSize());
        }
        drawTiledLayers(tiledMap, grid, Set.of("Foreground"), openingCamera);

        batch.end();
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        drawWeather(new SceneEnvironment.State(frame.weather(), frame.light(), frame.outdoors()));
        if (frame.lightningAlpha() > 0) {
            rect(ExplorationCamera.VIEW_LEFT, ExplorationCamera.VIEW_BOTTOM,
                ExplorationCamera.VIEW_WIDTH, ExplorationCamera.VIEW_HEIGHT,
                new Color(.88f, .93f, 1f, frame.lightningAlpha()));
        }
        if (frame.fadeAlpha() > 0) {
            rect(ExplorationCamera.VIEW_LEFT, ExplorationCamera.VIEW_BOTTOM,
                ExplorationCamera.VIEW_WIDTH, ExplorationCamera.VIEW_HEIGHT,
                new Color(0, 0, 0, frame.fadeAlpha()));
        }
        rect(24, 16, WIDTH - 48, 94, Color.valueOf("172c30"));
        text(frame.subtitle(), 44, 82, 872, Align.left, Color.valueOf("eacb92"));
        text("Enter / Space / Esc  跳过序章", 44, 43, 872, Align.right, Color.LIGHT_GRAY);
    }

    private void drawOpeningShadow(OpeningCinematic.Frame frame) {
        var shadow = new Color(.015f, .02f, .025f, frame.shadowAlpha());
        float x = frame.shadowX();
        float y = frame.shadowY();
        rect(x - 8, y + 28, 16, 16, shadow);
        rect(x - 12, y + 8, 24, 25, shadow);
        rect(x - 16, y + 24, 32, 7, shadow);
        rect(x - 10, y, 7, 10, shadow);
        rect(x + 3, y, 7, 10, shadow);
    }

    private void drawSceneArt(RuntimeCoordinator runtime, TileMap grid, SceneArtPlan.Layer layer) {
        if (layer != SceneArtPlan.Layer.SCREEN) {
            var flags = runtime.progress().flags();
            for (var prop : artPlan.sceneArt().placements(runtime.map().id())) {
                if (prop.layer() == layer && prop.visible(flags)) {
                    var anchor = GroundAnchor.atTile(grid, prop.tile().x(), prop.tile().y());
                    staticImageArt.anchored(batch, prop.image(), anchor.x() + prop.offsetX(), anchor.y() + prop.offsetY());
                }
            }
        }
        var view = runtime.sceneEffect();
        if (view == null) {
            return;
        }
        var effect = view.action();
        var clip = artPlan.sceneArt().effect(effect.effectId());
        if (clip.layer() != layer) {
            return;
        }
        String image = clip.frameAt(view.elapsedSeconds());
        if (image == null) {
            return;
        }
        GroundAnchor anchor;
        if (effect.screen()) {
            anchor = new GroundAnchor(WIDTH / 2, HEIGHT / 2);
        } else if (effect.tile() != null) {
            anchor = GroundAnchor.atTile(grid, effect.tile().x(), effect.tile().y());
        } else {
            if (!runtime.movement().positions().containsKey(effect.actorId())) {
                return;
            }
            anchor = runtime.movement().renderAnchor(effect.actorId());
        }
        staticImageArt.anchored(batch, image, anchor.x() + clip.offsetX(), anchor.y() + clip.offsetY());
    }

    private void exploration() {
        var r = session.runtime();
        var map = r.map();
        var grid = map.collision().grid();
        var tiledMap = chapterMaps.map(map.id());
        var view = session.mapView();
        text(view.name() + "  Lv." + session.heroState().level() + "  HP " + session.hero().hp() + "  MP " + session.hero().mp(),
            28, 517, 420, Align.left, Color.valueOf("eacb92"));
        text(isolatedRun == null ? "方向键 移动  E 交互  Esc 菜单" : "方向键 移动  E 交互  Esc 菜单  R RESET",
            415, 517, 515, Align.right, Color.LIGHT_GRAY);

        batch.end();
        applyExplorationViewport();
        var neighbors = chapterMaps.neighbors(map.id());
        explorationCamera.update(grid, r.cameraAnchor(), map.id(), r.mapLoadId(),
            Gdx.graphics.getDeltaTime(), neighbors);
        var cue = r.screenView();
        float cameraX = explorationCamera.x() + (float) cue.shakeX();
        float cameraY = explorationCamera.y() + (float) cue.shakeY();
        if (neighbors.active()) {
            cameraX = neighbors.limits(grid, ExplorationCamera.VIEW_WIDTH).clamp(cameraX);
        }
        mapCamera.position.set(cameraX, cameraY, 0f);
        mapCamera.update();
        batch.setProjectionMatrix(mapCamera.combined);
        batch.begin();

        float size = grid.tileSize();
        for (var tile : neighbors.visibleTiles(grid, cameraX, cameraY,
            ExplorationCamera.VIEW_WIDTH, ExplorationCamera.VIEW_HEIGHT)) {
            tiledArt.drawTile(batch, tile.map(), tile.gid(), tile.x(), tile.y(), size);
        }
        float cullX = neighbors.active() ? cameraX : explorationCamera.x();
        float cullY = neighbors.active() ? cameraY : explorationCamera.y();
        drawTiledLayers(tiledMap, grid, Set.of("Ground", "Ground Decoration", "Entities"), cullX, cullY);
        drawSceneArt(r, grid, SceneArtPlan.Layer.BELOW_ACTORS);
        if (isolatedRun != null) {
            drawIsolatedStationBases(size);
        }

        var mapObjects = session.visibleMapObjects();
        drawMapObjects(mapObjects, grid);
        boolean explicitHints = session.hasTaskHints();
        var taskMarkers = session.taskMarkers();
        if (!explicitHints) {
            for (var marker : session.investigationMarkers()) {
                for (var pos : marker.tiles()) {
                    float x = pos.x() * size;
                    float y = pos.y() * size;
                    rect(x + size * .15f, y + size * .15f, size * .7f, size * .7f, Color.valueOf("534c36"));
                    rect(x + size * .26f, y + size * .26f, size * .48f, size * .48f, Color.valueOf("e4ce8e"));
                    text("!", x, y + size * .77f, size, Align.center, Color.valueOf("302c25"));
                    text(marker.name(), x - 60, y + size * 1.25f, 160, Align.center, Color.WHITE);
                }
            }
        }
        for (var marker : session.restMarkers()) {
            for (var pos : marker.tiles()) {
                float x = pos.x() * size;
                float y = pos.y() * size;
                rect(x + size * .12f, y + size * .12f, size * .76f, size * .76f, Color.valueOf("365d54"));
                rect(x + size * .43f, y + size * .23f, size * .14f, size * .54f, Color.valueOf("dfd8a8"));
                rect(x + size * .23f, y + size * .43f, size * .54f, size * .14f, Color.valueOf("dfd8a8"));
                text(marker.name(), x - 60, y + size * 1.2f, 160, Align.center, Color.WHITE);
            }
        }
        for (var marker : session.lootMarkers()) {
            for (var pos : marker.tiles()) {
                float x = pos.x() * size;
                float y = pos.y() * size;
                // Authored chests already draw their world image; the old marker still supplies the label.
                boolean authored = mapObjects.stream().anyMatch(object -> object.kind() == MapObjectCatalog.Kind.CHEST
                    && marker.id().equals(object.eventId()) && pos.equals(object.tile()));
                if (!authored) {
                    art.drawChest(batch, x, y, size);
                }
                text(marker.name(), x - 60, y + size * 1.2f, 160, Align.center, Color.WHITE);
            }
        }
        for (var marker : EncounterMarkerProjection.collect(session, artPlan)) {
            var pos = marker.anchor();
            float x = (pos.x() + .5f) * size;
            float y = (pos.y() + .5f) * size;
            actorArt.drawPerson(batch, "encounter." + marker.id(), Direction.DOWN, 0, x, y, size);
            text(marker.name(), x - 90, y + size * 2.05f, 180, Align.center, Color.WHITE);
        }
        var leader = MapLeaderAppearance.resolve(artPlan, session);
        var actors = r.movement().positions().keySet().stream().sorted(
            Comparator.<String>comparingDouble(id -> r.movement().renderAnchor(id).y()).reversed()
                .thenComparing(Comparator.naturalOrder())).toList();
        for (String id : actors) {
            var anchor = r.movement().renderAnchor(id);
            float x = anchor.x();
            float y = anchor.y();
            boolean player = id.equals("player");
            var movement = r.movement().process(id);
            int frame = StoryArtPlan.walkFrame(movement != null, movement == null ? 0 : movement.progress());
            var animation = r.animationFrame(id);
            actorArt.drawPerson(batch, player ? leader.spriteActor() : id, r.facing(id),
                animation == null ? frame : animation.spriteFrame(),
                x, y, size, animation == null ? r.pose(id) : animation.pose());
            text(player ? leader.name() : artPlan.actorName(id, view.npcNames().get(id)),
                x - 90, y + size * 2.05f, 180, Align.center, Color.WHITE);
        }
        drawSceneArt(r, grid, SceneArtPlan.Layer.ABOVE_ACTORS);
        drawTiledLayers(tiledMap, grid, Set.of("Foreground"), cullX, cullY);

        // A shop outline is drawn above counter/foreground art, just like actual portal activation tiles.
        drawTaskMarkers(taskMarkers, mapObjects, size);
        drawShopMarkers(size);
        if (isolatedRun != null) {
            drawIsolatedStations(size);
        }

        // Draw the actual activation tile above the environment so door art cannot obscure it.
        portalAngle = ChapterPortals.advanceAngle(portalAngle, Gdx.graphics.getDeltaTime());
        for (var marker : portals.getOrDefault(map.id(), List.of())) {
            float x = marker.tile().x() * size;
            float y = marker.tile().y() * size;
            art.drawPortal(batch, x, y, size, portalAngle, marker.ending());
            text(marker.label(), x + size / 2 - 90, y + size * 1.4f, 180, Align.center,
                marker.ending() ? Color.GOLD : Color.CYAN);
        }

        batch.end();
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        drawWeather();
        drawSceneArt(r, grid, SceneArtPlan.Layer.SCREEN);
        var line = r.dialogue();
        float extra = 0;
        if (line != null && r.prop() == null && r.choicePrompt() == null) {
            layoutDialogue(UiRichText.dialogue(line.text()), 872);
            extra = Math.max(0, dialogueTextLayout.height - 36);
        }
        var dialogueChoice = r.dialogueChoiceView();
        if (dialogueChoice != null) {
            extra = 28 * dialogueChoice.options().size()
                + 28 * dialogueChoice.options().stream().filter(o -> !o.enabled()).count();
        }
        rect(24, 16, WIDTH - 48, 113 + extra, Color.valueOf("172c30"));
        if (r.prop() != null) {
            drawPropPanel(r.prop());
            text("Space / Enter / E  继续", 44, 60, 872, Align.center, Color.LIGHT_GRAY);
        } else if (dialogueChoice != null) {
            text(dialogueChoice.prompt(), 44, 101 + extra, 872, Align.left, Color.valueOf("eacb92"));
            float top = 71 + extra;
            for (var option : dialogueChoice.options()) {
                boolean selected = option.id().equals(dialogueChoice.selectedId());
                if (selected) {
                    rect(36, top - 23, WIDTH - 72, 26, Color.valueOf("395758"));
                }
                text((selected ? " > " : "    ") + option.label(), 44, top, 872, Align.left,
                    selected ? Color.valueOf("eacb92") : option.enabled() ? Color.WHITE : Color.LIGHT_GRAY);
                top -= 28;
                if (!option.enabled()) {
                    text(option.reason(), 72, top, 844, Align.left, Color.LIGHT_GRAY);
                    top -= 28;
                }
            }
            text("Up / Down  选择     Enter / Space / E  确认     Esc  取消",
                44, 42, 872, Align.left, Color.LIGHT_GRAY);
        } else if (r.choicePrompt() != null) {
            text(r.choicePrompt().prompt(), 44, 101, 872, Align.left, Color.valueOf("eacb92"));
            text("Enter / Space  确认     Esc  取消", 44, 60, 872, Align.left, Color.WHITE);
        } else if (line != null) {
            var bust = artPlan.dialogueStage().speaker(artPlan.characterArt(),
                artPlan.identityForActor(line.portraitActor()));
            if (bust != null && 129 + extra + bust.height() <= HEIGHT - 48) {
                staticImageArt.figure(batch, bust, 129 + extra);
                rect(24, 127 + extra, 286, 2, Color.valueOf("bda26e"));
            }
            text(line.speaker(), 44, 112 + extra, 872, Align.left, Color.valueOf("eacb92"));
            font.draw(batch, dialogueTextLayout, 44, 81 + extra);
            text("Space / Enter / E  继续", 580, 42, 335, Align.right, Color.LIGHT_GRAY);
        } else if (r.canSkipParallel()) {
            text("Space / Enter  跳过演出", 44, 60, 872, Align.center, Color.LIGHT_GRAY);
        } else if (isolatedRun != null) {
            text("银两 " + session.silver() + "  /  金疮药 " + session.bag().count("herb")
                + "  /  回气丹 " + session.bag().count("tonic"),
                44, 101, 872, Align.left, Color.valueOf("eacb92"));
            text(session.inlineNotice().isEmpty() ? IsolatedStoryRun.GUIDE : session.inlineNotice(),
                44, 60, 872, Align.left, Color.LIGHT_GRAY);
        } else {
            text(session.objective(), 44, 101, 872, Align.left, Color.valueOf("eacb92"));
            var side = session.storyTasks().stream().filter(task -> !task.main()
                && task.state() == com.valuetodays.rpgnext.core.content.StoryJournal.TaskState.ACTIVE).findFirst();
            if (side.isPresent()) {
                text("支线：" + side.get().objective(), 44, 73, 872, Align.left, Color.LIGHT_GRAY);
            }
            float hintTop = side.isPresent() ? 45 : 60;
            var ready = taskMarkers.stream().filter(marker -> marker.readyTile() != null).findFirst();
            String hint = ready.map(marker -> "E  " + taskLabel(marker.kind()) + "    Esc  游戏菜单")
                .orElse("触碰六芒星切换地图    E  交互    Esc  游戏菜单");
            if (explicitHints && session.inlineNotice().isEmpty()) {
                text(hint, 44, hintTop, 515, Align.left, Color.LIGHT_GRAY);
                drawTaskLegend(hintTop);
            } else {
                text(session.inlineNotice().isEmpty() ? hint : session.inlineNotice(),
                    44, hintTop, 872, Align.left, Color.LIGHT_GRAY);
            }
        }
    }

    private static String statusText(BattleEngine.View view) {
        if (view.hp() == 0) {
            return "倒下";
        }
        var labels = new java.util.ArrayList<String>();
        view.statuses().stream().sorted().map(status -> switch (status) {
            case POISON -> "中毒";
            case SLEEP -> "睡眠";
            case SEAL -> "封印";
            case CONFUSE -> "混乱";
        }).forEach(labels::add);
        if (view.modifiers().values().stream().anyMatch(m -> m.attackPercent() > 0 || m.defensePercent() > 0 || m.speedPercent() > 0)) {
            labels.add("增强");
        }
        if (view.modifiers().values().stream().anyMatch(m -> m.attackPercent() < 0 || m.defensePercent() < 0 || m.speedPercent() < 0)) {
            labels.add("削弱");
        }
        return String.join(" ", labels);
    }

    private String actionText(BattleEngine.ActionRecord action) {
        var b = session.battle();
        String actor = b.combatant(action.actorId()).definition().name();
        String target = action.targetId() == null ? "" : b.combatant(action.targetId()).definition().name();
        return switch (action.outcome()) {
            case ATTACK -> actor + " 攻击 " + target + "  " + action.amount();
            case SKILL -> {
                String skill = b.combatant(action.actorId()).skills().stream()
                    .filter(s -> s.id().equals(action.skillId())).findFirst().map(s -> s.name()).orElse("武学");
                yield action.targetId() == null
                    ? actor + " " + skill + "  影响 " + action.impacts().size() + " 人"
                    : actor + " " + skill + " " + target + "  " + action.amount();
            }
            case ITEM -> actor + " 使用药品 " + target;
            case DEFEND -> actor + " 防御";
            case WAIT -> actor + " 等待";
            case SKIPPED -> actor + " 跳过";
            case POISON -> actor + " 中毒 " + action.amount();
            case STATUS_EXPIRED -> actor + " 状态效果结束";
            case ESCAPE_SUCCEEDED -> actor + " 逃跑成功";
            case ESCAPE_FAILED -> actor + " 逃跑失败";
        };
    }

    private final GlyphLayout battleMeasure = new GlyphLayout();

    private void battleLabel(String value, float x, float y, float width, float size, Color tint) {
        var data = font.getData();
        float sx = data.scaleX;
        float sy = data.scaleY;
        try {
            battleMeasure.setText(font, value);
            float scale = Math.min(size, (width - 2) / Math.max(1, battleMeasure.width));
            data.setScale(sx * scale, sy * scale);
            font.setColor(tint);
            font.draw(batch, value, x, y);
        } finally {
            data.setScale(sx, sy);
        }
    }

    private void battleScreen() {
        battleVisualSeconds += Math.max(0, Gdx.graphics.getDeltaTime());
        var b = session.battle();
        boolean playing = playback != null && !playback.finished();
        var active = playing ? playback.active() : null;
        var views = playing ? playback.visible() : b.combatants();
        text("战斗  ·  回合 " + (b.round() + (!playing && b.pendingTransition() == null && b.result() == BattleEngine.Result.ONGOING ? 1 : 0)),
            24, 510, 910, Align.center, Color.valueOf("eacb92"));
        int allies = (int) views.stream().filter(v -> v.definition().side() == Side.PARTY).count();
        boolean choosing = !playing && b.pendingTransition() == null && b.result() == BattleEngine.Result.ONGOING;
        String highlightedTarget = choosing ? session.selection().highlightedTargetId() : null;
        rect(250, 190, 460, 294, Color.valueOf("172c30"));
        rect(479, 205, 2, 264, Color.valueOf("284144"));
        int party = 0;
        int enemy = 0;
        var effectAnchors = new java.util.HashMap<String, BattleEffectAssets.Point>();
        for (var v : views) {
            boolean ally = v.definition().side() == Side.PARTY;
            String id = v.definition().id();
            var place = BattleStageLayout.place(ally, ally ? party++ : enemy++, ally ? allies : views.size() - allies);
            float x = place.railX();
            float y = place.railTop();
            float scale = place.scale();
            boolean targeted = id.equals(highlightedTarget);
            boolean acting = active != null && id.equals(active.actorId());
            boolean hit = playing && playback.impacted() && active.affects(id);
            int hpDelta = hit ? playback.hpDelta(id) : 0;
            int mpDelta = playing && playback.impacted() ? playback.mpDelta(id) : 0;
            boolean selected = !playing && b.pendingTransition() == null && b.result() == BattleEngine.Result.ONGOING
                && id.equals(session.selection().actorId());
            Color panel = Color.valueOf(ally ? "234555" : "613a34");
            if (acting || selected) {
                panel = Color.valueOf("4a6256");
            }
            if (hit && hpDelta < 0 && playback.phaseProgress() < .45) {
                panel = Color.valueOf("854b40");
            } else if (hit && (hpDelta > 0 || mpDelta > 0)) {
                panel = Color.valueOf("39765f");
            }
            rect(x, y - 92 * scale, 232, 92 * scale, panel);
            Color accent = Color.valueOf(targeted ? "ffcd78" : ally ? "86d7c6" : "e59a83");
            if (acting || selected || targeted) {
                rect(x, y - 92 * scale, 4, 92 * scale, accent);
            }
            float lunge = acting && playback.profile().motion() == BattlePresentationPlan.Motion.LUNGE
                && (active.outcome() == BattleEngine.Outcome.ATTACK || active.outcome() == BattleEngine.Outcome.SKILL)
                ? (float) Math.sin(Math.PI * playback.progress()) * (ally ? 1 : -1) * BattleStageLayout.LUNGE : 0;
            float foot = place.footX() + lunge;
            float base = place.footY();
            rect(foot - 27 * scale, base - 3, 54 * scale, 4, Color.valueOf("102225"));
            if (selected || targeted || acting) {
                rect(foot - 29 * scale, base - 5, 58 * scale, targeted ? 4 : 2, accent);
            }
            effectAnchors.put(id, new BattleEffectAssets.Point(foot, place.effectY()));
            var animation = BattleActorAssets.state(v, playback, battleVisualSeconds);
            if (!battleActorArt.draw(batch, id, animation, foot, base, !ally, scale)) {
                if (v.hp() == 0) {
                    batch.setColor(.47f, .47f, .47f, .7f);
                }
                actorArt.drawPerson(batch, id, ally ? Direction.RIGHT : Direction.LEFT,
                    acting ? 1 : 0, foot, base, 51 * scale);
            }
            batch.setColor(Color.WHITE);
            String status = statusText(v);
            battleLabel(v.definition().name(), x + 12, y - 6 * scale, 210, .91f * scale,
                targeted || selected ? accent : Color.WHITE);
            battleLabel("HP " + v.hp() + "/" + v.definition().maxHp() + "  MP " + v.mp() + "/" + v.definition().maxMp(),
                x + 12, y - 32 * scale, 210, .78f * scale, Color.LIGHT_GRAY);
            float hp = (float) v.hp() / v.definition().maxHp();
            rect(x + 12, y - 57 * scale, 208, 4 * scale, Color.valueOf("16282c"));
            rect(x + 12, y - 57 * scale, 208 * hp, 4 * scale, accent);
            if (hpDelta != 0 || mpDelta != 0) {
                String number = (hpDelta == 0 ? "" : "HP " + signed(hpDelta))
                    + (mpDelta == 0 ? "" : " MP " + signed(mpDelta));
                battleLabel(number, x + 12, y - 65 * scale, 210, .85f * scale,
                    Color.valueOf(hpDelta < 0 ? "ffb49e" : "bbdfab"));
            } else if (!status.isEmpty()) {
                battleLabel(status, x + 12, y - 65 * scale, 210, .76f * scale, Color.valueOf("eacb92"));
            }
        }
        if (playing) {
            battleEffectArt.draw(batch, playback, effectAnchors);
        }
        rect(24, 18, 912, 166, Color.valueOf("172c30"));
        if (playing) {
            iconText(artPlan.iconArt().skill(active.skillId()), actionText(active), 44, 170, 872, Color.WHITE);
            text("行动 " + (playback.index() + 1) + "/" + playback.count(), 44, 126, 872, Align.left, Color.LIGHT_GRAY);
            rect(44, 105, 872, 6, Color.valueOf("263d41"));
            rect(44, 105, 872 * (float) ((playback.index() + playback.progress()) / playback.count()), 6,
                Color.valueOf("eacb92"));
            text("Space 跳过演出", 44, 55, 872, Align.left, Color.valueOf("eacb92"));
            return;
        }
        float y = 174;
        if (session.lastRound() != null && b.result() != BattleEngine.Result.ONGOING) {
            var actions = session.lastRound().actions();
            for (var action : actions.subList(Math.max(0, actions.size() - 3), actions.size())) {
                text(actionText(action), 44, y, 872, Align.left, Color.WHITE);
                y -= 25;
            }
        }
        if (b.result() == BattleEngine.Result.VICTORY) {
            var reward = session.reward();
            String result = session.battleRewardClaimed() ? "胜利  本场奖励已领取"
                : "胜利  获得经验 " + reward.experience() + "  银两 " + reward.silver()
                    + (session.battleSilverLimited() ? "  已达上限" : "");
            text(result,
                44, 92, 872, Align.left, Color.valueOf("eacb92"));
            String drops = session.pendingDrops().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                .map(e -> session.content().inventory().item(e.getKey()).name() + " x" + e.getValue())
                .collect(java.util.stream.Collectors.joining(" / "));
            text("Enter / Space  返回地图  " + drops, 44, 55, 872, Align.left, Color.WHITE);
        } else if (b.result() == BattleEngine.Result.ESCAPED) {
            text("逃跑成功", 44, 92, 872, Align.left, Color.valueOf("eacb92"));
            text("Enter / Space  返回地图", 44, 55, 872, Align.left, Color.WHITE);
        } else if (b.result() == BattleEngine.Result.DEFEAT) {
            text("胜败乃兵家常事", 44, 92, 872, Align.left, Color.valueOf("eacb92"));
            text("Enter / Space  返回菜单", 44, 55, 872, Align.left, Color.WHITE);
        } else if (b.pendingTransition() != null) {
            if (b.pendingMessage() != null) {
                text(b.pendingMessage(), 44, 144, 872, Align.left, Color.WHITE);
            }
            text("Enter / Space  进入下一阶段", 44, 92, 872, Align.left, Color.valueOf("eacb92"));
        } else {
            var selection = session.selection();
            if (selection.ready()) {
                text("指令已选 " + selection.chosen().size() + "  Enter 执行整轮 / Esc 撤回",
                    44, 170, 872, Align.left, Color.valueOf("eacb92"));
                int i = 0;
                boolean icons = selection.chosen().stream().anyMatch(command -> artPlan.iconArt().command(command) != null);
                for (var command : selection.chosen()) {
                    String name = b.combatant(command.actorId()).definition().name();
                    String label = switch (command.kind()) {
                        case ATTACK -> "普攻";
                        case SKILL -> b.combatant(command.actorId()).skills().stream()
                            .filter(skill -> skill.id().equals(command.skillId())).findFirst().orElseThrow().name();
                        case ITEM -> b.medicines().get(command.itemId()).name();
                        case DEFEND -> "防御";
                        case WAIT -> "等待";
                        case ESCAPE -> "逃跑";
                    };
                    String target = command.targetId() != null
                        ? " / " + b.combatant(command.targetId()).definition().name()
                        : "";
                    iconText(artPlan.iconArt().command(command), name + "  " + label + target,
                        44, 133 - (icons ? 35 : 28) * i++, 872, Color.WHITE);
                }
            } else {
                var options = selection.menuEntries();
                var stage = switch (selection.stage()) {
                    case CATEGORY -> "选择指令";
                    case ABILITY -> "选择武学或物品";
                    case TARGET -> "选择目标";
                    case READY -> "";
                };
                battleLabel(b.combatant(selection.actorId()).definition().name() + "  /  " + stage
                    + "   " + (selection.menuCursor() + 1) + "/" + options.size(),
                    44, 171, 496, 1, Color.valueOf("eacb92"));
                int first = selection.menuCursor() / 6 * 6;
                for (int i = first; i < Math.min(first + 6, options.size()); i++) {
                    float rowY = 132 - 36 * ((i - first) % 3);
                    float column = 42 + 442 * ((i - first) / 3);
                    if (i == selection.menuCursor()) {
                        rect(column, rowY - 28, 432, 34, Color.valueOf("4a6256"));
                    }
                    var entry = options.get(i);
                    String icon = artPlan.iconArt().ability(entry.abilityKind(), entry.abilityId());
                    if (icon != null) {
                        staticImageArt.contain(batch, icon, column + 8, rowY - 26, 30, 30);
                    }
                    float inset = icon == null ? 12 : 46;
                    battleLabel(entry.label() + (entry.enabled() ? "" : "  不可用"), column + inset, rowY,
                        422 - inset, 1, entry.enabled() ? Color.WHITE : Color.GRAY);
                }
                battleLabel("上下选择  Enter 确认  Esc 返回", 560, 170, 356, .84f, Color.LIGHT_GRAY);
            }
        }
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }

    @Override public void dispose() {
        if (audio != null) {
            audio.close();
        }
        if (battleEffectArt != null) {
            battleEffectArt.close();
        }
        if (battleActorArt != null) {
            battleActorArt.close();
        }
        if (staticImageArt != null) {
            staticImageArt.close();
        }
        if (actorArt != null) {
            actorArt.close();
        }
        if (art != null) {
            art.close();
        }
        if (tiledArt != null) {
            tiledArt.close();
        }
        if (font != null) {
            font.dispose();
        }
        if (pixel != null) {
            pixel.dispose();
        }
        if (batch != null) {
            batch.dispose();
        }
        if (desktopSmoke && saveDirectory != null) {
            try {
                Files.deleteIfExists(saveDirectory.resolve("manual.sav"));
                Files.deleteIfExists(saveDirectory.resolve("auto.sav"));
                Files.deleteIfExists(saveDirectory.resolve("manual-v5.sav"));
                Files.deleteIfExists(saveDirectory.resolve("auto-v5.sav"));
                Files.delete(saveDirectory);
                smokeDisposed = true;
            } catch (IOException failure) {
                Gdx.app.error("DesktopSmoke", "Isolated save cleanup failed", failure);
            }
        }
    }
}
