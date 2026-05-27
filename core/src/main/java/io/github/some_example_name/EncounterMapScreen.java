package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;

/** Random encounter map with lakes, grass, and forest. */
public class EncounterMapScreen implements Screen {
    private ShapeRenderer shapeRenderer;
    private OrthographicCamera camera;
    private Main game;

    // Player position and size
    private float playerX = 400;
    private float playerY = 300;
    private float playerSize = 32;
    private float playerSpeed = 200; // pixels per second

    // Map boundaries
    private float mapWidth = 2000;
    private float mapHeight = 1500;
    private float boundaryPadding = 50;

    // Camera viewport size
    private float viewportWidth = 640;
    private float viewportHeight = 480;

    // Terrain tiles
    private float[][] terrainTiles; // {x, y, width, height, type} type: 0=grass, 1=lake, 2=forest

    // Map seed for reproducibility
    private int mapSeed;

    public EncounterMapScreen(Main game, int mapSeed) {
        this.game = game;
        this.mapSeed = mapSeed;
        generateTerrain();
    }

    private void generateTerrain() {
        int numTiles = 30;
        terrainTiles = new float[numTiles][5]; // x, y, width, height, type
        java.util.Random random = new java.util.Random(mapSeed);

        for (int i = 0; i < numTiles; i++) {
            float width = 200 + random.nextFloat() * 300; // Large tiles: 200-500
            float height = 150 + random.nextFloat() * 250; // Large tiles: 150-400
            float x = random.nextFloat() * (mapWidth - width);
            float y = random.nextFloat() * (mapHeight - height);
            
            // Random terrain type: 0=grass (60%), 1=lake (20%), 2=forest (20%)
            float typeRoll = random.nextFloat();
            int type;
            if (typeRoll < 0.6f) {
                type = 0; // Grass (traversable)
            } else if (typeRoll < 0.8f) {
                type = 1; // Lake (non-traversable)
            } else {
                type = 2; // Forest (non-traversable)
            }

            terrainTiles[i][0] = x;
            terrainTiles[i][1] = y;
            terrainTiles[i][2] = width;
            terrainTiles[i][3] = height;
            terrainTiles[i][4] = type;
        }
    }

    private boolean checkRectangleCollision(float x1, float y1, float w1, float h1,
                                           float x2, float y2, float w2, float h2) {
        return x1 < x2 + w2 && x1 + w1 > x2 && y1 < y2 + h2 && y1 + h1 > y2;
    }

    private boolean isPositionBlocked(float x, float y, float size) {
        for (float[] tile : terrainTiles) {
            // Check if tile is non-traversable (lake or forest)
            if (tile[4] == 1 || tile[4] == 2) {
                if (checkRectangleCollision(x, y, size, size, tile[0], tile[1], tile[2], tile[3])) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        camera = new OrthographicCamera();
        camera.setToOrtho(false, viewportWidth, viewportHeight);
    }

    @Override
    public void render(float delta) {
        // Handle input for player movement
        float dx = 0;
        float dy = 0;

        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.A)) {
            dx = -playerSpeed * delta;
        }
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.D)) {
            dx = playerSpeed * delta;
        }
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.W)) {
            dy = playerSpeed * delta;
        }
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.S)) {
            dy = -playerSpeed * delta;
        }

        // Try horizontal movement
        if (dx != 0) {
            float newX = playerX + dx;
            if (!isPositionBlocked(newX, playerY, playerSize) &&
                newX >= boundaryPadding && newX <= mapWidth - boundaryPadding - playerSize) {
                playerX = newX;
            }
        }

        // Try vertical movement
        if (dy != 0) {
            float newY = playerY + dy;
            if (!isPositionBlocked(playerX, newY, playerSize) &&
                newY >= boundaryPadding && newY <= mapHeight - boundaryPadding - playerSize) {
                playerY = newY;
            }
        }

        // Handle C to go back to large map
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.C)) {
            game.setScreen(new LargeMapScreen(game));
            return;
        }

        // Update camera to follow player
        camera.position.set(playerX + playerSize / 2, playerY + playerSize / 2, 0);
        camera.update();

        // Draw your screen here. "delta" is the time since last render in seconds.
        Gdx.gl.glClearColor(0, 1, 0, 1); // Green background
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeType.Filled);

        // Draw map boundary
        shapeRenderer.setColor(Color.BROWN);
        shapeRenderer.rect(0, 0, mapWidth, mapHeight);

        // Draw terrain tiles
        for (float[] tile : terrainTiles) {
            if (tile[4] == 0) {
                // Grass (traversable)
                shapeRenderer.setColor(new Color(0.0f, 0.8f, 0.0f, 1.0f)); // Light green
            } else if (tile[4] == 1) {
                // Lake (non-traversable)
                shapeRenderer.setColor(Color.BLUE);
            } else {
                // Forest (non-traversable)
                shapeRenderer.setColor(new Color(0.0f, 0.3f, 0.0f, 1.0f)); // Dark green
            }
            shapeRenderer.rect(tile[0], tile[1], tile[2], tile[3]);
        }

        // Draw player (red square)
        shapeRenderer.setColor(Color.RED);
        shapeRenderer.rect(playerX, playerY, playerSize, playerSize);

        shapeRenderer.end();
    }

    @Override
    public void resize(int width, int height) {
        if(width <= 0 || height <= 0) return;

        camera.viewportWidth = viewportWidth;
        camera.viewportHeight = viewportHeight;
        camera.update();
    }

    @Override
    public void pause() {
        // Invoked when your application is paused.
    }

    @Override
    public void resume() {
        // Invoked when your application is resumed after pause.
    }

    @Override
    public void hide() {
        // This method is called when another screen replaces this one.
    }

    @Override
    public void dispose() {
        shapeRenderer.dispose();
    }
}
