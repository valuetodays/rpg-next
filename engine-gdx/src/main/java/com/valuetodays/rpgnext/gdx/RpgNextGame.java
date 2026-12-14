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

/** V02 coordinate and viewport experiment, not production gameplay. */
public final class RpgNextGame extends ApplicationAdapter {
    private static final int TILE = 32;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final ExtendViewport world = new ExtendViewport(640,360,camera);
    private final ScreenViewport ui = new ScreenViewport();
    private final Vector2 mouse = new Vector2();
    private SpriteBatch batch;
    private BitmapFont font, tileFont;
    private final Vector2 playerScreen = new Vector2();
    private Texture pixel;
    private int cols = 80, rows = 60, x = 10, y = 10;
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
        camera.position.x = WorldGeometry.camera(camera.position.x,cols*TILE,world.getWorldWidth());
        camera.position.y = WorldGeometry.camera(camera.position.y,rows*TILE,world.getWorldHeight());
        camera.update();
    }
    private void rect(float x,float y,float w,float h,float r,float g,float b) {
        batch.setColor(r,g,b,1); batch.draw(pixel,x,y,w,h);
    }
    @Override public void render() {
        if(Gdx.input.isKeyJustPressed(Input.Keys.G)) {
            hud=!hud; resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.H)) {
            reserved=!reserved; resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            cols = cols==80?12:80; rows=cols==80?60:8;
            x=cols/2; y=rows/2; follow=true;
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.C)) follow=!follow;
        if(Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) x--;
        if(Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) x++;
        if(Gdx.input.isKeyJustPressed(Input.Keys.UP)) y++;
        if(Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) y--;
        x=Math.clamp(x,0,cols-1); y=Math.clamp(y,0,rows-1);
        float px=WorldGeometry.center(x,TILE), py=WorldGeometry.center(y,TILE);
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
        int mx=WorldGeometry.tile(mouse.x,TILE), my=WorldGeometry.tile(mouse.y,TILE);
        batch.setProjectionMatrix(camera.combined); batch.begin();
        int left=Math.max(0,WorldGeometry.tile(camera.position.x-world.getWorldWidth()/2,TILE));
        int right=Math.min(cols-1,WorldGeometry.tile(camera.position.x+world.getWorldWidth()/2,TILE));
        int bottom=Math.max(0,WorldGeometry.tile(camera.position.y-world.getWorldHeight()/2,TILE));
        int topTile=Math.min(rows-1,WorldGeometry.tile(camera.position.y+world.getWorldHeight()/2,TILE));
        for(int j=bottom;j<=topTile;j++) for(int i=left;i<=right;i++) {
            float shade=(i+j)%2==0?.24f:.32f;
            rect(i*TILE,j*TILE,TILE-1,TILE-1,shade,shade+.08f,shade+.12f);
        }
        if((!hud || Gdx.input.getY()>=HUD_HEIGHT) && mx>=0&&mx<cols&&my>=0&&my<rows) rect(mx*TILE,my*TILE,TILE-1,TILE-1,.7f,.6f,.2f);
        // Fixed world landmarks, deliberately asymmetric and non-colliding.
        for(int j=5;j<rows;j+=10) for(int i=5;i<cols;i+=10) {
            rect(i*TILE+4,j*TILE+4,24,24,.8f,.38f,.16f);
        }
        for(int j=8;j<rows;j+=10) for(int i=8;i<cols;i+=10) {
            rect(i*TILE+4,j*TILE+4,24,24,.28f,.48f,.9f);
        }
        for(int i=0;i<=cols;i+=5) rect(i*TILE,0,1,rows*TILE,.65f,.72f,.76f);
        for(int j=0;j<=rows;j+=5) rect(0,j*TILE,cols*TILE,1,.65f,.72f,.76f);
        batch.setColor(1,1,1,1);
        for(int j=bottom;j<=topTile;j++) for(int i=left;i<=right;i++)
            tileFont.draw(batch,i+","+j,i*TILE+2,j*TILE+TILE-2);
        rect(px-10,py-10,20,20,.2f,.9f,.5f);
        world.project(playerScreen.set(px,py));
        // Crosshair is centered on the actual world viewport, not the HUD.
        float cx=camera.position.x, cy=camera.position.y;
        rect(cx-8,cy-.5f,16,1,1,1,1);
        rect(cx-.5f,cy-8,1,16,1,1,1);
        batch.setColor(1,1,1,1); batch.end();
        if(!hud) return;
        ui.apply(); batch.setProjectionMatrix(ui.getCamera().combined); batch.begin();
        float top=ui.getWorldHeight();
        batch.setColor(.07f,.09f,.12f,reserved?1f:.65f);
        batch.draw(pixel,0,top-HUD_HEIGHT,ui.getWorldWidth(),HUD_HEIGHT);
        batch.setColor(1,1,1,1);
        font.draw(batch,"V02 | Arrows: move one tile | TAB: map | C: follow | WASD: free camera",12,top-12);
        font.draw(batch,"Map: "+cols+" x "+rows+" | Player tile: "+x+","+y+" | World: "+px+","+py,12,top-34);
        font.draw(batch,"Camera: "+camera.position.x+","+camera.position.y+" | Follow: "+follow,12,top-56);
        font.draw(batch,"Mouse tile: "+mx+","+my+" | World: "+(int)mouse.x+","+(int)mouse.y,12,top-78);
        font.draw(batch,"Window: "+Gdx.graphics.getWidth()+"x"+Gdx.graphics.getHeight()+" | Backbuffer: "+Gdx.graphics.getBackBufferWidth()+"x"+Gdx.graphics.getBackBufferHeight()+" | FPS: "+Gdx.graphics.getFramesPerSecond(),12,top-100);
        font.draw(batch,"G: HUD | H: layout | "+(reserved?"Reserved":"Overlay"),12,top-122);
        font.draw(batch,"Player screen (top-left): "+Math.round(playerScreen.x)+","+Math.round(Gdx.graphics.getHeight()-playerScreen.y),12,top-144);
        batch.end();
    }
    @Override public void dispose() { pixel.dispose(); tileFont.dispose(); font.dispose(); batch.dispose(); }
}
