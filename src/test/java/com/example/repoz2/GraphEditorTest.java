package com.example.repoz2;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;
import static org.junit.jupiter.api.Assertions.*;

class GraphEditorTest {
    @Test void drawsEditsMovesAndRestoresThroughUserInterface() throws Exception {
        CompletableFuture<Void> result = new CompletableFuture<>();
        Platform.startup(() -> {
            Stage stage = new Stage();
            try {
                new GraphEditor().start(stage);
                Parent root = stage.getScene().getRoot();
                root.applyCss(); root.layout();
                Canvas canvas = (Canvas) root.lookup("#drawing-canvas");
                ComboBox<?> formats = (ComboBox<?>) root.lookup("#file-format");
                assertEquals(List.of("Проект (.ser)", "Экспорт SVG", "Экспорт JSON"),
                        formats.getItems().stream().map(Object::toString).toList());
                assertTrue(((ToggleButton) root.lookup("#tool-POINT")).isSelected());
                for (Tool tool : Tool.values()) {
                    ToggleButton toggle = (ToggleButton) root.lookup("#tool-" + tool.name());
                    assertFalse(toggle.getTooltip().getText().isBlank());
                }
                for (javafx.scene.Node node : root.lookupAll(".button")) {
                    if (node instanceof Button button) assertNotNull(button.getTooltip());
                }
                assertColor(Color.WHITE, pixel(canvas, 50, 20));
                ColorPicker brush = (ColorPicker) root.lookup("#brush-color");
                brush.setValue(Color.RED); brush.fireEvent(new ActionEvent());
                @SuppressWarnings("unchecked")
                Spinner<Integer> size = (Spinner<Integer>) root.lookup("#brush-size");
                size.getValueFactory().setValue(24);
                press(canvas, 20, 20); drag(canvas, 70, 20); release(canvas, 70, 20);
                assertColor(Color.RED, pixel(canvas, 50, 20)); // TestCase1.1
                assertColor(Color.RED, pixel(canvas, 50, 29)); // У точки изменился диаметр.
                tool(root, Tool.CIRCLE); click(canvas, 110, 100);
                tool(root, Tool.SQUARE); click(canvas, 150, 100);
                assertColor(Color.RED, pixel(canvas, 110, 100));
                assertColor(Color.RED, pixel(canvas, 155, 105));
                tool(root, Tool.POLYGON);
                click(canvas, 200, 100); click(canvas, 300, 100); click(canvas, 250, 200);
                button(root, "Завершить").fire();
                assertColor(Color.web("#93c5fd"), pixel(canvas, 250, 130));
                tool(root, Tool.SELECT); click(canvas, 250, 140);
                assertFalse(button(root, "Удалить").isDisabled());
                ColorPicker fill = (ColorPicker) root.lookup("#fill-color");
                fill.setValue(Color.LIME); fill.fireEvent(new ActionEvent());
                ((CheckBox) root.lookup("#shadow-enabled")).fire();
                button(root, "Применить к полигону").fire();
                assertColor(Color.LIME, pixel(canvas, 250, 130));
                press(canvas, 250, 140); drag(canvas, 270, 160); release(canvas, 270, 160);
                assertColor(Color.WHITE, pixel(canvas, 205, 105));
                button(root, "Отменить").fire();
                assertColor(Color.LIME, pixel(canvas, 250, 130));
                button(root, "Повторить").fire();
                assertColor(Color.WHITE, pixel(canvas, 205, 105));
                click(canvas, 270, 150);
                button(root, "Удалить").fire();
                button(root, "Отменить").fire();
                button(root, "Очистить").fire();
                assertColor(Color.WHITE, pixel(canvas, 50, 20));
                assertColor(Color.WHITE, pixel(canvas, 270, 150));
                button(root, "Отменить").fire();
                assertColor(Color.RED, pixel(canvas, 50, 20));
                assertColor(Color.LIME, pixel(canvas, 270, 150));
                verifyDecoratorLayers();
                verifyInnerFrameInterface(root, canvas);
                // Небольшой осмысленный рисунок для визуальной проверки готового окна.
                button(root, "Новый").fire();
                tool(root, Tool.POINT); press(canvas, 80, 80); drag(canvas, 190, 120); drag(canvas, 290, 70); release(canvas, 290, 70);
                tool(root, Tool.CIRCLE); press(canvas, 80, 170); drag(canvas, 290, 170); release(canvas, 290, 170);
                tool(root, Tool.SQUARE); press(canvas, 80, 230); drag(canvas, 290, 230); release(canvas, 290, 230);
                tool(root, Tool.POLYGON);
                click(canvas, 430, 90); click(canvas, 620, 100); click(canvas, 670, 240); click(canvas, 520, 300); click(canvas, 400, 210);
                ((CheckBox) root.lookup("#shadow-enabled")).fire();
                ((CheckBox) root.lookup("#inner-frame-enabled")).fire();
                button(root, "Завершить").fire();
                tool(root, Tool.SELECT); click(canvas, 520, 180);
                root.applyCss(); root.layout();
                writePng(root.snapshot(null, null), Path.of("target", "editor-preview.png"));
                result.complete(null);
            } catch (Throwable error) { result.completeExceptionally(error); }
            finally { stage.close(); }
        });
        try { result.get(45, TimeUnit.SECONDS); }
        finally { Platform.exit(); }
    }

    private void verifyDecoratorLayers() {
        Polygon polygon = new Polygon(List.of(new Vertex(20, 20), new Vertex(80, 20),
                new Vertex(80, 80), new Vertex(20, 80)));
        Shape first = new ShadowDecorator(new BorderDecorator(new FillDecorator(polygon, "red"), "blue", 4), "black", 10, 10);
        Shape reversed = new FillDecorator(new BorderDecorator(new ShadowDecorator(polygon.copy(), "black", 10, 10), "blue", 4), "red");
        Canvas canvas = new Canvas(120, 120);
        for (Shape shape : List.of(first, reversed)) {
            var graphics = canvas.getGraphicsContext2D();
            graphics.setFill(Color.WHITE); graphics.fillRect(0, 0, 120, 120);
            shape.draw(graphics);
            assertColor(Color.RED, pixel(canvas, 50, 50));
            assertColor(Color.BLUE, pixel(canvas, 20, 50));
            assertColor(Color.BLACK, pixel(canvas, 85, 50));
        }
        // Внешний новый декоратор не требует менять Polygon.
        Shape transparent = new ShapeDecorator(new FillDecorator(polygon.copy(), "red")) {
            @Override public void draw(javafx.scene.canvas.GraphicsContext graphics) {
                graphics.save(); graphics.setGlobalAlpha(0.5); shape.draw(graphics); graphics.restore();
            }
            @Override public Shape copy() { throw new UnsupportedOperationException("Тестовый декоратор"); }
        };
        var graphics = canvas.getGraphicsContext2D();
        assertEquals(polygon.getVertices(), transparent.getVertices());
        assertEquals(polygon.getArea(), transparent.getArea(), 0.000001);
        graphics.setFill(Color.WHITE); graphics.fillRect(0, 0, 120, 120); transparent.draw(graphics);
        assertEquals(0.5, pixel(canvas, 50, 50).getGreen(), 0.02);
        Shape framed = new InnerFrameDecorator(first, "lime", 10);
        Shape inside = new FillDecorator(new InnerFrameDecorator(polygon.copy(), "lime", 10), "red");
        for (Shape shape : List.of(framed, inside)) {
            graphics.setFill(Color.WHITE); graphics.fillRect(0, 0, 120, 120);
            shape.draw(graphics);
            assertColor(Color.LIME, pixel(canvas, 30, 50));
            assertColor(Color.RED, pixel(canvas, 50, 50));
        }
    }

    private void verifyInnerFrameInterface(Parent root, Canvas canvas) {
        button(root, "Новый").fire();
        CheckBox frame = (CheckBox) root.lookup("#inner-frame-enabled");
        assertFalse(frame.isSelected());
        frame.fire();
        @SuppressWarnings("unchecked")
        Spinner<Integer> inset = (Spinner<Integer>) root.lookup("#inner-frame-inset");
        inset.getValueFactory().setValue(10);
        tool(root, Tool.POLYGON);
        click(canvas, 360, 80); click(canvas, 480, 80); click(canvas, 480, 200); click(canvas, 360, 200);
        button(root, "Завершить").fire();
        assertColor(Color.web("#dc2626"), pixel(canvas, 370, 140));
        tool(root, Tool.SELECT); click(canvas, 420, 140);
        ColorPicker color = (ColorPicker) root.lookup("#inner-frame-color");
        color.setValue(Color.LIME); color.fireEvent(new ActionEvent());
        inset.getValueFactory().setValue(20);
        button(root, "Применить к полигону").fire();
        assertColor(Color.LIME, pixel(canvas, 380, 140));
        assertColor(Color.web("#93c5fd"), pixel(canvas, 370, 140));
        frame.fire(); button(root, "Применить к полигону").fire();
        assertColor(Color.web("#93c5fd"), pixel(canvas, 380, 140));
        button(root, "Отменить").fire();
        assertColor(Color.LIME, pixel(canvas, 380, 140));
        click(canvas, 420, 140);
        assertTrue(frame.isSelected()); assertEquals(20, inset.getValue());
    }

    private void tool(Parent root, Tool tool) { ((ToggleButton) root.lookup("#tool-" + tool.name())).fire(); }
    private Button button(Parent root, String text) {
        return root.lookupAll(".button").stream().filter(n -> n instanceof Button b && b.getText().equals(text))
                .map(n -> (Button) n).findFirst().orElseThrow();
    }
    private void click(Canvas canvas, double x, double y) { press(canvas, x, y); release(canvas, x, y); }
    private void press(Canvas canvas, double x, double y) { mouse(canvas, MouseEvent.MOUSE_PRESSED, x, y, true); }
    private void drag(Canvas canvas, double x, double y) { mouse(canvas, MouseEvent.MOUSE_DRAGGED, x, y, true); }
    private void release(Canvas canvas, double x, double y) { mouse(canvas, MouseEvent.MOUSE_RELEASED, x, y, false); }
    private void mouse(Canvas canvas, javafx.event.EventType<MouseEvent> type, double x, double y, boolean down) {
        canvas.fireEvent(new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, 1,
                false, false, false, false, down, false, false, false, false, true,
                new PickResult(canvas, new javafx.geometry.Point3D(x, y, 0), 1)));
    }
    private Color pixel(Canvas canvas, int x, int y) { return canvas.snapshot(null, null).getPixelReader().getColor(x, y); }
    private void assertColor(Color expected, Color actual) {
        assertEquals(expected.getRed(), actual.getRed(), 0.02);
        assertEquals(expected.getGreen(), actual.getGreen(), 0.02);
        assertEquals(expected.getBlue(), actual.getBlue(), 0.02);
    }

    // Запись снимка JavaFX без дополнительной зависимости javafx-swing.
    private void writePng(WritableImage image, Path path) throws IOException {
        int width = (int) image.getWidth(), height = (int) image.getHeight();
        ByteArrayOutputStream pixels = new ByteArrayOutputStream();
        try (DeflaterOutputStream compressed = new DeflaterOutputStream(pixels)) {
            for (int y = 0; y < height; y++) {
                compressed.write(0);
                for (int x = 0; x < width; x++) {
                    int argb = image.getPixelReader().getArgb(x, y);
                    compressed.write(argb >> 16 & 255); compressed.write(argb >> 8 & 255);
                    compressed.write(argb & 255); compressed.write(argb >>> 24);
                }
            }
        }
        try (DataOutputStream output = new DataOutputStream(Files.newOutputStream(path))) {
            output.writeLong(0x89504e470d0a1a0aL);
            ByteArrayOutputStream header = new ByteArrayOutputStream();
            DataOutputStream data = new DataOutputStream(header);
            data.writeInt(width); data.writeInt(height); data.write(new byte[]{8, 6, 0, 0, 0});
            chunk(output, "IHDR", header.toByteArray());
            chunk(output, "IDAT", pixels.toByteArray()); chunk(output, "IEND", new byte[0]);
        }
    }
    private void chunk(DataOutputStream output, String name, byte[] data) throws IOException {
        byte[] type = name.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        output.writeInt(data.length); output.write(type); output.write(data);
        CRC32 crc = new CRC32(); crc.update(type); crc.update(data); output.writeInt((int) crc.getValue());
    }
}
