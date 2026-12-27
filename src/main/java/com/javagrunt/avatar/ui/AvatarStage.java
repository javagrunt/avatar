package com.javagrunt.avatar.ui;

import java.util.Map;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import com.javagrunt.avatar.state.AvatarState;
import com.javagrunt.avatar.state.AvatarStyle;

/**
 * The window OBS captures: transparent, borderless, and with a fixed title so the capture source keeps
 * finding it. Drag the avatar to move it; double-click or right-click it to reach the settings.
 */
public final class AvatarStage {

    /** Do not change this casually: OBS window capture matches on it. */
    public static final String TITLE = "JavaGrunt Avatar Stage";

    private final Stage stage;
    private final AvatarState state;
    private final Canvas canvas = new Canvas();
    private final Map<AvatarStyle, AvatarRenderer> renderers = Map.of(
            AvatarStyle.ANIME, new AnimeRenderer(),
            AvatarStyle.COMIC, new ComicRenderer(ComicPalette.DEFAULT));

    private double grabX;
    private double grabY;

    public AvatarStage(Stage stage, AvatarState state, Runnable openSettings) {
        this.stage = stage;
        this.state = state;

        Pane root = new Pane(canvas);
        root.setStyle("-fx-background-color: transparent;");
        Scene scene = new Scene(root, Color.TRANSPARENT);
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setTitle(TITLE);
        stage.setResizable(false);
        stage.setScene(scene);

        applySize(state.stageSizeProperty().get());
        state.stageSizeProperty().addListener((_, _, size) -> applySize(size.doubleValue()));

        MenuItem settings = new MenuItem("Settings");
        settings.setOnAction(_ -> openSettings.run());
        MenuItem quit = new MenuItem("Quit");
        quit.setOnAction(_ -> Platform.exit());
        ContextMenu menu = new ContextMenu(settings, quit);

        scene.setOnMousePressed(e -> {
            menu.hide();
            grabX = e.getSceneX();
            grabY = e.getSceneY();
        });
        scene.setOnMouseDragged(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                stage.setX(e.getScreenX() - grabX);
                stage.setY(e.getScreenY() - grabY);
            }
        });
        scene.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                openSettings.run();
            }
        });
        scene.setOnContextMenuRequested(e -> menu.show(stage, e.getScreenX(), e.getScreenY()));
    }

    private void applySize(double size) {
        double pixels = Math.rint(size);
        canvas.setWidth(pixels);
        canvas.setHeight(pixels);
        stage.setWidth(pixels);
        stage.setHeight(pixels);
    }

    public void show() {
        double x = state.stageXProperty().get();
        double y = state.stageYProperty().get();
        double size = state.stageSizeProperty().get();
        // Ignore a saved position on a monitor that is no longer connected.
        if (Double.isFinite(x) && Double.isFinite(y)
                && !Screen.getScreensForRectangle(x + size / 4, y + size / 4, size / 2, size / 2).isEmpty()) {
            stage.setX(x);
            stage.setY(y);
        }
        stage.show();
        stage.xProperty().addListener((_, _, now) -> state.stageXProperty().set(now.doubleValue()));
        stage.yProperty().addListener((_, _, now) -> state.stageYProperty().set(now.doubleValue()));
    }

    public void render(double dtSeconds) {
        renderers.get(state.styleProperty().get()).render(canvas.getGraphicsContext2D(), state, canvas.getWidth(), dtSeconds);
    }
}
