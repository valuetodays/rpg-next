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
import com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect;
import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.EventDefinition.PositionTrigger;
import com.valuetodays.rpgnext.core.event.EventDefinition.TransferMap;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
    private float fontScale;
    private String startupError;

    public StoryGame(DoubleSupplier dpiScale) {
        this.dpiScale = java.util.Objects.requireNonNull(dpiScale);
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
            refreshFont();
        } catch (IOException | RuntimeException failure) {
            startupError = "Unable to load game content or Chinese font. See application log.";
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

    private void update() {
        switch (session.mode()) {
            case TITLE -> {
                if (edge(Keys.ENTER)) {
                    session.newGame();
                } else if (edge(Keys.Q) || edge(Keys.ESCAPE)) {
                    Gdx.app.exit();
                }
            }
            case PAUSED -> {
                if (edge(Keys.ENTER) || edge(Keys.ESCAPE)) {
                    session.resume();
                } else if (edge(Keys.N)) {
                    session.newGame();
                } else if (edge(Keys.Q)) {
                    Gdx.app.exit();
                }
            }
            case BATTLE -> updateBattle();
            case EXPLORING -> {
                if (edge(Keys.ESCAPE)) {
                    session.pause();
                    return;
                }
                boolean inDialogue = session.runtime().dialogue() != null;
                boolean confirm = inDialogue && (edge(Keys.SPACE) || edge(Keys.ENTER) || edge(Keys.E));
                boolean interact = !inDialogue && edge(Keys.E);
                session.update(Gdx.graphics.getDeltaTime(), new RuntimeCoordinator.Input(
                    arrow(true), arrow(false), interact, confirm, List.of()));
            }
        }
    }

    private void updateBattle() {
        var b = session.battle();
        if (b.result() != BattleEngine.Result.ONGOING) {
            if (edge(Keys.ENTER) || edge(Keys.SPACE)) {
                session.acknowledgeBattle();
            }
            return;
        }
        // First playable slice is a single controlled hero; party command UI comes in P03.
        var hero = b.combatant(session.hero().definition().id());
        var target = b.combatants().stream().filter(v -> v.definition().side() == Side.ENEMY && v.hp() > 0)
            .findFirst().orElseThrow();
        String id = hero.definition().id();
        BattleEngine.Command command = null;
        if (edge(Keys.NUM_1)) {
            command = BattleEngine.Command.attack(id, target.definition().id());
        } else if (edge(Keys.NUM_2)) {
            var skill = hero.skills().stream().filter(k -> k.effect() == Effect.DAMAGE && hero.mp() >= k.mpCost())
                .findFirst().orElse(null);
            if (skill != null) {
                command = BattleEngine.Command.skill(id, target.definition().id(), skill.id());
            }
        } else if (edge(Keys.NUM_3)) {
            command = BattleEngine.Command.defend(id);
        }
        if (command != null) {
            session.resolveRound(List.of(command));
        }
    }

    @Override public void render() {
        if (startupError == null) {
            try {
                refreshFont();
                update();
            } catch (RuntimeException failure) {
                startupError = "Game error. See application log. Esc to exit.";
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
        } else {
            exploration();
            if (session.mode() == GameSession.Mode.PAUSED) {
                menu(true);
            }
        }
        batch.end();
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

    private void menu(boolean paused) {
        rect(0, 0, WIDTH, HEIGHT, new Color(.06f, .12f, .14f, paused ? .93f : 1));
        rect(275, 125, 410, 285, new Color(.11f, .20f, .21f, 1));
        text(session.content().title(), 0, 375, WIDTH, Align.center, Color.valueOf("eacb92"));
        text(paused ? "暂停" : "序章", 0, 326, WIDTH, Align.center, Color.LIGHT_GRAY);
        text(paused ? "Enter / Esc  继续游戏" : "Enter  开始新游戏",
            0, 267, WIDTH, Align.center, Color.WHITE);
        if (paused) {
            text("N  新游戏将重置当前进度", 0, 218, WIDTH, Align.center, Color.LIGHT_GRAY);
        }
        text("Q  退出游戏", 0, 165, WIDTH, Align.center, Color.LIGHT_GRAY);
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
        text("方向键 移动  E 交谈  Esc 暂停", 415, 517, 515, Align.right, Color.LIGHT_GRAY);
        for (int y = 0; y < grid.rows(); y++) {
            for (int x = 0; x < grid.columns(); x++) {
                var tile = new com.valuetodays.rpgnext.core.TilePosition(x, y);
                boolean blocked = !map.collision().isWalkable(tile);
                Color color = blocked ? Color.valueOf("455a4b")
                    : ((x + y) % 2 == 0 ? Color.valueOf("a6ad78") : Color.valueOf("a1a773"));
                rect(left + x * size, bottom + y * size, size, size, color);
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
                rect(left + pos.x() * size + size * .15f, bottom + pos.y() * size + size * .15f,
                    size * .7f, size * .7f, Color.valueOf("c7aa6a"));
            }
        }
        for (var marker : session.markers()) {
            for (var pos : marker.tiles()) {
                float x = left + (pos.x() + .5f) * size;
                float y = bottom + (pos.y() + .5f) * size;
                rect(x - size * .30f, y, size * .60f, size * .96f, Color.valueOf("9a4739"));
                text(marker.name(), x - 90, y + size * 1.65f, 180, Align.center, Color.WHITE);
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
            rect(x - size * .30f, y, size * .60f, size * .96f,
                player ? Color.valueOf("315a75") : Color.valueOf("80533f"));
            rect(x - size * .19f, y + size * .96f, size * .38f, size * .36f, Color.valueOf("dfb389"));
            text(player ? session.content().playerName() : view.npcNames().get(id),
                x - 90, y + size * 1.85f, 180, Align.center, Color.WHITE);
        }
        var line = r.dialogue();
        rect(24, 16, WIDTH - 48, 113, Color.valueOf("172c30"));
        if (line != null) {
            text(line.speaker(), 44, 112, 220, Align.left, Color.valueOf("eacb92"));
            text(line.text(), 44, 81, 872, Align.left, Color.WHITE);
            text("Space / Enter / E  继续", 580, 42, 335, Align.right, Color.LIGHT_GRAY);
        } else {
            text(session.objective(), 44, 101, 872, Align.left, Color.valueOf("eacb92"));
            text("E  交谈    Esc  暂停", 44, 60, 872, Align.left, Color.LIGHT_GRAY);
        }
    }

    private void battleScreen() {
        var b = session.battle();
        text("战斗  ·  回合 " + (b.round() + (b.result() == BattleEngine.Result.ONGOING ? 1 : 0)),
            24, 510, 910, Align.center, Color.valueOf("eacb92"));
        int party = 0;
        int enemy = 0;
        for (var v : b.combatants()) {
            boolean ally = v.definition().side() == Side.PARTY;
            float x = ally ? 54 : 520;
            float y = 395 - 105 * (ally ? party++ : enemy++);
            rect(x, y - 65, 390, 88, Color.valueOf(ally ? "234555" : "613a34"));
            text(v.definition().name(), x + 14, y + 14, 360, Align.left, Color.WHITE);
            text("HP " + v.hp() + "/" + v.definition().maxHp() + "    MP " + v.mp() + "/" + v.definition().maxMp(),
                x + 14, y - 20, 360, Align.left, Color.LIGHT_GRAY);
        }
        rect(24, 18, 912, 200, Color.valueOf("172c30"));
        float y = 202;
        if (session.lastRound() != null) {
            for (var action : session.lastRound().actions().stream().limit(3).toList()) {
                String actor = b.combatant(action.actorId()).definition().name();
                String target = action.targetId() == null ? "" : b.combatant(action.targetId()).definition().name();
                String detail = switch (action.outcome()) {
                    case ATTACK -> actor + " 攻击 " + target + "  " + action.amount();
                    case SKILL -> actor + " 武学 " + target + "  " + action.amount();
                    case DEFEND -> actor + " 防御";
                    case WAIT -> actor + " 等待";
                    case SKIPPED -> actor + " 跳过";
                    case POISON -> actor + " 中毒 " + action.amount();
                };
                text(detail, 44, y, 872, Align.left, Color.WHITE);
                y -= 28;
            }
        }
        if (b.result() == BattleEngine.Result.VICTORY) {
            var reward = session.reward();
            text("胜利  获得经验 " + reward.experience() + "  银两 " + reward.silver(),
                44, 98, 872, Align.left, Color.valueOf("eacb92"));
            text("Enter / Space  返回地图", 44, 55, 872, Align.left, Color.WHITE);
        } else if (b.result() == BattleEngine.Result.DEFEAT) {
            text("胜败乃兵家常事", 44, 98, 872, Align.left, Color.valueOf("eacb92"));
            text("Enter / Space  返回菜单", 44, 55, 872, Align.left, Color.WHITE);
        } else {
            var hero = b.combatant(session.hero().definition().id());
            var skill = hero.skills().stream().filter(k -> k.effect() == Effect.DAMAGE).findFirst().orElse(null);
            String skillLabel = skill == null ? "2 武学" : "2 " + skill.name() + " (MP " + skill.mpCost() + ")";
            if (skill != null && hero.mp() < skill.mpCost()) {
                skillLabel += " 内力不足";
            }
            text("1 攻击     " + skillLabel + "     3 防御", 44, 55, 872, Align.left, Color.valueOf("eacb92"));
        }
    }

    @Override public void dispose() {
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
