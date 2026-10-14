package com.example.repoz2;

import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import java.util.function.Consumer;

public class ToolSelector extends HBox {
    public ToolSelector(Consumer<Tool> onSelect) {
        super(5);
        ToggleGroup group = new ToggleGroup();
        for (Tool tool : Tool.values()) {
            ToggleButton button = new ToggleButton(tool.title);
            button.setId("tool-" + tool.name());
            button.setTooltip(new Tooltip(tool.hint));
            button.setToggleGroup(group);
            button.setSelected(tool == Tool.POINT);
            button.setOnAction(event -> {
                button.setSelected(true); // Всегда выбран ровно один инструмент.
                onSelect.accept(tool);
            });
            getChildren().add(button);
        }
    }
}
