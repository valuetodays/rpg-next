package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.valuetodays.rpgnext.core.WorldGeometry;
import java.util.EnumSet;
import java.util.ArrayList;
import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.GridMovement;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import java.util.Locale;
import java.util.List;
import java.util.function.DoubleSupplier;
import com.badlogic.gdx.utils.Align;
import com.valuetodays.rpgnext.gdx.ExperimentMap.Layer;

/** V03.05 movement and map-event experiment, not production gameplay. */
public final class RpgNextGame extends ApplicationAdapter {
    private final OrthographicCamera camera = new OrthographicCamera();
    private final ExtendViewport world = new ExtendViewport(640,360,camera);
    private final ScreenViewport ui = new ScreenViewport();
    private final Vector2 mouse = new Vector2();
    private SpriteBatch batch;
    private BitmapFont font, tileFont;
    private final Vector2 playerScreen = new Vector2();
    private Texture pixel;
    private final EventFixtures fixtures = new EventFixtures();
    private boolean failNextTransfer;
    private final RuntimeCoordinator runtime = new RuntimeCoordinator(fixtures.catalog(), EventFixtures.LARGE,
        (destination, spawn) -> {
            if (failNextTransfer) {
                failNextTransfer = false;
                throw new IllegalStateException("Diagnostic transfer preparation failure");
            }
        });
    private ExperimentMap map = fixtures.visual(runtime.map().id());
    private GridMovement movement = runtime.movement();
    private String activeNpc = "npc-0";
    private boolean slowMovement;
    private boolean eventHud;
    private boolean collisionDebug = true;
    private final EnumSet<Layer> visibleLayers = EnumSet.allOf(Layer.class);
    private boolean debug = true;
    private boolean ySorting = true, shortTrees = false;
    private final ArrayList<RenderEntity> renderOrder = new ArrayList<>();
    private static final java.util.List<RenderEntity.Part> PLAYER_PARTS = java.util.List.of(
        new RenderEntity.Part(-16,0,32,64,.2f,.9f,.5f)
    );
    private boolean follow = true;
    private boolean hud = true, reserved = false;
    private final DoubleSupplier dpiScale;
    private HudLayout hudLayout;
    private int hudOffset;
    private float fontScale;

    public RpgNextGame(DoubleSupplier dpiScale) {
        this.dpiScale = java.util.Objects.requireNonNull(dpiScale);
    }
    @Override public void create() {
        batch = new SpriteBatch();
        tileFont = new BitmapFont();
        tileFont.getData().setScale(.48f);
        Pixmap p = new Pixmap(1,1,Pixmap.Format.RGBA8888);
        p.setColor(1,1,1,1); p.fill();
        pixel = new Texture(p); p.dispose();
        resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
    }
    @Override public void resize(int width,int height) {
        if(width<=0 || height<=0) {
            return;
        }
        hudLayout = HudLayout.of(width, height, dpiScale.getAsDouble(), hud);
        if (font == null || fontScale != hudLayout.scale()) {
            var nextFont = HudFont.create(hudLayout.scale());
            if (font != null) {
                font.dispose();
            }
            font = nextFont;
            fontScale = hudLayout.scale();
        }
        hudOffset = Math.min(hudOffset, hudLayout.maxOffset());
        world.update(width, height - hudLayout.reservePixels(reserved), false);
        ui.setUnitsPerPixel(1f / hudLayout.scale());
        ui.update(width, height, true);
        clampCamera();
    }
    private void clampCamera() {
        camera.position.x = WorldGeometry.camera(camera.position.x,map.grid().worldWidth(),world.getWorldWidth());
        camera.position.y = WorldGeometry.camera(camera.position.y,map.grid().worldHeight(),world.getWorldHeight());
        camera.update();
    }
    private void rect(float x,float y,float w,float h,float r,float g,float b) {
        batch.setColor(r,g,b,1); batch.draw(pixel,x,y,w,h);
    }
    private void toggleLayer(Layer layer) {
        if (!visibleLayers.remove(layer)) {
            visibleLayers.add(layer);
        }
    }
    private void drawLayer(Layer layer) {
        for (ExperimentMap.VisualRect r : map.rectangles()) {
            if (r.layer() == layer) {
                rect(r.x(), r.y(), r.width(), r.height(), r.red(), r.green(), r.blue());
            }
        }
    }
    private void prepareEntities(float px, float py) {
        renderOrder.clear();
        if (!visibleLayers.contains(Layer.ENTITIES)) {
            return;
        }
        for (var entity : map.entities(shortTrees)) {
            renderOrder.add(map.runtimeEntity(entity,movement));
        }
        renderOrder.add(new RenderEntity("player", new GroundAnchor(px,py), PLAYER_PARTS));
        if (ySorting) {
            renderOrder.sort(RenderEntity.DRAW_ORDER);
        }
    }
    private void drawEntity(RenderEntity e) {
        for (RenderEntity.Part p : e.parts())
            rect(e.anchor().x()+p.x(),e.anchor().y()+p.y(),p.width(),p.height(),p.red(),p.green(),p.blue());
    }
    private void drawEntityDebug(RenderEntity e) {
        var b = e.bounds();
        rect(b.x(),b.y(),b.width(),1,.9f,.92f,.96f);
        rect(b.x(),b.y()+b.height()-1,b.width(),1,.9f,.92f,.96f);
        rect(b.x(),b.y(),1,b.height(),.9f,.92f,.96f);
        rect(b.x()+b.width()-1,b.y(),1,b.height(),.9f,.92f,.96f);
        float ax=e.anchor().x(), ay=e.anchor().y();
        rect(ax-3,ay-3,6,6,1,.78f,.12f);
        batch.setColor(1,1,1,1);
        tileFont.draw(batch,e.id()+" Y="+(int)ay,ax+5,ay-3);
    }
    private String orderLine(int from, int to) {
        StringBuilder line = new StringBuilder();
        for (int i=from; i<Math.min(to,renderOrder.size()); i++) {
            var e=renderOrder.get(i);
            if (i>from) {
                line.append(" | ");
            }
            line.append(i+1).append(". ").append(e.id()).append(":").append((int)e.anchor().y());
        }
        return line.toString();
    }
    private String layerStatus(Layer layer) {
        return visibleLayers.contains(layer) ? "ON" : "OFF";
    }
    private void drawCollisionTile(TilePosition pos, int tile, float r, float g, float b) {
        float x=pos.x()*tile, y=pos.y()*tile;
        rect(x,y,tile,2,r,g,b);
        rect(x,y+tile-2,tile,2,r,g,b);
        rect(x,y,2,tile,r,g,b);
        rect(x+tile-2,y,2,tile,r,g,b);
    }

    private void drawCollisionDebug(int tile) {
        for (var pos : map.collision().blocked()) {
            drawCollisionTile(pos,tile,1,.25f,.25f);
        }
        for (var id : map.npcSpawns().keySet()) {
            drawCollisionTile(movement.position(id),tile,1,.68f,.1f);
        }
        drawCollisionTile(movement.position("player"),tile,.15f,1,.65f);
        for (var target : movement.reservations().keySet()) {
            drawCollisionTile(target,tile,.2f,.55f,1);
        }
    }

    private Direction arrow(boolean justPressed) {
        if (arrowActive(Input.Keys.LEFT, justPressed)) {
            return Direction.LEFT;
        } else if (arrowActive(Input.Keys.RIGHT, justPressed)) {
            return Direction.RIGHT;
        } else if (arrowActive(Input.Keys.UP, justPressed)) {
            return Direction.UP;
        } else if (arrowActive(Input.Keys.DOWN, justPressed)) {
            return Direction.DOWN;
        }
        return null;
    }

    private boolean arrowActive(int key, boolean justPressed) {
        return justPressed ? Gdx.input.isKeyJustPressed(key) : Gdx.input.isKeyPressed(key);
    }

    private RuntimeCoordinator.MoveInput npcInput() {
        var current = movement.position(activeNpc);
        var start = map.npcSpawns().get(activeNpc);
        return new RuntimeCoordinator.MoveInput(activeNpc, current.equals(start) ? Direction.UP : Direction.DOWN);
    }

    private void selectNextNpc() {
        var ids = map.npcSpawns().keySet().stream().sorted().toList();
        activeNpc = ids.get((ids.indexOf(activeNpc) + 1) % ids.size());
    }

    private void syncRuntimeMap() {
        map = fixtures.visual(runtime.map().id());
        movement = runtime.movement();
        var player = movement.position("player");
        activeNpc = map.npcSpawns().entrySet().stream().min(
            java.util.Comparator.<java.util.Map.Entry<String, TilePosition>>comparingInt(entry ->
                Math.abs(entry.getValue().x() - player.x()) + Math.abs(entry.getValue().y() - player.y()))
                .thenComparing(java.util.Map.Entry::getKey)).orElseThrow().getKey();
        follow = true;
    }

    private void drawEventRegions(int tile) {
        for (var region : runtime.map().regions().values()) {
            for (var pos : region.tiles()) {
                float x = pos.x() * tile;
                float y = pos.y() * tile;
                rect(x + 4, y + 4, tile - 8, 2, .15f, .85f, .95f);
                rect(x + 4, y + tile - 6, tile - 8, 2, .15f, .85f, .95f);
                batch.setColor(1, 1, 1, 1);
                if (!region.id().equals("overlap")) {
                    tileFont.draw(batch, region.id(), x + 3, y + 12);
                }
            }
        }
    }

    private List<String> eventLines() {
        var active = runtime.activeEvent();
        var queue = runtime.pendingEvents();
        var current = runtime.history();
        var previous = runtime.previousHistory();
        var lines = new ArrayList<String>();
        lines.add("V03.05 | E: interact | SPACE: confirm | J: movement HUD");
        lines.add("Map: " + runtime.map().id() + " | Load: " + runtime.mapLoadId()
            + " | Player: " + movement.position("player"));
        lines.add("Facing: " + runtime.facing("player") + " | Locked: " + runtime.locked("player")
            + " | Release required: " + runtime.suppressingArrows());
        lines.add("O: select NPC | N: move " + activeNpc + " | Locked: " + runtime.locked(activeNpc));
        lines.add(actorText(activeNpc));
        lines.add("Active: " + (active == null ? "none" : active.eventId() + " / " + active.phase()));
        lines.add("Actor: " + (active == null ? "-" : active.fact().actorId())
            + " | Action index (0-based): " + (active == null ? "-" : active.actionIndex()));
        lines.add("Locks: " + (active == null ? "-" : active.locks().stream().sorted().toList()));
        lines.add("Queue (" + queue.size() + "): " + queue.stream().map(EventScheduler.ExecutionView::eventId).toList());
        lines.add("Flag enabled: " + runtime.progress().flag("enabled") + " | Once: "
            + runtime.progress().completedOnce().size() + " | Per-load: " + runtime.completedPerLoad().size());
        lines.add("L: fail next transfer | Armed: " + failNextTransfer
            + " | Attempted: " + runtime.progress().flag("transfer_attempted"));
        lines.add("Latest message: " + current.reversed().stream().filter(t ->
            "SHOW_MESSAGE".equals(t.actionType()) && t.outcome() == EventScheduler.Outcome.SUCCESS)
            .map(EventScheduler.Trace::detail).findFirst().orElse("-"));
        lines.add("Recent current-map events (newest first)");
        for (int i = 0; i < 5; i++) {
            lines.add(i < current.size() ? traceText(current.get(current.size() - 1 - i)) : "-");
        }
        lines.add("Previous map (last 2 records):");
        for (int i = 0; i < 2; i++) {
            lines.add(i < previous.size() ? traceText(previous.get(previous.size() - 1 - i)) : "-");
        }
        return lines;
    }

    private String traceText(EventScheduler.Trace t) {
        return t.eventId() + " " + t.state() + " "
            + (t.outcome() == null ? "" : t.actionType() + " " + t.outcome() + " ") + t.detail();
    }

    private String actorText(String id) {
        var tile = movement.position(id);
        var p = movement.process(id);
        var anchor = movement.renderAnchor(id);
        String target = p == null ? "-" : p.target().x() + "," + p.target().y();
        return String.format(Locale.ROOT,
            "%s %s | Logical: %d,%d | Target: %s | Render anchor: %.2f,%.2f",
            id, movement.state(id), tile.x(), tile.y(), target, anchor.x(), anchor.y());
    }

    private String timeText(String id) {
        var p = movement.process(id);
        if (p == null) {
            return "Elapsed / Duration: - | Progress: -";
        }
        return String.format(Locale.ROOT, "Elapsed / Duration: %.1f / %.1f ms | Progress: %.1f%%",
            p.elapsedSeconds() * 1000, p.durationSeconds() * 1000, p.progress() * 100);
    }

    private String attemptText(GridMovement.Attempt attempt) {
        if (attempt == null) {
            return "none";
        }
        return attempt.direction()+" -> ("+attempt.target().x()+","+attempt.target().y()+") "
            +attempt.result()+(attempt.blockingEntity()==null?"":" | Blocker: "+attempt.blockingEntity());
    }

    @Override public void render() {
        if (HudLayout.normalizeScale(dpiScale.getAsDouble()) != fontScale) {
            resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.PAGE_UP)) {
            hudOffset = hudLayout.page(hudOffset, -1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.PAGE_DOWN)) {
            hudOffset = hudLayout.page(hudOffset, 1);
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
            toggleLayer(Layer.GROUND);
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
            toggleLayer(Layer.DECORATION);
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
            toggleLayer(Layer.ENTITIES);
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
            toggleLayer(Layer.FOREGROUND);
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.V)) {
            debug=!debug;
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.Y)) {
            ySorting=!ySorting;
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            shortTrees=!shortTrees;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.X)) {
            collisionDebug = !collisionDebug;
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.G) || Gdx.input.isKeyJustPressed(Input.Keys.NUM_5)) {
            hud=!hud; resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.H)) {
            reserved=!reserved; resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            slowMovement = !slowMovement;
            runtime.setConfig(slowMovement ? MovementConfig.SLOW : MovementConfig.NORMAL);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.J)) {
            eventHud = !eventHud;
            hudOffset = 0;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.O)) {
            selectNextNpc();
        }
        if (eventHud && Gdx.input.isKeyJustPressed(Input.Keys.L)) {
            failNextTransfer = !failNextTransfer;
        }
        boolean switchedMap = Gdx.input.isKeyJustPressed(Input.Keys.TAB);
        if (switchedMap) {
            failNextTransfer = false;
            String nextId = runtime.map().id().equals(EventFixtures.LARGE) ? EventFixtures.SMALL : EventFixtures.LARGE;
            var next = fixtures.visual(nextId);
            runtime.resetMap(nextId, new TilePosition(next.grid().columns() / 2, next.grid().rows() / 2));
            syncRuntimeMap();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.C)) {
            follow = !follow;
        }
        if (!switchedMap) {
            long before = runtime.mapLoadId();
            var npcMoves = Gdx.input.isKeyJustPressed(Input.Keys.N) ? List.of(npcInput())
                : List.<RuntimeCoordinator.MoveInput>of();
            runtime.advanceFrame(Gdx.graphics.getDeltaTime(), new RuntimeCoordinator.Input(
                arrow(true), arrow(false), Gdx.input.isKeyJustPressed(Input.Keys.E),
                Gdx.input.isKeyJustPressed(Input.Keys.SPACE), npcMoves));
            if (runtime.mapLoadId() != before) {
                syncRuntimeMap();
            }
        }
        int cols = map.grid().columns(), rows = map.grid().rows(), tile = map.grid().tileSize();
        var player = movement.position("player");
        int x=player.x(), y=player.y();
        var anchor = movement.renderAnchor("player");
        float px=anchor.x(), py=anchor.y();
        if(follow) {
            camera.position.set(px,py,0);
        }
        else {
            float d=240*Math.min(Gdx.graphics.getDeltaTime(),0.1f);
            if(Gdx.input.isKeyPressed(Input.Keys.A)) {
                camera.position.x-=d;
            }
            if(Gdx.input.isKeyPressed(Input.Keys.D)) {
                camera.position.x+=d;
            }
            if(Gdx.input.isKeyPressed(Input.Keys.W)) {
                camera.position.y+=d;
            }
            if(Gdx.input.isKeyPressed(Input.Keys.S)) {
                camera.position.y-=d;
            }
        }
        clampCamera();
        Gdx.gl.glClearColor(.055f,.075f,.095f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        world.apply();
        world.unproject(mouse.set(Gdx.input.getX(),Gdx.input.getY()));
        int mx=WorldGeometry.tile(mouse.x,tile), my=WorldGeometry.tile(mouse.y,tile);
        batch.setProjectionMatrix(camera.combined); batch.begin();
        int left=Math.max(0,WorldGeometry.tile(camera.position.x-world.getWorldWidth()/2,tile));
        int right=Math.min(cols-1,WorldGeometry.tile(camera.position.x+world.getWorldWidth()/2,tile));
        int bottom=Math.max(0,WorldGeometry.tile(camera.position.y-world.getWorldHeight()/2,tile));
        int topTile=Math.min(rows-1,WorldGeometry.tile(camera.position.y+world.getWorldHeight()/2,tile));
        // Fixed world pass order. UI uses its own viewport after the world batch.
        if(visibleLayers.contains(Layer.GROUND)) {
            for(int j=bottom;j<=topTile;j++) for(int i=left;i<=right;i++) {
                float shade=(i+j)%2==0?.24f:.32f;
                rect(i*tile,j*tile,tile-1,tile-1,shade,shade+.08f,shade+.12f);
            }
        }
        if(visibleLayers.contains(Layer.DECORATION)) {
            drawLayer(Layer.DECORATION);
        }
        // V02 diagnostic overlays are independent of the content layers.
        if(debug) {
            if (!hudLayout.overHud(Gdx.input.getY()) && map.grid().contains(mx,my)) {
                rect(mx*tile,my*tile,tile-1,tile-1,.7f,.6f,.2f);
            }
            for(int i=0;i<=cols;i+=5) rect(i*tile,0,1,rows*tile,.65f,.72f,.76f);
            for(int j=0;j<=rows;j+=5) rect(0,j*tile,cols*tile,1,.65f,.72f,.76f);
            batch.setColor(1,1,1,1);
            for(int j=bottom;j<=topTile;j++) for(int i=left;i<=right;i++)
                tileFont.draw(batch,i+","+j,i*tile+2,j*tile+tile-2);
        }
        prepareEntities(px,py);
        for (RenderEntity entity : renderOrder) drawEntity(entity);
        if(visibleLayers.contains(Layer.FOREGROUND)) {
            drawLayer(Layer.FOREGROUND);
        }
        if (collisionDebug) {
            drawCollisionDebug(tile);
        }
        if (debug && eventHud) {
            drawEventRegions(tile);
        }
        world.project(playerScreen.set(px,py));
        if(debug) {
            // Diagnostic bounds and anchors are drawn after foreground, independently of its visibility.
            for (RenderEntity entity : renderOrder) drawEntityDebug(entity);
            float cx=camera.position.x, cy=camera.position.y;
            rect(cx-8,cy-.5f,16,1,1,1,1);
            rect(cx-.5f,cy-8,1,16,1,1,1);
        }
        batch.setColor(1,1,1,1); batch.end();
        if (!hud || hudLayout.visibleRows() == 0) {
            return;
        }
        var lines = List.of(
            "V03.05 | Arrows: move | TAB: map | C: follow | J: events",
            "Map: "+cols+" x "+rows+" | Player tile: "+x+","+y+" | World: "+px+","+py,
            "Camera: "+camera.position.x+","+camera.position.y+" | Follow: "+follow,
            "Mouse tile: "+mx+","+my+" | World: "+(int)mouse.x+","+(int)mouse.y,
            "Window: "+Gdx.graphics.getWidth()+"x"+Gdx.graphics.getHeight()
                +" | Backbuffer: "+Gdx.graphics.getBackBufferWidth()+"x"+Gdx.graphics.getBackBufferHeight()
                +" | FPS: "+Gdx.graphics.getFramesPerSecond(),
            "DPI: "+Math.round(hudLayout.scale()*100)+"% | G/5: HUD | H: "+(reserved?"Reserved":"Overlay")
                +" | V: debug "+(debug?"ON":"OFF"),
            "Player screen (top-left): "+Math.round(playerScreen.x)+","+Math.round(Gdx.graphics.getHeight()-playerScreen.y),
            "1 Ground "+layerStatus(Layer.GROUND)+" | 2 Decor "+layerStatus(Layer.DECORATION)
                +" | 3 Entities "+layerStatus(Layer.ENTITIES)+" | 4 Foreground "+layerStatus(Layer.FOREGROUND),
            "Y: sort "+(ySorting?"Y DESC / ID ASC":"FIXED")+" | B: tree height "+(shortTrees?96:128),
            debug ? "Draw order: "+(renderOrder.isEmpty()?"entities hidden":orderLine(0,4)) : "",
            debug ? orderLine(4,8) : "",
            "X: collision "+(collisionDebug?"ON":"OFF")+" | N: move "+activeNpc,
            "M: "+(slowMovement?"SLOW 2000":"NORMAL 200")+" ms/tile | Buffered: "+runtime.buffered(),
            actorText("player"),
            timeText("player"),
            "Player request: "+attemptText(runtime.lastRequest("player")),
            "Player complete: "+attemptText(runtime.lastCompletion("player")),
            actorText(activeNpc),
            timeText(activeNpc),
            "NPC request: "+attemptText(runtime.lastRequest(activeNpc)),
            "NPC complete: "+attemptText(runtime.lastCompletion(activeNpc))
        );
        drawHud(eventHud ? eventLines() : lines);
    }

    private void drawHud(List<String> lines) {
        ui.apply();
        batch.setProjectionMatrix(ui.getCamera().combined);
        batch.begin();
        float top = ui.getWorldHeight();
        float panelHeight = hudLayout.panelPixels() / hudLayout.scale();
        batch.setColor(.07f,.09f,.12f,reserved?1f:.82f);
        batch.draw(pixel,0,top-panelHeight,ui.getWorldWidth(),panelHeight);
        batch.setColor(1,1,1,1);
        float columnWidth = ui.getWorldWidth() / hudLayout.columns();
        for (int col = 0; col < hudLayout.columns(); col++) {
            int start = col == 0 ? 0 : HudLayout.LEFT_LINES;
            int end = hudLayout.columns() == 2 && col == 0 ? HudLayout.LEFT_LINES : lines.size();
            for (int row = 0; row < hudLayout.visibleRows(); row++) {
                int index = start + hudOffset + row;
                if (index >= end) {
                    break;
                }
                font.draw(batch, lines.get(index), col * columnWidth + HudLayout.PADDING,
                    top - HudLayout.PADDING - row * HudLayout.LINE_HEIGHT,
                    0, lines.get(index).length(), Math.max(1, columnWidth - 2 * HudLayout.PADDING),
                    Align.left, false, "...");
            }
        }
        if (hudLayout.maxOffset() > 0) {
            String page = "PgUp/PgDn | rows "+(hudOffset+1)+"-"
                +Math.min(hudLayout.rowsPerColumn(),hudOffset+hudLayout.visibleRows())+"/"+hudLayout.rowsPerColumn();
            font.draw(batch,page,HudLayout.PADDING,top-panelHeight+HudLayout.PADDING,
                ui.getWorldWidth()-2*HudLayout.PADDING,Align.right,false);
        }
        batch.end();
    }

    @Override public void dispose() { pixel.dispose(); tileFont.dispose(); font.dispose(); batch.dispose(); }
}
