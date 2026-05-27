package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;

/** Large map screen with expanded world. */
public class LargeMapScreen implements Screen {
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private Texture largeMapTexture;
    private OrthographicCamera camera;
    private Main game;

    // Player position and size
    private float playerX = 100;
    private float playerY = 300;
    private float playerSize = 32;

    // Target position for movement
    private float targetX = 100;
    private float targetY = 300;
    private boolean isMoving = false;

    // 5 selectable points (randomly generated)
    private float[][] points = new float[5][2];

    private int currentPointIndex = 0; // Which point the player is at/near

    // Terrain tiles
    private float[][] terrainTiles; // {x, y, width, height, type, shade} type: 0=grass, 1=deep water, 2=shallow water, 4=forest

    // Larger map boundaries
    private float mapWidth = 5000;
    private float mapHeight = 3500;

    // Camera viewport size (set to show entire map - static view)
    private float viewportWidth = 5000;
    private float viewportHeight = 3500;

    // Input tracking
    private boolean aPressed = false;
    private boolean dPressed = false;
    private boolean ePressed = false;

    public LargeMapScreen(Main game) {
        this.game = game;
        generateTerrain();
        generatePoints();
        // Start at first point
        playerX = points[0][0];
        playerY = points[0][1];
        targetX = points[0][0];
        targetY = points[0][1];
    }

    private void generateTerrain() {
        int numTiles = 100; // More tiles for natural geographic look
        terrainTiles = new float[numTiles][6]; // x, y, width, height, type, shade
        java.util.Random random = new java.util.Random();

        int tileIndex = 0;

        // Generate lake using overlapping circles pattern
        int numLakePatches = 5 + random.nextInt(4); // 5-8 lake patches
        float lakeBaseX = random.nextFloat() * (mapWidth - 1500) + 750;
        float lakeBaseY = random.nextFloat() * (mapHeight - 1200) + 600;

        for (int i = 0; i < numLakePatches && tileIndex + 1 < numTiles; i++) {
            float shallowSize = 300 + random.nextFloat() * 300; // 300-600 shallow water
            float offsetX = (random.nextFloat() - 0.5f) * 600;
            float offsetY = (random.nextFloat() - 0.5f) * 600;
            float patchX = lakeBaseX + offsetX - shallowSize / 2;
            float patchY = lakeBaseY + offsetY - shallowSize / 2;

            // Shallow water (light blue) - larger
            terrainTiles[tileIndex][0] = patchX;
            terrainTiles[tileIndex][1] = patchY;
            terrainTiles[tileIndex][2] = shallowSize;
            terrainTiles[tileIndex][3] = shallowSize;
            terrainTiles[tileIndex][4] = 2; // Shallow water
            terrainTiles[tileIndex][5] = 0;
            tileIndex++;

            // Deep water (dark blue) - smaller, same coordinates
            float deepSize = shallowSize * 0.6f; // 60% of shallow size
            terrainTiles[tileIndex][0] = patchX + (shallowSize - deepSize) / 2;
            terrainTiles[tileIndex][1] = patchY + (shallowSize - deepSize) / 2;
            terrainTiles[tileIndex][2] = deepSize;
            terrainTiles[tileIndex][3] = deepSize;
            terrainTiles[tileIndex][4] = 1; // Deep water
            terrainTiles[tileIndex][5] = 0;
            tileIndex++;
        }

        // Generate forest cluster
        float forestCenterX = random.nextFloat() * (mapWidth - 1200) + 600;
        float forestCenterY = random.nextFloat() * (mapHeight - 1000) + 500;
        int numForestPatches = 15 + random.nextInt(10); // 15-25 forest patches

        for (int i = 0; i < numForestPatches && tileIndex < numTiles; i++) {
            float forestSize = 80 + random.nextFloat() * 150; // 80-230
            // Cluster around forest center with some spread
            float spread = 400;
            float offsetX = (random.nextFloat() - 0.5f) * spread;
            float offsetY = (random.nextFloat() - 0.5f) * spread;

            terrainTiles[tileIndex][0] = forestCenterX + offsetX - forestSize / 2;
            terrainTiles[tileIndex][1] = forestCenterY + offsetY - forestSize / 2;
            terrainTiles[tileIndex][2] = forestSize;
            terrainTiles[tileIndex][3] = forestSize;
            terrainTiles[tileIndex][4] = 4; // Forest type
            terrainTiles[tileIndex][5] = random.nextFloat(); // Shade for forest
            tileIndex++;
        }

        // Fill remaining with grass tiles (smaller, more numerous for natural look)
        while (tileIndex < numTiles) {
            float grassSize = 80 + random.nextFloat() * 120; // 80-200 (smaller)
            float grassX = random.nextFloat() * (mapWidth - grassSize);
            float grassY = random.nextFloat() * (mapHeight - grassSize);

            terrainTiles[tileIndex][0] = grassX;
            terrainTiles[tileIndex][1] = grassY;
            terrainTiles[tileIndex][2] = grassSize;
            terrainTiles[tileIndex][3] = grassSize;
            terrainTiles[tileIndex][4] = 0; // Grass type
            terrainTiles[tileIndex][5] = random.nextFloat(); // Shade for grass
            tileIndex++;
        }
    }

    private void generatePoints() {
        java.util.Random random = new java.util.Random();

        // First point is always at the end of the gray rectangle in bottom left corner
        points[0][0] = 250; // Fixed X position (moved right to be on grey road)
        points[0][1] = 150; // Fixed Y position

        // Remaining points are placed randomly
        for (int i = 1; i < points.length; i++) {
            float x = 200 + random.nextFloat() * (mapWidth - 400);
            float y = 200 + random.nextFloat() * (mapHeight - 400);
            points[i][0] = x;
            points[i][1] = y;
        }
    }

    private void moveToPoint(int pointIndex) {
        if (pointIndex >= 0 && pointIndex < points.length && !isMoving) {
            targetX = points[pointIndex][0];
            targetY = points[pointIndex][1];
            isMoving = true;
            currentPointIndex = pointIndex;
        }
    }

    private void updateMovement(float delta) {
        if (!isMoving) return;

        // Instant warp to target position
        playerX = targetX;
        playerY = targetY;
        isMoving = false;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        largeMapTexture = new Texture(Gdx.files.internal("ui/Largemap.png"));
        camera = new OrthographicCamera();
        camera.setToOrtho(false, viewportWidth, viewportHeight);
    }

    @Override
    public void render(float delta) {
        // Handle input for point selection (A/D keys)
        boolean dIsPressed = Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.D);
        if (dIsPressed && !dPressed) {
            // Move to next point (forward)
            int nextIndex = (currentPointIndex + 1) % points.length;
            moveToPoint(nextIndex);
        }
        dPressed = dIsPressed;

        boolean aIsPressed = Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.A);
        if (aIsPressed && !aPressed) {
            // Move to previous point (backward)
            int prevIndex = (currentPointIndex - 1 + points.length) % points.length;
            moveToPoint(prevIndex);
        }
        aPressed = aIsPressed;

        // Handle E key to return to starter town from starting point
        boolean eIsPressed = Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.E);
        if (eIsPressed && !ePressed) {
            // Only allow return if on the starting point (index 0)
            if (currentPointIndex == 0) {
                // Return to starter town with player on red box
                game.setScreen(new StarterTown(game, 1280, 290));
                return;
            }
        }
        ePressed = eIsPressed;

        // Update movement towards target point
        updateMovement(delta);

        // Handle C to go back to starter town
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.C)) {
            game.setScreen(new StarterTown(game));
            return;
        }

        // Camera stays fixed, showing entire map (no movement)
        camera.position.set(mapWidth / 2, mapHeight / 2, 0);
        camera.update();

        // Draw your screen here. "delta" is the time since last render in seconds.
        Gdx.gl.glClearColor(0, 1, 0, 1); // Green background
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // Draw the large map PNG image
        spriteBatch.setProjectionMatrix(camera.combined);
        spriteBatch.begin();
        spriteBatch.draw(largeMapTexture, 0, 0, mapWidth, mapHeight);
        spriteBatch.end();

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeType.Filled);

        // Draw the 5 selectable points
        for (int i = 0; i < points.length; i++) {
            if (i == currentPointIndex) {
                shapeRenderer.setColor(Color.YELLOW); // Current point highlighted

                // Draw circle around selected point
                shapeRenderer.rect(points[i][0] - 25, points[i][1] - 25, 50, 50);

                // Draw arrow pointing down above the point
                shapeRenderer.setColor(Color.RED);
                // Arrow shaft
                shapeRenderer.rect(points[i][0] - 3, points[i][1] - 45, 6, 20);
                // Arrow head
                shapeRenderer.rect(points[i][0] - 10, points[i][1] - 50, 20, 8);
            } else {
                shapeRenderer.setColor(Color.WHITE); // Other points
            }
            // Draw point marker
            shapeRenderer.rect(points[i][0] - 10, points[i][1] - 10, 20, 20);
            // Draw point number indicator (small square)
            shapeRenderer.rect(points[i][0] - 5, points[i][1] - 25, 10, 10);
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
        spriteBatch.dispose();
        largeMapTexture.dispose();
    }
}
