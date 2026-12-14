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
import com.valuetodays.rpgnext.gdx.ExperimentMap.Layer;

/** V03.01 layered map experiment, not production gameplay. */
public final class RpgNextGame extends ApplicationAdapter {
    private final OrthographicCamera camera = new OrthographicCamera();
    private final ExtendViewport world = new ExtendViewport(640,360,camera);
    private final ScreenViewport ui = new ScreenViewport();
    private final Vector2 mouse = new Vector2();
    private SpriteBatch batch;
    private BitmapFont font, tileFont;
    private final Vector2 playerScreen = new Vector2();
    private Texture pixel;
    private ExperimentMap map = ExperimentMap.large();
    private int x = map.spawnX(), y = map.spawnY();
    private final EnumSet<Layer> visibleLayers = EnumSet.allOf(Layer.class);
    private boolean debug = true;
    private boolean follow = true;
    private boolean hud = true, reserved = false;
    private static final int HUD_HEIGHT = 152;
    @Override public void create() {
        batch = new SpriteBatch();
        font = new BitmapFont();
        tileFont = new BitmapFont();
        tileFont.getData().setScale(.48f);
        Pixmap p = new Pixmap(1,1,Pixmap.Format.RGBA8888);
        p.setColor(1,1,1,1); p.fill();
        pixel = new Texture(p); p.dispose();
        resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
    }
    @Override public void resize(int width,int height) {
        if(width<=0 || height<=0) return;
        int reserve = hud && reserved ? Math.min(HUD_HEIGHT, height-1) : 0;
        world.update(width,height-reserve,false);
        ui.update(width,height,true);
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
        if (!visibleLayers.remove(layer)) visibleLayers.add(layer);
    }
    private void drawLayer(Layer layer) {
        for (ExperimentMap.VisualRect r : map.rectangles()) {
            if (r.layer() == layer) rect(r.x(), r.y(), r.width(), r.height(), r.red(), r.green(), r.blue());
        }
    }
    private String layerStatus(Layer layer) {
        return visibleLayers.contains(layer) ? "ON" : "OFF";
    }
    @Override public void render() {
        if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) toggleLayer(Layer.GROUND);
        if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) toggleLayer(Layer.DECORATION);
        if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) toggleLayer(Layer.ENTITIES);
        if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) toggleLayer(Layer.FOREGROUND);
        if(Gdx.input.isKeyJustPressed(Input.Keys.F1)) debug=!debug;
        if(Gdx.input.isKeyJustPressed(Input.Keys.G) || Gdx.input.isKeyJustPressed(Input.Keys.NUM_5)) {
            hud=!hud; resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.H)) {
            reserved=!reserved; resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            map = map.grid().columns()==80 ? ExperimentMap.small() : ExperimentMap.large();
            // Preserve V02 map-switch behavior: spawn at the center on either map.
            x=map.grid().columns()/2; y=map.grid().rows()/2; follow=true;
        }
        int cols=map.grid().columns(), rows=map.grid().rows(), tile=map.grid().tileSize();
        if(Gdx.input.isKeyJustPressed(Input.Keys.C)) follow=!follow;
        if(Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) x--;
        if(Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) x++;
        if(Gdx.input.isKeyJustPressed(Input.Keys.UP)) y++;
        if(Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) y--;
        x=Math.clamp(x,0,cols-1); y=Math.clamp(y,0,rows-1);
        float px=WorldGeometry.center(x,tile), py=WorldGeometry.center(y,tile);
        if(follow) camera.position.set(px,py,0);
        else {
            float d=240*Math.min(Gdx.graphics.getDeltaTime(),0.1f);
            if(Gdx.input.isKeyPressed(Input.Keys.A)) camera.position.x-=d;
            if(Gdx.input.isKeyPressed(Input.Keys.D)) camera.position.x+=d;
            if(Gdx.input.isKeyPressed(Input.Keys.W)) camera.position.y+=d;
            if(Gdx.input.isKeyPressed(Input.Keys.S)) camera.position.y-=d;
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
        if(visibleLayers.contains(Layer.DECORATION)) drawLayer(Layer.DECORATION);
        // V02 diagnostic overlays are independent of the content layers.
        if(debug) {
            if((!hud || Gdx.input.getY()>=HUD_HEIGHT) && map.grid().contains(mx,my))
                rect(mx*tile,my*tile,tile-1,tile-1,.7f,.6f,.2f);
            for(int i=0;i<=cols;i+=5) rect(i*tile,0,1,rows*tile,.65f,.72f,.76f);
            for(int j=0;j<=rows;j+=5) rect(0,j*tile,cols*tile,1,.65f,.72f,.76f);
            batch.setColor(1,1,1,1);
            for(int j=bottom;j<=topTile;j++) for(int i=left;i<=right;i++)
                tileFont.draw(batch,i+","+j,i*tile+2,j*tile+tile-2);
        }
        if(visibleLayers.contains(Layer.ENTITIES)) {
            drawLayer(Layer.ENTITIES);
            // Deliberately fixed order for V03.01; player is drawn last in this layer.
            rect(px-10,py-10,20,20,.2f,.9f,.5f);
        }
        if(visibleLayers.contains(Layer.FOREGROUND)) drawLayer(Layer.FOREGROUND);
        world.project(playerScreen.set(px,py));
        if(debug) {
            float cx=camera.position.x, cy=camera.position.y;
            rect(cx-8,cy-.5f,16,1,1,1,1);
            rect(cx-.5f,cy-8,1,16,1,1,1);
        }
        batch.setColor(1,1,1,1); batch.end();
        if(!hud) return;
        ui.apply(); batch.setProjectionMatrix(ui.getCamera().combined); batch.begin();
        float top=ui.getWorldHeight();
        batch.setColor(.07f,.09f,.12f,reserved?1f:.65f);
        batch.draw(pixel,0,top-HUD_HEIGHT,ui.getWorldWidth(),HUD_HEIGHT);
        batch.setColor(1,1,1,1);
        font.draw(batch,"V03.01 | Arrows: move | TAB: map | C: follow | WASD: free camera",12,top-12);
        font.draw(batch,"Map: "+cols+" x "+rows+" | Player tile: "+x+","+y+" | World: "+px+","+py,12,top-30);
        font.draw(batch,"Camera: "+camera.position.x+","+camera.position.y+" | Follow: "+follow,12,top-48);
        font.draw(batch,"Mouse tile: "+mx+","+my+" | World: "+(int)mouse.x+","+(int)mouse.y,12,top-66);
        font.draw(batch,"Window: "+Gdx.graphics.getWidth()+"x"+Gdx.graphics.getHeight()+" | Backbuffer: "+Gdx.graphics.getBackBufferWidth()+"x"+Gdx.graphics.getBackBufferHeight()+" | FPS: "+Gdx.graphics.getFramesPerSecond(),12,top-84);
        font.draw(batch,"G/5: HUD | H: layout | "+(reserved?"Reserved":"Overlay")+" | F1: debug "+(debug?"ON":"OFF"),12,top-102);
        font.draw(batch,"Player screen (top-left): "+Math.round(playerScreen.x)+","+Math.round(Gdx.graphics.getHeight()-playerScreen.y),12,top-120);
        font.draw(batch,"1 Ground "+layerStatus(Layer.GROUND)+" | 2 Decor "+layerStatus(Layer.DECORATION)
            +" | 3 Entities "+layerStatus(Layer.ENTITIES)+" | 4 Foreground "+layerStatus(Layer.FOREGROUND),12,top-138);
        batch.end();
    }
    @Override public void dispose() { pixel.dispose(); tileFont.dispose(); font.dispose(); batch.dispose(); }
}
