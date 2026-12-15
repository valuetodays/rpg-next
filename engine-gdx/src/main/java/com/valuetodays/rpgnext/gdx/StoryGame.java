package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.EventDefinition.PositionTrigger;
import com.valuetodays.rpgnext.core.event.EventDefinition.TransferMap;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import com.valuetodays.rpgnext.core.content.SaveFile;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleSupplier;

/** P01 playable prologue presentation. Simple original shapes are temporary art, not final assets. */
public final class StoryGame extends ApplicationAdapter {
    private static final float WIDTH = 960;
    private static final float HEIGHT = 540;
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT);
    private final DoubleSupplier dpiScale;
    private GameSession session;
    private SpriteBatch batch;
    private Texture pixel;
    private BitmapFont font;
    private StoryArtPlan artPlan;
    private StoryArt art;
    private StoryAudio audio;
    private BattlePlayback playback;
    private float sceneFade;
    private final boolean desktopSmoke;
    private int smokeFrames;
    private boolean smokePassed;
    private float fontScale;
    private String startupError;
    private int itemCursor;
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

    /** Headless package check: actual bundled content, art mapping and original PCM generation. */
    public static void verifyPackagedContent() throws IOException {
        try (var source = ContentLoader.class.getResourceAsStream("/content/prologue.properties");
             var artSource = StoryGame.class.getResourceAsStream("/content/story-art.properties")) {
            if (source == null || artSource == null) {
                throw new IOException("Missing packaged content or art mapping");
            }
            var pack = ContentLoader.load(new InputStreamReader(source, StandardCharsets.UTF_8));
            StoryArtPlan.load(pack, new InputStreamReader(artSource, StandardCharsets.UTF_8));
            var game = new GameSession(pack);
            game.newGame();
            if (game.mode() != GameSession.Mode.EXPLORING || !game.canSave()) {
                throw new IllegalStateException("Packaged game failed new-game check");
            }
            for (var track : StoryAudioPlan.Track.values()) {
                if (StoryWave.music(track).length <= 44) {
                    throw new IllegalStateException("Empty soundtrack");
                }
            }
        }
    }

    @Override public void create() {
        batch = new SpriteBatch();
        var p = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        p.setColor(Color.WHITE);
        p.fill();
        pixel = new Texture(p);
        p.dispose();
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            if (stream == null) {
                throw new IllegalStateException("Missing bundled prologue");
            }
            try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                session = new GameSession(ContentLoader.load(reader));
            }
            try (var artSource = StoryGame.class.getResourceAsStream("/content/story-art.properties")) {
                if (artSource == null) {
                    throw new IllegalStateException("Missing art metadata");
                }
                artPlan = StoryArtPlan.load(session.content(), new InputStreamReader(artSource, StandardCharsets.UTF_8));
            }
            art = new StoryArt();
            refreshFont();
            audio = new StoryAudio();
        } catch (IOException | RuntimeException failure) {
            startupError = "Unable to load game content, art or Chinese font. See application log.";
            Gdx.app.error("StoryGame", startupError, failure);
            font = new BitmapFont();
        }
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    private void refreshFont() {
        float scale = HudLayout.normalizeScale(dpiScale.getAsDouble());
        if (font == null || fontScale != scale) {
            var next = StoryFont.create(session.content(), scale);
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
            case PAUSED -> {
                if (edge(Keys.S)) {
                    if (session.canSave()) {
                        save(false);
                    } else {
                        saveMessage = "当前无法存档";
                    }
                } else if (edge(Keys.L)) {
                    load(false);
                } else if (edge(Keys.A)) {
                    load(true);
                } else if (edge(Keys.ENTER) || edge(Keys.ESCAPE)) {
                    session.resume();
                    saveMessage = "";
                } else if (edge(Keys.N)) {
                    session.newGame();
                    autoPending = false;
                    saveMessage = "";
                } else if (edge(Keys.Q)) {
                    Gdx.app.exit();
                }
            }
            case BATTLE -> updateBattle();
            case INVENTORY -> updateInventory();
            case SHOP -> updateShop();
            case ENDING -> {
                if (edge(Keys.ENTER) || edge(Keys.ESCAPE)) {
                    session.leaveEnding();
                }
            }
            case EXPLORING -> {
                if (edge(Keys.I)) {
                    session.openInventory();
                    itemCursor = 0;
                    return;
                }
                if (edge(Keys.ESCAPE)) {
                    session.pause();
                    return;
                }
                boolean inDialogue = session.runtime().dialogue() != null;
                boolean confirm = inDialogue && (edge(Keys.SPACE) || edge(Keys.ENTER) || edge(Keys.E));
                boolean interact = !inDialogue && edge(Keys.E);
                long beforeLoad = session.runtime().mapLoadId();
                session.update(Gdx.graphics.getDeltaTime(), new RuntimeCoordinator.Input(
                    arrow(true), arrow(false), interact, confirm, List.of()));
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
        int start = Math.max(0, Math.min(shopCursor - 3, options.size() - 9));
        for (int i = start; i < Math.min(start + 9, options.size()); i++) {
            var option = options.get(i);
            float top = 458 - (i - start) * 34;
            if (i == shopCursor) {
                rect(40, top - 30, 880, 34, Color.valueOf("395a56"));
            }
            text((option.buy() ? "购买 " : "出售 ") + session.content().inventory().item(option.itemId()).name()
                + "    " + option.price() + " 银两    持有 " + session.owned(option.itemId()),
                52, top, 860, Align.left, Color.WHITE);
        }
        text(tradeMessage, 44, 125, 872, Align.left, Color.valueOf("eacb92"));
        text("上下选择  Enter 交易一件  Esc 离开", 44, 65, 872, Align.left, Color.LIGHT_GRAY);
    }

    private void updateInventory() {
        var options = session.itemOptions();
        if (edge(Keys.ESCAPE) || edge(Keys.I)) {
            session.closeInventory();
        } else if (!options.isEmpty()) {
            itemCursor = Math.min(itemCursor, options.size() - 1);
            if (edge(Keys.UP)) {
                itemCursor = Math.floorMod(itemCursor - 1, options.size());
            } else if (edge(Keys.DOWN)) {
                itemCursor = (itemCursor + 1) % options.size();
            } else if (edge(Keys.ENTER)) {
                session.applyItemOption(options.get(itemCursor));
                itemCursor = 0;
            }
        }
    }

    private void inventoryScreen() {
        text("共享背包  /  银两 " + session.silver(), 24, 511, 912, Align.center, Color.valueOf("eacb92"));
        int row = 0;
        for (var entry : session.bag().counts().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).limit(10).toList()) {
            text(session.content().inventory().item(entry.getKey()).name() + "  x" + entry.getValue(),
                48, 459 - row++ * 28, 330, Align.left, Color.WHITE);
        }
        row = 0;
        for (var member : session.party()) {
            var stats = member.battleEntry().definition();
            float top = 459 - row++ * 105;
            text(member.growth().name() + "  Lv." + member.level() + "  HP " + member.hp() + "/" + stats.maxHp()
                + "  MP " + member.mp() + "/" + stats.maxMp(), 420, top, 500, Align.left, Color.WHITE);
            text("攻击 " + stats.attack() + "  防御 " + stats.defense() + "  速度 " + stats.speed(),
                420, top - 27, 500, Align.left, Color.LIGHT_GRAY);
            text(member.equipment().values().stream().map(e -> e.name()).sorted().collect(java.util.stream.Collectors.joining(" / ")),
                420, top - 54, 500, Align.left, Color.LIGHT_GRAY);
        }
        rect(24, 18, 912, 115, Color.valueOf("172c30"));
        var options = session.itemOptions();
        if (options.isEmpty()) {
            text("没有可用操作", 44, 103, 872, Align.left, Color.LIGHT_GRAY);
        } else {
            var option = options.get(Math.min(itemCursor, options.size() - 1));
            var item = session.content().inventory().item(option.itemId());
            String action = option.unequip() ? "卸下" : item instanceof com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment ? "装备" : "使用";
            text(action + " " + item.name() + " / " + session.characters().get(option.actorId()).growth().name()
                + "  (" + (itemCursor + 1) + "/" + options.size() + ")", 44, 103, 872, Align.left, Color.valueOf("eacb92"));
        }
        text("上下选择  Enter 确认  Esc 返回", 44, 58, 872, Align.left, Color.WHITE);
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
        text("主线完成", 120, 200, 720, Align.center, Color.valueOf("eacb92"));
        text("Enter / Esc  返回菜单", 120, 130, 720, Align.center, Color.LIGHT_GRAY);
    }

    private void menu(boolean paused) {
        rect(0, 0, WIDTH, HEIGHT, new Color(.06f, .12f, .14f, paused ? .93f : 1));
        rect(210, 70, 540, 400, new Color(.11f, .20f, .21f, 1));
        text(session.content().title(), 0, 438, WIDTH, Align.center, Color.valueOf("eacb92"));
        text(paused ? "暂停" : "序章", 0, 394, WIDTH, Align.center, Color.LIGHT_GRAY);
        text(paused ? "Enter / Esc  继续游戏" : "Enter  开始新游戏",
            0, 342, WIDTH, Align.center, Color.WHITE);
        text("L  读取手动存档    A  读取自动存档", 0, 290, WIDTH, Align.center, Color.WHITE);
        if (paused) {
            text("S  手动存档    N  重新开始", 0, 238, WIDTH, Align.center, Color.LIGHT_GRAY);
        }
        text("Q  退出游戏", 0, 186, WIDTH, Align.center, Color.LIGHT_GRAY);
        text(saveMessage, 0, 123, WIDTH, Align.center, Color.valueOf("eacb92"));
        text("M  " + audio.label(), 0, 93, WIDTH, Align.center, Color.LIGHT_GRAY);
    }

    private void exploration() {
        var r = session.runtime();
        var map = r.map();
        var grid = map.collision().grid();
        var view = session.content().views().get(map.id());
        float size = Math.min(690f / grid.columns(), 337f / grid.rows());
        float left = (WIDTH - size * grid.columns()) / 2;
        float bottom = 139 + (337 - size * grid.rows()) / 2;
        text(view.name() + "  Lv." + session.heroState().level() + "  HP " + session.hero().hp() + "  MP " + session.hero().mp(), 28, 517, 420, Align.left, Color.valueOf("eacb92"));
        text("方向键 移动  E 交互  I 背包", 415, 517, 515, Align.right, Color.LIGHT_GRAY);
        for (int y = 0; y < grid.rows(); y++) {
            for (int x = 0; x < grid.columns(); x++) {
                var tile = new com.valuetodays.rpgnext.core.TilePosition(x, y);
                boolean blocked = !map.collision().isWalkable(tile);
                art.drawTile(batch, artPlan.theme(map.id()), blocked, x, y, left + x * size, bottom + y * size, size);
            }
        }
        // Only transfer regions get a persistent floor marker. Encounter markers follow repeat eligibility.
        var exits = map.events().stream()
            .filter(event -> event.actions().stream().anyMatch(TransferMap.class::isInstance))
            .flatMap(event -> event.triggers().stream())
            .filter(PositionTrigger.class::isInstance).map(PositionTrigger.class::cast)
            .map(PositionTrigger::regionId).distinct().toList();
        for (String regionId : exits) {
            for (var pos : map.regions().get(regionId).tiles()) {
                art.drawPortal(batch, left + pos.x() * size, bottom + pos.y() * size, size);
            }
        }
        for (var marker : session.investigationMarkers()) {
            for (var pos : marker.tiles()) {
                float x = left + pos.x() * size;
                float y = bottom + pos.y() * size;
                rect(x + size * .15f, y + size * .15f, size * .7f, size * .7f, Color.valueOf("534c36"));
                rect(x + size * .26f, y + size * .26f, size * .48f, size * .48f, Color.valueOf("e4ce8e"));
                text("!", x, y + size * .77f, size, Align.center, Color.valueOf("302c25"));
                text(marker.name(), x - 60, y + size * 1.25f, 160, Align.center, Color.WHITE);
            }
        }
        for (var marker : session.restMarkers()) {
            for (var pos : marker.tiles()) {
                float x = left + pos.x() * size;
                float y = bottom + pos.y() * size;
                rect(x + size * .12f, y + size * .12f, size * .76f, size * .76f, Color.valueOf("365d54"));
                rect(x + size * .43f, y + size * .23f, size * .14f, size * .54f, Color.valueOf("dfd8a8"));
                rect(x + size * .23f, y + size * .43f, size * .54f, size * .14f, Color.valueOf("dfd8a8"));
                text(marker.name(), x - 60, y + size * 1.2f, 160, Align.center, Color.WHITE);
            }
        }
        for (var marker : session.lootMarkers()) {
            for (var pos : marker.tiles()) {
                float x = left + pos.x() * size;
                float y = bottom + pos.y() * size;
                art.drawChest(batch, x, y, size);
                text(marker.name(), x - 60, y + size * 1.2f, 160, Align.center, Color.WHITE);
            }
        }
        for (var marker : session.markers()) {
            for (var pos : marker.tiles()) {
                float x = left + (pos.x() + .5f) * size;
                float y = bottom + (pos.y() + .5f) * size;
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
            float x = left + anchor.x() / grid.tileSize() * size;
            float y = bottom + anchor.y() / grid.tileSize() * size;
            boolean player = id.equals("player");
            var movement = r.movement().process(id);
            int frame = StoryArtPlan.walkFrame(movement != null, movement == null ? 0 : movement.progress());
            art.drawPerson(batch, artPlan.role(id), r.facing(id), frame, x, y, size);
            text(player ? session.content().playerName() : view.npcNames().get(id),
                x - 90, y + size * 2.05f, 180, Align.center, Color.WHITE);
        }
        var line = r.dialogue();
        rect(24, 16, WIDTH - 48, 113, Color.valueOf("172c30"));
        if (line != null) {
            text(line.speaker(), 44, 112, 220, Align.left, Color.valueOf("eacb92"));
            text(line.text(), 44, 81, 872, Align.left, Color.WHITE);
            text("Space / Enter / E  继续", 580, 42, 335, Align.right, Color.LIGHT_GRAY);
        } else {
            text(session.objective(), 44, 101, 872, Align.left, Color.valueOf("eacb92"));
            text(session.notice().isEmpty() ? "E  交互    I  背包    Esc  暂停" : session.notice(),
                44, 60, 872, Align.left, Color.LIGHT_GRAY);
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
