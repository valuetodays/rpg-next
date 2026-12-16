package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.ContentPack;
import com.valuetodays.rpgnext.core.content.ChapterOneMapContent;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import com.valuetodays.rpgnext.core.content.SaveFile;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;

/** P01 playable prologue presentation. Simple original shapes are temporary art, not final assets. */
public final class StoryGame extends ApplicationAdapter {
    private static final float WIDTH = 960;
    private static final float HEIGHT = 540;
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT);
    private final ExplorationCamera explorationCamera = new ExplorationCamera();
    private OrthographicCamera mapCamera;
    private final DoubleSupplier dpiScale;
    private GameSession session;
    private SpriteBatch batch;
    private Texture pixel;
    private BitmapFont font;
    private StoryArtPlan artPlan;
    private StoryArt art;
    private BlockoutArt blockoutArt;
    private ChapterOneTiledMaps chapterMaps;
    private Map<String, List<ChapterPortals.Marker>> portals = Map.of();
    private float portalAngle;
    private double weatherElapsed;
    private StoryAudio audio;
    private BattlePlayback playback;
    private float sceneFade;
    private final boolean desktopSmoke;
    private int smokeFrames;
    private boolean smokePassed;
    private float fontScale;
    private String startupError;
    private int itemCursor;
    private int itemTarget;
    private int menuCursor;
    private int characterCursor;
    private int slotCursor;
    private int gearCursor;
    private boolean choosingGear;
    private int subCursor;
    private MenuPage menuPage = MenuPage.MAIN;
    private enum MenuPage { MAIN, CHARACTERS, SETTINGS, SAVE, EXIT }
    private static final List<String> MENU_ENTRIES = List.of("人物", "物品", "设置", "存档", "退出");
    private int shopCursor;
    private String tradeMessage = "";
    private String saveMessage = "";
    private boolean autoPending;
    private final Path saveDirectory = Path.of(System.getProperty("user.home"), ".rpg-next", "saves");

    public StoryGame(DoubleSupplier dpiScale) {
        this(dpiScale, false);
    }

    public StoryGame(DoubleSupplier dpiScale, boolean desktopSmoke) {
        this.dpiScale = java.util.Objects.requireNonNull(dpiScale);
        this.desktopSmoke = desktopSmoke;
    }

    public boolean smokePassed() { return smokePassed; }

    /** Headless package check: chapter Tiled data, map content, art mapping and audio. */
    public static void verifyPackagedContent() throws IOException {
        try (var source = ContentLoader.class.getResourceAsStream("/content/prologue.properties");
             var artSource = StoryGame.class.getResourceAsStream("/content/chapter-01-story-art.properties")) {
            if (source == null || artSource == null) {
                throw new IOException("Missing packaged base content or chapter art mapping");
            }
            var pack = ContentLoader.load(new InputStreamReader(source, StandardCharsets.UTF_8));
            var maps = ChapterOneTiledMaps.load();
            ChapterOneMapContent chapter;
            try (var chapterSource = ContentLoader.class
                .getResourceAsStream("/content/chapter-01-map-content.properties")) {
                if (chapterSource == null) {
                    throw new IOException("Missing packaged chapter-one map content");
                }
                chapter = ContentLoader.loadChapterMaps(
                    new InputStreamReader(chapterSource, StandardCharsets.UTF_8), maps.spatialCatalog());
            }
            StoryArtPlan.load(pack, chapter, new InputStreamReader(artSource, StandardCharsets.UTF_8));
            ChapterPortals.collect(chapter, maps.spatialCatalog(), pack.ending().flag());
            var game = GameSession.forChapter(pack, chapter);
            game.newGame();
            if (game.mode() != GameSession.Mode.EXPLORING || !game.canSave()
                || !"M01".equals(game.runtime().map().id())) {
                throw new IllegalStateException("Packaged chapter failed new-game check");
            }
            for (var track : StoryAudioPlan.Track.values()) {
                if (StoryWave.music(track).length <= 44) {
                    throw new IllegalStateException("Empty soundtrack");
                }
            }
        }
        BlockoutMapPreviewGame.verifyPackagedMaps();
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
            ContentPack baseContent;
            try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
                if (stream == null) {
                    throw new IllegalStateException("Missing bundled base content");
                }
                try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    baseContent = ContentLoader.load(reader);
                }
            }

            chapterMaps = ChapterOneTiledMaps.load();
            ChapterOneMapContent chapterContent;
            try (var chapterSource = ContentLoader.class
                .getResourceAsStream("/content/chapter-01-map-content.properties")) {
                if (chapterSource == null) {
                    throw new IllegalStateException("Missing chapter-one map content");
                }
                try (var reader = new InputStreamReader(chapterSource, StandardCharsets.UTF_8)) {
                    chapterContent = ContentLoader.loadChapterMaps(reader, chapterMaps.spatialCatalog());
                }
            }
            session = GameSession.forChapter(baseContent, chapterContent);
            portals = ChapterPortals.collect(chapterContent, chapterMaps.spatialCatalog(), baseContent.ending().flag());

            try (var artSource = StoryGame.class
                .getResourceAsStream("/content/chapter-01-story-art.properties")) {
                if (artSource == null) {
                    throw new IllegalStateException("Missing chapter-one art metadata");
                }
                try (var reader = new InputStreamReader(artSource, StandardCharsets.UTF_8)) {
                    artPlan = StoryArtPlan.load(baseContent, chapterContent, reader);
                }
            }
            art = new StoryArt();
            blockoutArt = new BlockoutArt();
            refreshFont();
            audio = new StoryAudio();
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
            var next = StoryFont.create(session.content(), session.chapterMapContent(), scale);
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

    private static boolean edge(int key) {
        return Gdx.input.isKeyJustPressed(key);
    }

    private Direction arrow(boolean pressed) {
        int[] keys = {Keys.LEFT, Keys.RIGHT, Keys.UP, Keys.DOWN};
        Direction[] directions = {Direction.LEFT, Direction.RIGHT, Direction.UP, Direction.DOWN};
        for (int i = 0; i < keys.length; i++) {
            boolean active = pressed ? edge(keys[i]) : Gdx.input.isKeyPressed(keys[i]);
            if (active) {
                return directions[i];
            }
        }
        return null;
    }

    private void save(boolean automatic) {
        try {
            SaveFile.write(saveDirectory.resolve(automatic ? "auto.sav" : "manual.sav"), session.snapshot());
            if (!automatic) {
                saveMessage = "存档成功";
            }
        } catch (IOException | RuntimeException failure) {
            saveMessage = "存档失败";
            Gdx.app.error("Save", saveMessage, failure);
        }
    }

    private void load(boolean automatic) {
        try {
            session.restore(SaveFile.read(saveDirectory.resolve(automatic ? "auto.sav" : "manual.sav")));
            autoPending = false;
            saveMessage = "";
        } catch (IOException | RuntimeException failure) {
            saveMessage = "读档失败";
            Gdx.app.error("Save", saveMessage, failure);
        }
    }

    private void update() {
        if (edge(Keys.M) && audio != null) {
            audio.toggleMute();
        }
        switch (session.mode()) {
            case TITLE -> {
                if (edge(Keys.L)) {
                    load(false);
                } else if (edge(Keys.A)) {
                    load(true);
                } else if (edge(Keys.ENTER)) {
                    session.newGame();
                    autoPending = false;
                    saveMessage = "";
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
                boolean choosing = session.runtime().choicePrompt() != null;
                if (edge(Keys.ESCAPE) && !choosing) {
                    session.pause();
                    menuPage = MenuPage.MAIN;
                    menuCursor = 0;
                    saveMessage = "";
                    return;
                }
                boolean inDialogue = session.runtime().dialogue() != null || session.runtime().prop() != null;
                boolean confirm = (inDialogue || choosing) && (edge(Keys.SPACE) || edge(Keys.ENTER) || edge(Keys.E));
                boolean cancel = choosing && edge(Keys.ESCAPE);
                boolean interact = !inDialogue && !choosing && edge(Keys.E);
                long beforeLoad = session.runtime().mapLoadId();
                session.update(Gdx.graphics.getDeltaTime(), new RuntimeCoordinator.Input(
                    arrow(true), arrow(false), interact, confirm, List.of(), cancel));
                if (session.runtime().mapLoadId() != beforeLoad || session.mode() == GameSession.Mode.ENDING) {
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

    private static int moveCursor(int current, int count) {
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
                        menuPage = MenuPage.CHARACTERS;
                    }
                    case 1 -> {
                        session.openInventory();
                        if (session.mode() == GameSession.Mode.INVENTORY) {
                            itemCursor = 0;
                            itemTarget = 0;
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
                    tradeMessage = "交易成功";
                } catch (IllegalArgumentException | ArithmeticException rejected) {
                    tradeMessage = "交易失败：银两或物品数量不足，或已达上限";
                }
                shopCursor = Math.min(shopCursor, session.tradeOptions().size() - 1);
            }
        }
    }

    private void shopScreen() {
        text(session.shop().name() + "  /  银两 " + session.silver(), 24, 510, 912, Align.center, Color.valueOf("eacb92"));
        var options = session.tradeOptions();
        int start = Math.max(0, Math.min(shopCursor - 3, options.size() - 10));
        rect(24, 105, 410, 373, Color.valueOf("172c30"));
        rect(450, 105, 486, 373, Color.valueOf("172c30"));
        for (int i = start; i < Math.min(start + 10, options.size()); i++) {
            var option = options.get(i);
            float top = 458 - (i - start) * 34;
            if (i == shopCursor) {
                rect(36, top - 28, 386, 32, Color.valueOf("395a56"));
            }
            text((option.buy() ? "购买 " : "出售 ") + session.content().inventory().item(option.itemId()).name()
                + "    " + option.price(), 44, top, 370, Align.left, Color.WHITE);
        }
        if (!options.isEmpty()) {
            var option = options.get(Math.min(shopCursor, options.size() - 1));
            var item = session.content().inventory().item(option.itemId());
            text(item.name(), 468, 452, 450, Align.left, Color.valueOf("eacb92"));
            text("价格 " + option.price() + " 银两  背包 " + session.bag().count(item.id()),
                468, 414, 450, Align.left, Color.WHITE);
            itemDetails(item, 468, 372);
        }
        text(tradeMessage, 44, 91, 872, Align.left, Color.valueOf("eacb92"));
        text("上下选择  Enter 交易一件  Esc 离开", 44, 49, 872, Align.left, Color.LIGHT_GRAY);
    }

    private void itemDetails(com.valuetodays.rpgnext.core.item.ItemDefinition item, float x, float y) {
        for (String line : ItemPresentation.details(session.content(), item)) {
            text(line, x, y, 450, Align.left, Color.LIGHT_GRAY);
            y -= 32;
        }
    }

    private void updateInventory() {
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
        var story = session.storyItems().stream().map(item -> item.name()).collect(java.util.stream.Collectors.joining("、"));
        text("共享背包  /  银两 " + session.silver() + (story.isEmpty() ? "" : "  /  剧情：" + story),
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
                text(session.content().inventory().item(row.itemId()).name() + " x" + row.quantity(), 44, top, 370, Align.left, Color.WHITE);
            }
            var row = rows.get(selected);
            var item = session.content().inventory().item(row.itemId());
            text(item.name(), 468, 452, 450, Align.left, Color.valueOf("eacb92"));
            itemDetails(item, 468, 417);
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

    private void updateBattle() {
        var b = session.battle();
        if (playback != null && !playback.finished()) {
            if (edge(Keys.SPACE)) {
                playback.skip();
            } else {
                var impacts = playback.advance(Gdx.graphics.getDeltaTime());
                // On a long frame, use only the most recent impact rather than stack many sounds.
                if (!impacts.isEmpty()) {
                    audio.cue(StoryAudioPlan.impact(impacts.getLast()));
                }
            }
            if (playback.finished() && b.result() != BattleEngine.Result.ONGOING) {
                audio.cue(b.result() == BattleEngine.Result.VICTORY ? StoryAudioPlan.Cue.VICTORY : StoryAudioPlan.Cue.DEFEAT);
            }
            // Consume this frame's input even if playback finished. No accidental next-round/result confirmation.
            return;
        }
        if (b.result() != BattleEngine.Result.ONGOING) {
            if (edge(Keys.ENTER) || edge(Keys.SPACE)) {
                boolean victory = b.result() == BattleEngine.Result.VICTORY;
                session.acknowledgeBattle();
                playback = null;
                autoPending = victory;
                if (autoPending && session.canSave()) {
                    save(true);
                    autoPending = false;
                }
            }
            return;
        }
        var selection = session.selection();
        if (edge(Keys.ESCAPE)) {
            selection.undo();
        } else if (edge(Keys.UP)) {
            selection.move(-1);
            audio.cue(StoryAudioPlan.Cue.SELECT);
        } else if (edge(Keys.DOWN)) {
            selection.move(1);
            audio.cue(StoryAudioPlan.Cue.SELECT);
        } else if (edge(Keys.ENTER) || edge(Keys.SPACE)) {
            if (selection.ready()) {
                var initial = b.combatants();
                var result = session.resolveRound(selection.commands());
                playback = new BattlePlayback(initial, result.actions(), b.combatants());
            } else {
                selection.choose();
                audio.cue(StoryAudioPlan.Cue.CONFIRM);
            }
        }
    }

    private String optionText(BattleCommandSelection.Option option) {
        return switch (option.command().kind()) {
            case ATTACK -> "攻击 " + option.targetName();
            case SKILL -> option.skillName() + " / " + option.targetName() + " (MP " + option.mpCost() + ")";
            case ITEM -> "使用 " + option.skillName() + " / " + option.targetName();
            case DEFEND -> "防御";
            case WAIT -> "等待";
        };
    }

    @Override public void render() {
        if (startupError == null) {
            try {
                refreshFont();
                var previousMode = session.mode();
                long previousMap = session.runtime() == null ? -1 : session.runtime().mapLoadId();
                var previousDialogue = session.runtime() == null ? null : session.runtime().dialogue();
                if (desktopSmoke) {
                    if (smokeFrames == 1) {
                        session.newGame();
                    }
                } else {
                    update();
                }
                var nextDialogue = session.runtime() == null ? null : session.runtime().dialogue();
                var theme = session.runtime() == null ? null : artPlan.theme(session.runtime().map().id());
                audio.track(StoryAudioPlan.track(session.mode(), theme));
                audio.rain(StoryAudioPlan.rainVolume(session.mode(), session.environment()));
                if (nextDialogue != null && nextDialogue != previousDialogue) {
                    audio.cue(StoryAudioPlan.Cue.CONFIRM);
                }
                long nextMap = session.runtime() == null ? -1 : session.runtime().mapLoadId();
                if (previousMode != session.mode() || previousMap != nextMap) {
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
            if (session.mode() == GameSession.Mode.PAUSED) {
                menu(true);
            }
        }
        if (startupError == null && sceneFade > 0) {
            rect(0, 0, WIDTH, HEIGHT, new Color(.025f, .04f, .045f, .75f * sceneFade / .24f));
        }
        batch.end();
        if (desktopSmoke) {
            if (startupError != null) {
                Gdx.app.exit();
            } else if (++smokeFrames >= 30) {
                smokePassed = session.mode() == GameSession.Mode.EXPLORING;
                Gdx.app.exit();
            }
        }
    }

    private void rect(float x, float y, float w, float h, Color color) {
        batch.setColor(color);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    private void text(String value, float x, float top, float width, int align, Color color) {
        font.setColor(color);
        font.draw(batch, value, x, top, width, align, true);
    }

    private void endingScreen() {
        rect(90, 70, 780, 400, Color.valueOf("1c3435"));
        text(session.content().ending().title(), 120, 420, 720, Align.center, Color.valueOf("eacb92"));
        text(session.content().ending().text(), 150, 340, 660, Align.center, Color.WHITE);
        text("主线完成 · " + ChapterPortals.ENDING_MESSAGE, 120, 200, 720, Align.center, Color.valueOf("eacb92"));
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
        var stats = member.battleEntry().definition();
        var slot = Slot.values()[slotCursor];
        var current = member.equipment().get(slot);
        text("人物  /  " + member.growth().name() + "  (" + (characterCursor + 1) + "/" + session.party().size() + ")",
            24, 511, 912, Align.center, Color.valueOf("eacb92"));
        rect(24, 80, 410, 398, Color.valueOf("172c30"));
        rect(450, 80, 486, 398, Color.valueOf("172c30"));
        art.drawPerson(batch, artPlan.role(member.growth().id()), Direction.DOWN, 0, 77, 363, 43);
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
            text(ItemPresentation.slot(part) + "  /  " + (gear == null ? "未装备" : gear.name()),
                44, top, 370, Align.left, Color.WHITE);
        }
        if (!choosingGear) {
            text(ItemPresentation.slot(slot) + "  /  " + (current == null ? "未装备" : current.name()),
                468, 452, 450, Align.left, Color.valueOf("eacb92"));
            if (current != null) {
                itemDetails(current, 468, 412);
            }
            text("Enter 查看可用装备", 468, 242, 450, Align.left, Color.LIGHT_GRAY);
        } else {
            var options = ItemPresentation.equipmentActions(session, member.growth().id(), slot);
            if (!options.isEmpty()) {
                int selected = Math.min(gearCursor, options.size() - 1);
                int start = Math.max(0, Math.min(selected - 1, options.size() - 3));
                text("选择" + ItemPresentation.slot(slot) + "  (" + (selected + 1) + "/" + options.size() + ")",
                    468, 461, 450, Align.left, Color.valueOf("eacb92"));
                for (int i = start; i < Math.min(start + 3, options.size()); i++) {
                    var option = options.get(i);
                    var gear = (Equipment) session.content().inventory().item(option.itemId());
                    float top = 426 - (i - start) * 30;
                    if (i == selected) {
                        rect(462, top - 25, 462, 29, Color.valueOf("395a56"));
                    }
                    text(option.unequip() ? "卸下 " + gear.name() : gear.name() + "  x" + session.bag().count(gear.id()),
                        468, top, 450, Align.left, Color.WHITE);
                }
                var option = options.get(selected);
                var gear = (Equipment) session.content().inventory().item(option.itemId());
                itemDetails(gear, 468, 327);
                float top = 186;
                for (String line : ItemPresentation.equipmentPreview(member, gear, option.unequip())) {
                    text(line, 468, top, 450, Align.left, Color.valueOf("eacb92"));
                    top -= 25;
                }
            }
        }
        text(saveMessage, 44, 74, 872, Align.left, Color.valueOf("eacb92"));
        text(choosingGear ? "上下选择装备  Enter 确认  Esc 返回" : "左右人物  上下部位  Enter 更换  Esc 返回",
            44, 38, 872, Align.left, Color.LIGHT_GRAY);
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
        float size = grid.tileSize();
        int firstX = explorationCamera.firstTileX(grid);
        int endX = explorationCamera.endTileX(grid);
        int firstY = explorationCamera.firstTileY(grid);
        int endY = explorationCamera.endTileY(grid);
        for (var layer : tiledMap.tileLayers()) {
            if (!layerNames.contains(layer.name())) {
                continue;
            }
            for (int y = firstY; y < endY; y++) {
                int row = grid.rows() - 1 - y;
                for (int x = firstX; x < endX; x++) {
                    int gid = layer.gidAt(row * grid.columns() + x);
                    if (gid > 0) {
                        blockoutArt.drawTile(batch, gid, tiledMap.firstGid(),
                            x * size, y * size, size, size);
                    }
                }
            }
        }
    }

    private void drawWeather() {
        var state = session.environment();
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

    private void exploration() {
        var r = session.runtime();
        var map = r.map();
        var grid = map.collision().grid();
        var tiledMap = chapterMaps.map(map.id());
        var view = session.mapView();
        text(view.name() + "  Lv." + session.heroState().level() + "  HP " + session.hero().hp() + "  MP " + session.hero().mp(),
            28, 517, 420, Align.left, Color.valueOf("eacb92"));
        text("方向键 移动  E 交互  Esc 菜单", 415, 517, 515, Align.right, Color.LIGHT_GRAY);

        batch.end();
        applyExplorationViewport();
        explorationCamera.update(grid, r.movement().renderAnchor(r.cameraActor()), map.id(), r.mapLoadId(),
            Gdx.graphics.getDeltaTime());
        mapCamera.position.set(explorationCamera.x(), explorationCamera.y(), 0f);
        mapCamera.update();
        batch.setProjectionMatrix(mapCamera.combined);
        batch.begin();

        float size = grid.tileSize();
        drawTiledLayers(tiledMap, grid, Set.of("Ground", "Ground Decoration", "Entities"));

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
                art.drawChest(batch, x, y, size);
                text(marker.name(), x - 60, y + size * 1.2f, 160, Align.center, Color.WHITE);
            }
        }
        for (var marker : session.markers()) {
            for (var pos : marker.tiles()) {
                float x = (pos.x() + .5f) * size;
                float y = (pos.y() + .5f) * size;
                var role = artPlan.role("encounter." + marker.id());
                art.drawPerson(batch, role, Direction.DOWN, 0, x, y, size);
                text(marker.name(), x - 90, y + size * 2.05f, 180, Align.center, Color.WHITE);
            }
        }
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
            art.drawPerson(batch, artPlan.role(id), r.facing(id), animation == null ? frame : animation.spriteFrame(),
                x, y, size, animation == null ? r.pose(id) : animation.pose());
            text(player ? session.playerName() : view.npcNames().get(id),
                x - 90, y + size * 2.05f, 180, Align.center, Color.WHITE);
        }
        drawTiledLayers(tiledMap, grid, Set.of("Foreground"));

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
        var line = r.dialogue();
        rect(24, 16, WIDTH - 48, 113, Color.valueOf("172c30"));
        if (r.prop() != null) {
            var prop = r.prop();
            rect(148, 168, WIDTH - 296, 320, Color.valueOf("172c30"));
            art.drawProp(batch, prop.style(), WIDTH / 2f - 52, 342, 104);
            text(prop.title(), 172, 328, WIDTH - 344, Align.center, Color.valueOf("eacb92"));
            text(prop.text(), 188, 282, WIDTH - 376, Align.center, Color.WHITE);
            text("Space / Enter / E  继续", 44, 60, 872, Align.center, Color.LIGHT_GRAY);
        } else if (r.choicePrompt() != null) {
            text(r.choicePrompt().prompt(), 44, 101, 872, Align.left, Color.valueOf("eacb92"));
            text("Enter / Space  确认     Esc  取消", 44, 60, 872, Align.left, Color.WHITE);
        } else if (line != null) {
            text(line.speaker(), 44, 112, 220, Align.left, Color.valueOf("eacb92"));
            text(line.text(), 44, 81, 872, Align.left, Color.WHITE);
            text("Space / Enter / E  继续", 580, 42, 335, Align.right, Color.LIGHT_GRAY);
        } else {
            text(session.objective(), 44, 101, 872, Align.left, Color.valueOf("eacb92"));
            var side = session.storyTasks().stream().filter(task -> !task.main()
                && task.state() == com.valuetodays.rpgnext.core.content.StoryJournal.TaskState.ACTIVE).findFirst();
            if (side.isPresent()) {
                text("支线：" + side.get().objective(), 44, 73, 872, Align.left, Color.LIGHT_GRAY);
            }
            text(session.notice().isEmpty() ? "触碰六芒星切换地图    E  交互    Esc  游戏菜单" : session.notice(),
                44, side.isPresent() ? 45 : 60, 872, Align.left, Color.LIGHT_GRAY);
        }
    }

    private static String statusText(BattleEngine.View view) {
        if (view.hp() == 0) {
            return "倒下";
        }
        return view.statuses().stream().sorted().map(status -> switch (status) {
            case POISON -> "中毒";
            case SLEEP -> "睡眠";
            case SEAL -> "封印";
            case CONFUSE -> "混乱";
        }).collect(java.util.stream.Collectors.joining(" "));
    }

    private String actionText(BattleEngine.ActionRecord action) {
        var b = session.battle();
        String actor = b.combatant(action.actorId()).definition().name();
        String target = action.targetId() == null ? "" : b.combatant(action.targetId()).definition().name();
        return switch (action.outcome()) {
            case ATTACK -> actor + " 攻击 " + target + "  " + action.amount();
            case SKILL -> actor + " 武学 " + target + "  " + action.amount();
            case ITEM -> actor + " 使用药品 " + target;
            case DEFEND -> actor + " 防御";
            case WAIT -> actor + " 等待";
            case SKIPPED -> actor + " 跳过";
            case POISON -> actor + " 中毒 " + action.amount();
        };
    }

    private void battleScreen() {
        var b = session.battle();
        boolean playing = playback != null && !playback.finished();
        var active = playing ? playback.active() : null;
        var views = playing ? playback.visible() : b.combatants();
        text("战斗  ·  回合 " + (b.round() + (!playing && b.result() == BattleEngine.Result.ONGOING ? 1 : 0)),
            24, 510, 910, Align.center, Color.valueOf("eacb92"));
        int party = 0;
        int enemy = 0;
        for (var v : views) {
            boolean ally = v.definition().side() == Side.PARTY;
            String id = v.definition().id();
            float x = ally ? 54 : 520;
            float y = 437 - 73 * (ally ? party++ : enemy++);
            boolean acting = active != null && id.equals(active.actorId());
            boolean hit = playing && playback.impacted() && id.equals(active.targetId());
            int hpDelta = hit ? playback.hpDelta(id) : 0;
            int mpDelta = playing && playback.impacted() ? playback.mpDelta(id) : 0;
            boolean selected = !playing && b.result() == BattleEngine.Result.ONGOING
                && id.equals(session.selection().actorId());
            Color panel = Color.valueOf(ally ? "234555" : "613a34");
            if (acting || selected) {
                panel = Color.valueOf("4a6256");
            }
            if (hit && hpDelta < 0 && playback.progress() < .68) {
                panel = Color.valueOf("854b40");
            } else if (hit && (hpDelta > 0 || mpDelta > 0)) {
                panel = Color.valueOf("39765f");
            }
            rect(x, y - 44, 390, 67, panel);
            float lunge = acting && (active.outcome() == BattleEngine.Outcome.ATTACK
                || active.outcome() == BattleEngine.Outcome.SKILL)
                ? (float) Math.sin(Math.PI * playback.progress()) * (ally ? 12 : -12) : 0;
            if (v.hp() == 0) {
                batch.setColor(.47f, .47f, .47f, .7f);
            }
            art.drawPerson(batch, artPlan.role(id), ally ? Direction.RIGHT : Direction.LEFT,
                acting ? 1 : 0, x + 31 + lunge, y - 42, 31);
            batch.setColor(Color.WHITE);
            String status = statusText(v);
            text(v.definition().name() + (status.isEmpty() ? "" : "  " + status), x + 61, y + 16, 313, Align.left, Color.WHITE);
            text("HP " + v.hp() + "/" + v.definition().maxHp() + "  MP " + v.mp() + "/" + v.definition().maxMp(),
                x + 61, y - 8, 313, Align.left, Color.LIGHT_GRAY);
            float hp = (float) v.hp() / v.definition().maxHp();
            rect(x + 61, y - 35, 300, 5, Color.valueOf("16282c"));
            rect(x + 61, y - 35, 300 * hp, 5, Color.valueOf(ally ? "73ab88" : "cf8069"));
            if (hpDelta != 0 || mpDelta != 0) {
                String number = (hpDelta == 0 ? "" : "HP " + signed(hpDelta))
                    + (mpDelta == 0 ? "" : " MP " + signed(mpDelta));
                float rise = (float) playback.progress() * 13;
                rect(x + 185, y + 8 + rise, 198, 25, Color.valueOf("172c30"));
                text(number, x + 190, y + 31 + rise, 187, Align.right,
                    Color.valueOf(hpDelta < 0 ? "ffb49e" : "bbdfab"));
            }
        }
        rect(24, 18, 912, 200, Color.valueOf("172c30"));
        if (playing) {
            text(actionText(active), 44, 191, 872, Align.left, Color.WHITE);
            text("行动 " + (playback.index() + 1) + "/" + playback.count(), 44, 142, 872, Align.left, Color.LIGHT_GRAY);
            rect(44, 105, 872, 6, Color.valueOf("263d41"));
            rect(44, 105, 872 * (float) ((playback.index() + playback.progress()) / playback.count()), 6,
                Color.valueOf("eacb92"));
            text("Space 跳过演出", 44, 55, 872, Align.left, Color.valueOf("eacb92"));
            return;
        }
        float y = 202;
        if (session.lastRound() != null) {
            var actions = session.lastRound().actions();
            for (var action : actions.subList(Math.max(0, actions.size() - 3), actions.size())) {
                text(actionText(action), 44, y, 872, Align.left, Color.WHITE);
                y -= 28;
            }
        }
        if (b.result() == BattleEngine.Result.VICTORY) {
            var reward = session.reward();
            text("胜利  获得经验 " + reward.experience() + "  银两 " + reward.silver(),
                44, 98, 872, Align.left, Color.valueOf("eacb92"));
            String drops = session.pendingDrops().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                .map(e -> session.content().inventory().item(e.getKey()).name() + " x" + e.getValue())
                .collect(java.util.stream.Collectors.joining(" / "));
            text("Enter / Space  返回地图  " + drops, 44, 55, 872, Align.left, Color.WHITE);
        } else if (b.result() == BattleEngine.Result.DEFEAT) {
            text("胜败乃兵家常事", 44, 98, 872, Align.left, Color.valueOf("eacb92"));
            text("Enter / Space  返回菜单", 44, 55, 872, Align.left, Color.WHITE);
        } else {
            var selection = session.selection();
            if (selection.ready()) {
                text("指令已选 " + selection.chosen().size() + "  Enter 执行整轮 / Esc 撤回",
                    44, 55, 872, Align.left, Color.valueOf("eacb92"));
            } else {
                var options = selection.options();
                var option = options.get(selection.cursor());
                text(b.combatant(selection.actorId()).definition().name() + "  "
                    + (selection.cursor() + 1) + "/" + options.size() + "  " + optionText(option),
                    44, 87, 872, Align.left, Color.valueOf("eacb92"));
                text("上下选择  Enter 确认  Esc 撤回", 44, 55, 872, Align.left, Color.LIGHT_GRAY);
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
        if (art != null) {
            art.close();
        }
        if (blockoutArt != null) {
            blockoutArt.close();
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
    }
}
