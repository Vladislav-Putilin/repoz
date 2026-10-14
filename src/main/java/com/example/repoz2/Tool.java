package com.example.repoz2;

public enum Tool {
    SELECT("Выбор", "Выберите объект щелчком; перетащите его мышью"),
    POINT("Точка", "Рисуйте точками, удерживая левую кнопку мыши"),
    CIRCLE("Круг", "Рисуйте круглой кистью выбранного размера"),
    SQUARE("Квадрат", "Рисуйте квадратной кистью выбранного размера"),
    POLYGON("Полигон", "Задайте вершины щелчками, затем нажмите «Завершить»");

    final String title;
    final String hint;
    Tool(String title, String hint) { this.title = title; this.hint = hint; }
}
