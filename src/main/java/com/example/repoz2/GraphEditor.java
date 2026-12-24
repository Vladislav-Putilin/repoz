package com.example.repoz2;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GraphEditor extends Application {
    private final EditorModel model = new EditorModel();
    private final DrawingStore store = new DrawingStore();
    private final DrawingCanvas canvas = new DrawingCanvas();
    private final List<Vertex> draft = new ArrayList<>();
    private final Label status = new Label();
    private final ColorPicker brushColor = new ColorPicker();
    private final ColorPicker background = new ColorPicker();
    private final ColorPicker fillColor = new ColorPicker();
    private final ColorPicker borderColor = new ColorPicker();
    private final ColorPicker shadowColor = new ColorPicker();
    private final ColorPicker innerFrameColor = new ColorPicker();
    private final Spinner<Integer> size = spinner(1, 50, 12);
    private final Spinner<Integer> borderWidth = spinner(1, 20, 2);
    private final Spinner<Integer> shadowX = spinner(-50, 50, 8);
    private final Spinner<Integer> shadowY = spinner(-50, 50, 8);
    private final Spinner<Integer> innerFrameInset = spinner(1, 50, 8);
    private final CheckBox fill = new CheckBox("Заливка");
    private final CheckBox border = new CheckBox("Контур");
    private final CheckBox shadow = new CheckBox("Тень");
    private final CheckBox innerFrame = new CheckBox("Рамка");
    private final ComboBox<Format> format = new ComboBox<>();
    private Button undo, redo, delete, apply, finish;
    private Stage stage;
    private boolean loading, pressed;
    private double previousX, previousY;

    private enum Format {
        PROJECT("Проект (.ser)", ".ser"), SVG("Экспорт SVG", ".svg"), JSON("Экспорт JSON", ".json");
        final String title, extension;
        Format(String title, String extension) { this.title = title; this.extension = extension; }
        @Override public String toString() { return title; }
    }

    @Override public void start(Stage stage) {
        this.stage = stage;
        format.getItems().setAll(Format.values());
        format.setId("file-format");
        format.setValue(Format.PROJECT);
        format.setTooltip(new Tooltip("SER — проект для редактирования; SVG и JSON — экспорт"));
        undo = button("Отменить", "Отменить последнее действие (Ctrl+Z)", this::undo);
        redo = button("Повторить", "Повторить отменённое действие (Ctrl+Y)", this::redo);
        delete = button("Удалить", "Удалить выбранный объект (Delete)", () -> {
            model.deleteSelected(); refresh();
        });
        finish = button("Завершить", "Замкнуть полигон из трёх и более вершин (Enter)", this::finishPolygon);
        ToolBar files = new ToolBar(
                button("Новый", "Создать пустой рисунок и сбросить историю", () -> {
                    model.newDrawing(); draft.clear(); pressed = false; sync();
                }),
                button("Открыть", "Открыть редактируемый проект .ser", this::open),
                button("Сохранить", "Сохранить проект или экспортировать в выбранном формате", this::save),
                format, new Separator(), undo, redo,
                button("Очистить", "Удалить все объекты; действие можно отменить", () -> {
                    draft.clear(); model.clear(); refresh();
                }));
        ToolBar tools = new ToolBar(new ToolSelector(tool -> {
            model.setTool(tool);
            model.endGesture();
            draft.clear(); pressed = false;
            refresh();
        }), new Separator(), finish,
                button("Сброс вершин", "Отменить незавершённый полигон (Escape)", () -> {
                    draft.clear(); refresh();
                }), delete);

        BorderPane root = new BorderPane();
        root.setTop(new VBox(files, tools));
        ScrollPane scroll = new ScrollPane(canvas);
        scroll.setStyle("-fx-background: #d1d5db;");
        root.setCenter(scroll);
        ScrollPane propertyScroll = new ScrollPane(properties());
        propertyScroll.setFitToWidth(true);
        propertyScroll.setPrefWidth(265);
        root.setRight(propertyScroll);
        status.setPadding(new Insets(8));
        root.setBottom(status);
        connectControls();
        connectMouse();
        Scene scene = new Scene(root, 1180, 670);
        scene.setOnKeyPressed(event -> {
            if (event.isControlDown() && event.getCode() == KeyCode.Z) undo();
            else if (event.isControlDown() && event.getCode() == KeyCode.Y) redo();
            else if (event.getCode() == KeyCode.DELETE) { model.deleteSelected(); refresh(); }
            else if (event.getCode() == KeyCode.ENTER && model.getTool() == Tool.POLYGON) finishPolygon();
            else if (event.getCode() == KeyCode.ESCAPE) { draft.clear(); refresh(); }
        });
        stage.setTitle("Графический редактор");
        stage.setScene(scene);
        stage.setMinWidth(850);
        stage.setMinHeight(600);
        sync();
        stage.show();
    }

    private VBox properties() {
        apply = button("Применить к полигону", "Изменить оформление выбранного полигона", () -> {
            model.applyStyle(readSettings()); refresh();
        });
        GridPane grid = new GridPane();
        grid.setHgap(8); grid.setVgap(8);
        grid.addRow(0, new Label("Цвет кисти"), brushColor);
        grid.addRow(1, new Label("Размер кисти"), size);
        grid.addRow(2, new Label("Фон"), background);
        grid.addRow(3, fill, fillColor);
        grid.addRow(4, border, borderColor);
        grid.addRow(5, new Label("Толщина"), borderWidth);
        grid.addRow(6, shadow, shadowColor);
        grid.addRow(7, new Label("Тень: X"), shadowX);
        grid.addRow(8, new Label("Тень: Y"), shadowY);
        grid.addRow(9, innerFrame, innerFrameColor);
        grid.addRow(10, new Label("Отступ рамки"), innerFrameInset);
        Label help = new Label("Кисть: рисуйте с зажатой левой кнопкой.\n\nПолигон: щелчки по вершинам → «Завершить».\n\nВыбор: щелчок, затем перетаскивание. Для оформления нажмите «Применить».");
        help.setWrapText(true);
        help.setMinHeight(Region.USE_PREF_SIZE);
        help.setMaxWidth(245);
        VBox panel = new VBox(12, new Label("Параметры"), grid, apply, new Separator(), help);
        panel.setPadding(new Insets(12));
        panel.setPrefWidth(265);
        return panel;
    }

    private void connectControls() {
        brushColor.setId("brush-color");
        fillColor.setId("fill-color");
        borderColor.setId("border-color");
        shadowColor.setId("shadow-color");
        background.setId("background-color");
        size.setId("brush-size");
        fill.setId("fill-enabled");
        border.setId("border-enabled");
        shadow.setId("shadow-enabled");
        innerFrame.setId("inner-frame-enabled");
        innerFrameColor.setId("inner-frame-color");
        innerFrameInset.setId("inner-frame-inset");
        for (ColorPicker picker : List.of(brushColor, background, fillColor, borderColor, shadowColor, innerFrameColor)) {
            picker.setPrefWidth(125);
            picker.setOnAction(event -> updateSettings());
        }
        for (CheckBox check : List.of(fill, border, shadow, innerFrame)) {
            check.setOnAction(event -> updateSettings());
        }
        for (Spinner<Integer> spinner : List.of(size, borderWidth, shadowX, shadowY, innerFrameInset)) {
            spinner.valueProperty().addListener((observable, oldValue, newValue) -> updateSettings());
        }
        brushColor.setTooltip(new Tooltip("Цвет новых точек и отпечатков кистей"));
        size.setTooltip(new Tooltip("Размер точки, диаметр круга или сторона квадрата: 1–50 пикселей"));
        background.setTooltip(new Tooltip("Цвет фона; сохраняется вместе с рисунком"));
        fill.setTooltip(new Tooltip("Добавить заливку; изменения выбранной фигуры нужно применить"));
        border.setTooltip(new Tooltip("Добавить контур с заданным цветом и толщиной"));
        shadow.setTooltip(new Tooltip("Добавить тень с цветом, прозрачностью и смещением"));
        fillColor.setTooltip(new Tooltip("Цвет заливки полигона"));
        borderColor.setTooltip(new Tooltip("Цвет контура полигона"));
        shadowColor.setTooltip(new Tooltip("Цвет тени; прозрачность задаётся в палитре"));
        borderWidth.setTooltip(new Tooltip("Толщина контура от 1 до 20 пикселей"));
        shadowX.setTooltip(new Tooltip("Горизонтальное смещение тени от −50 до 50"));
        shadowY.setTooltip(new Tooltip("Вертикальное смещение тени от −50 до 50"));
        innerFrame.setTooltip(new Tooltip("Внутренняя рамка полигона; для выбранной фигуры нажмите «Применить»"));
        innerFrameColor.setTooltip(new Tooltip("Цвет внутренней рамки"));
        innerFrameInset.setTooltip(new Tooltip("Расстояние от края до середины линии рамки: 1–50 пикселей"));
    }

    private void connectMouse() {
        canvas.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY) return;
            pressed = true;
            previousX = event.getX(); previousY = event.getY();
            model.beginGesture();
            switch (model.getTool()) {
                case SELECT -> {
                    Shape selected = model.select(event.getX(), event.getY());
                    if (selected != null && selected.getVertices().size() >= 3) {
                        loadControls(Settings.from(selected, model.getDrawing().getSettings()));
                    }
                }
                case POLYGON -> draft.add(new Vertex(event.getX(), event.getY()));
                default -> model.addPixel(event.getX(), event.getY());
            }
            refresh();
        });
        canvas.setOnMouseDragged(event -> {
            if (!pressed || !event.isPrimaryButtonDown()) return;
            double x = Math.max(0, Math.min(canvas.getWidth(), event.getX()));
            double y = Math.max(0, Math.min(canvas.getHeight(), event.getY()));
            double dx = x - previousX, dy = y - previousY;
            if (model.getTool() == Tool.SELECT) model.moveSelected(dx, dy);
            else if (model.getTool() != Tool.POLYGON) {
                // Промежуточные отпечатки не дают разрывов при быстром движении.
                double spacing = model.getDrawing().getSettings().brushSize / 3;
                int steps = (int) Math.ceil(Math.hypot(dx, dy) / Math.max(1, spacing));
                for (int i = 1; i <= steps; i++) {
                    model.addPixel(previousX + dx * i / steps, previousY + dy * i / steps);
                }
            }
            previousX = x; previousY = y;
            refresh();
        });
        canvas.setOnMouseReleased(event -> { pressed = false; model.endGesture(); });
    }

    private void finishPolygon() {
        if (draft.size() < 3) { status.setText("Для полигона нужны хотя бы три вершины."); return; }
        try {
            model.addPolygon(draft, readSettings());
            draft.clear();
            refresh();
        } catch (IllegalArgumentException error) { showError(error.getMessage()); }
    }

    private Settings readSettings() {
        Settings settings = new Settings();
        settings.brushColor = brushColor.getValue().toString();
        settings.brushSize = size.getValue();
        settings.backgroundColor = background.getValue().toString();
        settings.fill = fill.isSelected(); settings.fillColor = fillColor.getValue().toString();
        settings.border = border.isSelected(); settings.borderColor = borderColor.getValue().toString();
        settings.borderWidth = borderWidth.getValue();
        settings.shadow = shadow.isSelected(); settings.shadowColor = shadowColor.getValue().toString();
        settings.shadowX = shadowX.getValue(); settings.shadowY = shadowY.getValue();
        settings.innerFrame = innerFrame.isSelected();
        settings.innerFrameColor = innerFrameColor.getValue().toString();
        settings.innerFrameInset = innerFrameInset.getValue();
        return settings;
    }

    private void loadControls(Settings settings) {
        loading = true;
        brushColor.setValue(Color.web(settings.brushColor));
        size.getValueFactory().setValue((int) settings.brushSize);
        background.setValue(Color.web(settings.backgroundColor));
        fill.setSelected(settings.fill); fillColor.setValue(Color.web(settings.fillColor));
        border.setSelected(settings.border); borderColor.setValue(Color.web(settings.borderColor));
        borderWidth.getValueFactory().setValue((int) settings.borderWidth);
        shadow.setSelected(settings.shadow); shadowColor.setValue(Color.web(settings.shadowColor));
        shadowX.getValueFactory().setValue((int) settings.shadowX);
        shadowY.getValueFactory().setValue((int) settings.shadowY);
        innerFrame.setSelected(settings.innerFrame);
        innerFrameColor.setValue(Color.web(settings.innerFrameColor));
        innerFrameInset.getValueFactory().setValue((int) settings.innerFrameInset);
        loading = false;
    }

    private void updateSettings() {
        if (loading) return;
        model.changeSettings(readSettings()); refresh();
    }

    private void undo() { draft.clear(); pressed = false; model.undo(); sync(); }
    private void redo() { draft.clear(); pressed = false; model.redo(); sync(); }
    private void sync() { loadControls(model.getDrawing().getSettings()); refresh(); }

    private void refresh() {
        canvas.render(model.getDrawing(), model.getSelected(), draft);
        undo.setDisable(!model.getHistory().canUndo());
        redo.setDisable(!model.getHistory().canRedo());
        delete.setDisable(model.getSelected() == null);
        Shape selected = model.getSelected();
        apply.setDisable(selected == null || selected.getVertices().size() < 3);
        finish.setDisable(model.getTool() != Tool.POLYGON || draft.size() < 3);
        status.setText("Инструмент: " + model.getTool().title + " | Объектов: "
                + model.getDrawing().getShapes().size() + " | Вершин: " + draft.size());
    }

    private void save() {
        Format selectedFormat = format.getValue();
        FileChooser chooser = chooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                selectedFormat.title, "*" + selectedFormat.extension));
        chooser.setInitialFileName("drawing" + selectedFormat.extension);
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        if (!file.getName().toLowerCase().endsWith(selectedFormat.extension)) {
            file = new File(file.getAbsolutePath() + selectedFormat.extension);
        }
        try {
            Drawing drawing = model.getDrawing();
            DrawingExporter exporter = new DrawingExporter();
            switch (selectedFormat) {
                case PROJECT -> store.save(drawing, file.toPath());
                case SVG -> exporter.export(drawing, new SvgBuilder(file.toPath()));
                case JSON -> exporter.export(drawing, new JsonBuilder(file.toPath()));
            }
            status.setText("Рисунок сохранён: " + file.getName());
        } catch (IOException error) { showError("Не удалось сохранить рисунок: " + error.getMessage()); }
    }

    private void open() {
        FileChooser chooser = chooser();
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Проект Java", "*.ser"),
                new FileChooser.ExtensionFilter("Все файлы", "*.*"));
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;
        try {
            Drawing loaded = store.load(file.toPath());
            model.open(loaded);
            draft.clear(); pressed = false;
            sync();
        } catch (IOException error) { showError("Не удалось открыть рисунок: " + error.getMessage()); }
    }

    private FileChooser chooser() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Рисунок");
        return chooser;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.initOwner(stage);
        alert.setHeaderText("Ошибка");
        alert.showAndWait();
    }

    private static Button button(String text, String hint, Runnable action) {
        Button button = new Button(text);
        button.setTooltip(new Tooltip(hint));
        button.setOnAction(event -> action.run());
        return button;
    }

    private static Spinner<Integer> spinner(int min, int max, int value) {
        Spinner<Integer> spinner = new Spinner<>(min, max, value);
        spinner.setPrefWidth(125);
        return spinner;
    }
}
