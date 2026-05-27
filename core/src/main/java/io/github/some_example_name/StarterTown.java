package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import java.lang.Math;

/** Starter town screen with green background. */
public class StarterTown implements Screen {
    private ShapeRenderer shapeRenderer;
    private OrthographicCamera camera;
    private Main game;

    // Dialog system
    private Stage dialogStage;
    private Skin dialogSkin;
    private Window dialogWindow;
    private Label dialogLabel;
    private String fullText;
    private String displayedText;
    private int charIndex;
    private float typeSpeed = 0.03f; // seconds per character
    private float typeTimer;
    private boolean dialogVisible;

    // Player position and size
    private float playerX = 400;
    private float playerY = 300;
    private float playerSize = 32;
    private float playerSpeed = 200; // pixels per second

    // Map boundaries
    private float mapWidth = 1400;
    private float mapHeight = 800;
    private float boundaryPadding = 50;

    // Quest giver position and size
    private float questGiverX = 800;
    private float questGiverY = 500;
    private float questGiverSize = 32;
    private boolean questComplete = false;

    // Exit road and red box
    private float exitRoadX = 1100;
    private float exitRoadY = 300;
    private float exitRoadWidth = 200;
    private float exitRoadHeight = 40;
    private float redBoxX = 1280;
    private float redBoxY = 290;
    private float redBoxSize = 60;

    // Delivery tracking
    private boolean[] houseDelivered = new boolean[5]; // Track delivery status for each house
    private int currentHouseIndex = -1; // Which house dialog is currently showing

    // Building positions and sizes (house-like rectangles - bigger)
    private float[][] buildings = {
        {100, 100, 160, 80},  // Wide house
        {300, 200, 80, 140},  // Tall house
        {600, 150, 200, 70},  // Very wide house
        {200, 450, 70, 120},  // Tall narrow house
        {900, 400, 120, 90}   // Medium house
    };

    // Random green patches
    private float[][] greenPatches;

    // Path width
    private float pathWidth = 12;

    // Camera viewport size (pixels to show in each direction from player)
    private float viewportWidth = 640;
    private float viewportHeight = 480;

    // Interaction
    private boolean ePressed = false;
    private boolean cPressed = false;
    private float interactionDistance = 60; // Distance to interact with objects
    private float eKeyCooldown = 0; // Cooldown timer for E key

    // Screen state
    private boolean isActive = false;

    public StarterTown(Main game) {
        this.game = game;
    }

    public StarterTown(Main game, float initialX, float initialY) {
        this.game = game;
        this.playerX = initialX;
        this.playerY = initialY;
    }

    private void generateGreenPatches() {
        int numPatches = 3;
        greenPatches = new float[numPatches][3]; // x, y, size
        java.util.Random random = new java.util.Random();

        for (int i = 0; i < numPatches; i++) {
            boolean validPosition = false;
            int attempts = 0;

            while (!validPosition && attempts < 200) {
                float size = 80 + random.nextFloat() * 60; // Random size between 80-140
                float x = boundaryPadding + random.nextFloat() * (mapWidth - boundaryPadding * 2 - size - 200); // Keep away from exit road
                float y = boundaryPadding + random.nextFloat() * (mapHeight - boundaryPadding * 2 - size);

                // Check collision with buildings
                boolean collidesWithBuilding = false;
                for (float[] building : buildings) {
                    if (checkRectangleCollision(x, y, size, size, building[0], building[1], building[2], building[3])) {
                        collidesWithBuilding = true;
                        break;
                    }
                }

                // Check collision with quest giver
                boolean collidesWithQuestGiver = checkRectangleCollision(x, y, size, size,
                    questGiverX, questGiverY, questGiverSize, questGiverSize);

                // Check collision with exit road
                boolean collidesWithExitRoad = checkRectangleCollision(x, y, size, size,
                    exitRoadX, exitRoadY, exitRoadWidth, exitRoadHeight);

                // Check collision with red box
                boolean collidesWithRedBox = checkRectangleCollision(x, y, size, size,
                    redBoxX, redBoxY, redBoxSize, redBoxSize);

                // Check collision with roads
                boolean collidesWithRoad = false;
                for (float[] building : buildings) {
                    float buildingCenterX = building[0] + building[2] / 2;
                    float buildingCenterY = building[1] + building[3] / 2;
                    float questGiverCenterX = questGiverX + questGiverSize / 2;
                    float questGiverCenterY = questGiverY + questGiverSize / 2;

                    // Check horizontal road segment
                    float rectWidth = Math.abs(questGiverCenterX - buildingCenterX);
                    if (rectWidth > 0) {
                        if (checkRectangleCollision(x, y, size, size,
                            buildingCenterX, buildingCenterY - pathWidth / 2, rectWidth, pathWidth)) {
                            collidesWithRoad = true;
                            break;
                        }
                    }
                    // Check vertical road segment
                    float rectHeight = Math.abs(questGiverCenterY - buildingCenterY);
                    if (rectHeight > 0) {
                        if (checkRectangleCollision(x, y, size, size,
                            questGiverCenterX - pathWidth / 2, Math.min(buildingCenterY, questGiverCenterY), pathWidth, rectHeight)) {
                            collidesWithRoad = true;
                            break;
                        }
                    }
                }

                if (!collidesWithBuilding && !collidesWithQuestGiver && !collidesWithExitRoad && !collidesWithRedBox && !collidesWithRoad) {
                    greenPatches[i][0] = x;
                    greenPatches[i][1] = y;
                    greenPatches[i][2] = size;
                    validPosition = true;
                }
                attempts++;
            }

            // If we couldn't find a valid position, place it anyway (fallback)
            if (!validPosition) {
                greenPatches[i][0] = 0;
                greenPatches[i][1] = 0;
                greenPatches[i][2] = 0;
            }
        }
    }

    private void initDialogSystem() {
        dialogStage = new Stage(new ScreenViewport());
        dialogSkin = new Skin(Gdx.files.internal("ui/uiskin.json"));

        dialogWindow = new Window("Delivery", dialogSkin);
        dialogWindow.setMovable(false);
        dialogWindow.setResizable(false);

        dialogLabel = new Label("", dialogSkin);
        dialogLabel.setWrap(true);
        dialogWindow.add(dialogLabel).width(600).height(150).pad(10);

        dialogWindow.pack();
        dialogWindow.setPosition(
            (viewportWidth - dialogWindow.getWidth()) / 2,
            20
        );

        dialogStage.addActor(dialogWindow);
        dialogWindow.setVisible(false);
    }

    private void showDialog(String text) {
        fullText = text;
        displayedText = "";
        charIndex = 0;
        typeTimer = 0;
        dialogVisible = true;
        dialogWindow.setVisible(true);
        dialogLabel.setText(displayedText);
    }

    private void hideDialog() {
        dialogVisible = false;
        dialogWindow.setVisible(false);
    }

    private void updateTypewriter(float delta) {
        if (!dialogVisible || charIndex >= fullText.length()) return;

        typeTimer += delta;
        if (typeTimer >= typeSpeed) {
            typeTimer = 0;
            charIndex++;
            displayedText = fullText.substring(0, charIndex);
            dialogLabel.setText(displayedText);
        }
    }

    private void clampPlayerPosition() {
        playerX = Math.max(boundaryPadding, Math.min(mapWidth - boundaryPadding - playerSize, playerX));
        playerY = Math.max(boundaryPadding, Math.min(mapHeight - boundaryPadding - playerSize, playerY));
    }

    private void checkInteraction() {
        // Check red box interaction (exit to larger map)
        if (checkRectangleCollision(playerX, playerY, playerSize, playerSize,
            redBoxX, redBoxY, redBoxSize, redBoxSize)) {
            game.setScreen(new LargeMapScreen(game));
            return;
        }

        // Check quest giver interaction (rectangle collision)
        if (checkRectangleCollision(playerX, playerY, playerSize, playerSize,
            questGiverX, questGiverY, questGiverSize, questGiverSize)) {
            // Load dialog text from file
            String dialogText = "";
            try {
                if (questComplete) {
                    dialogText = Gdx.files.internal("complete.txt").readString();
                } else {
                    dialogText = Gdx.files.internal("Delivery.txt").readString();
                }
            } catch (Exception e) {
                dialogText = "Error loading dialog text.";
            }
            currentHouseIndex = -1; // Not a house interaction
            showDialog(dialogText);
            return;
        }

        // Check building interactions (rectangle collision)
        for (int i = 0; i < buildings.length; i++) {
            float[] building = buildings[i];
            if (checkRectangleCollision(playerX, playerY, playerSize, playerSize,
                building[0], building[1], building[2], building[3])) {
                // Load house-specific dialog
                String dialogText = "";
                try {
                    dialogText = Gdx.files.internal("House" + (i + 1) + ".txt").readString();
                } catch (Exception e) {
                    dialogText = "Error loading dialog text.";
                }
                currentHouseIndex = i; // Track which house
                showDialog(dialogText);
                break; // Only interact with one house at a time
            }
        }
    }

    private boolean checkRectangleCollision(float x1, float y1, float w1, float h1,
                                           float x2, float y2, float w2, float h2) {
        // Expand the interaction area slightly
        float padding = interactionDistance;
        return x1 < x2 + w2 + padding && x1 + w1 + padding > x2 &&
               y1 < y2 + h2 + padding && y1 + h1 + padding > y2;
    }

    private void checkAllDeliveriesComplete() {
        boolean allDelivered = true;
        for (boolean delivered : houseDelivered) {
            if (!delivered) {
                allDelivered = false;
                break;
            }
        }
        questComplete = allDelivered;
    }

    @Override
    public void show() {
        // Prepare your screen here.
        shapeRenderer = new ShapeRenderer();
        camera = new OrthographicCamera();
        camera.setToOrtho(false, viewportWidth, viewportHeight);
        initDialogSystem();
        generateGreenPatches();
        isActive = true;
    }

    @Override
    public void render(float delta) {
        // Only process input and update if screen is active
        if (!isActive) {
            return;
        }

        // Handle input for player movement
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.A)) {
            playerX -= playerSpeed * delta;
        }
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.D)) {
            playerX += playerSpeed * delta;
        }
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.W)) {
            playerY += playerSpeed * delta;
        }
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.S)) {
            playerY -= playerSpeed * delta;
        }

        // Clamp player position to map boundaries
        clampPlayerPosition();

        // Update E key cooldown
        if (eKeyCooldown > 0) {
            eKeyCooldown -= delta;
        }

        // Handle E key for interaction (only when first pressed and cooldown is over)
        boolean eIsPressed = Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.E);
        if (eIsPressed && !ePressed && eKeyCooldown <= 0) {
            if (!dialogVisible) {
                checkInteraction();
                eKeyCooldown = 0.5f; // 0.5 second cooldown
            } else if (currentHouseIndex >= 0 && !houseDelivered[currentHouseIndex]) {
                // Deliver to house
                houseDelivered[currentHouseIndex] = true;
                checkAllDeliveriesComplete();
                hideDialog();
                eKeyCooldown = 0.5f; // 0.5 second cooldown
            }
        }
        ePressed = eIsPressed;

        // Handle C key to cancel interactions and close dialogs
        boolean cIsPressed = Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.C);
        if (cIsPressed && !cPressed) {
            if (dialogVisible) {
                hideDialog();
            }
        }
        cPressed = cIsPressed;

        // Handle ESC to go back to menu
        if (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.ESCAPE)) {
            dispose();
            game.setScreen(new FirstScreen(game));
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

        // Draw random green patches
        shapeRenderer.setColor(new Color(0.0f, 0.5f, 0.0f, 1.0f)); // Darker green
        for (float[] patch : greenPatches) {
            if (patch[2] > 0) { // Only draw if valid size
                shapeRenderer.rect(patch[0], patch[1], patch[2], patch[2]);
            }
        }

        // Draw paths from buildings to quest giver (grey rectangles)
        shapeRenderer.setColor(Color.GRAY);
        for (float[] building : buildings) {
            float buildingCenterX = building[0] + building[2] / 2;
            float buildingCenterY = building[1] + building[3] / 2;
            float questGiverCenterX = questGiverX + questGiverSize / 2;
            float questGiverCenterY = questGiverY + questGiverSize / 2;

            // Draw horizontal segment
            float rectWidth = Math.abs(questGiverCenterX - buildingCenterX);
            if (rectWidth > 0) {
                shapeRenderer.rect(buildingCenterX, buildingCenterY - pathWidth / 2,
                    rectWidth, pathWidth);
            }
            // Draw vertical segment
            float rectHeight = Math.abs(questGiverCenterY - buildingCenterY);
            if (rectHeight > 0) {
                shapeRenderer.rect(questGiverCenterX - pathWidth / 2,
                    Math.min(buildingCenterY, questGiverCenterY), pathWidth, rectHeight);
            }
        }

        // Draw buildings (darker brown boxes, lighter if delivered)
        for (int i = 0; i < buildings.length; i++) {
            if (houseDelivered[i]) {
                shapeRenderer.setColor(Color.LIGHT_GRAY); // Delivered houses
            } else {
                shapeRenderer.setColor(new Color(0.4f, 0.2f, 0.0f, 1.0f)); // Darker brown for undelivered houses
            }
            float[] building = buildings[i];
            shapeRenderer.rect(building[0], building[1], building[2], building[3]);
        }

        // Draw exit road
        shapeRenderer.setColor(Color.GRAY);
        shapeRenderer.rect(exitRoadX, exitRoadY, exitRoadWidth, exitRoadHeight);

        // Draw red box at edge of exit road
        shapeRenderer.setColor(Color.RED);
        shapeRenderer.rect(redBoxX, redBoxY, redBoxSize, redBoxSize);

        // Draw quest giver (blue square, turns green when quest complete)
        if (questComplete) {
            shapeRenderer.setColor(Color.GREEN);
        } else {
            shapeRenderer.setColor(Color.BLUE);
        }
        shapeRenderer.rect(questGiverX, questGiverY, questGiverSize, questGiverSize);

        // Draw player (red square)
        shapeRenderer.setColor(Color.RED);
        shapeRenderer.rect(playerX, playerY, playerSize, playerSize);

        shapeRenderer.end();

        // Update and draw dialog
        updateTypewriter(delta);
        dialogStage.act(delta);
        dialogStage.draw();
    }

    @Override
    public void resize(int width, int height) {
        // If the window is minimized on a desktop (LWJGL3) platform, width and height are 0, which causes problems.
        // In that case, we don't resize anything, and wait for the window to be a normal size before updating.
        if(width <= 0 || height <= 0) return;

        // Resize your screen here. The parameters represent the new window size.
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
        isActive = false;
    }

    @Override
    public void dispose() {
        // Destroy screen's assets here.
        shapeRenderer.dispose();
        dialogStage.dispose();
        dialogSkin.dispose();
    }
}
