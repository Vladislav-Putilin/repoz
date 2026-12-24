# Архитектура

## Основные классы

```mermaid
classDiagram
    class Shape {
        <<interface>>
        +draw(graphics)
        +getVertices() List~Vertex~
        +getArea() double
        +contains(x, y)
        +bounds()
        +move(dx, dy)
        +copy()
    }
    class Pixel {
        <<abstract>>
        #x
        #y
        #size
        #color
    }
    class ShapeDecorator {
        <<abstract>>
        #shape Shape
    }
    Shape <|.. Pixel
    Pixel <|-- Point
    Pixel <|-- Circle
    Pixel <|-- Square
    PixelFactory ..> Pixel : creates
    Shape <|.. Polygon
    Polygon *-- Vertex
    Shape <|.. ShapeDecorator
    ShapeDecorator o-- Shape : wraps
    ShapeDecorator <|-- FillDecorator
    ShapeDecorator <|-- BorderDecorator
    ShapeDecorator <|-- ShadowDecorator
    Drawing *-- Shape : objects
    Drawing *-- Settings
    EditorModel --> Drawing
    EditorModel --> History
    EditorModel --> PixelFactory
    History o-- Drawing : snapshots
    GraphEditor --> EditorModel
    GraphEditor --> DrawingCanvas
    GraphEditor --> ToolSelector
    ToolSelector --> Tool
    DrawingCanvas ..> Shape : draws
    DrawingStore ..> Drawing : SER
```

`GraphEditor` получает события; `EditorModel` меняет рисунок; `DrawingCanvas`
отображает его. Создание отпечатков вынесено в `PixelFactory`.

`History` хранит независимые копии `Drawing`: это Хранитель.
Методы `copy()` создают Прототипы объектов. Перед первым изменением штриха
запоминается снимок; последующие точки того же штриха не создают новые действия.

## Декораторы

Полигон содержит вершины. Оформление хранится в обёртках, а не в отдельных
подклассах для каждой комбинации. Без обёрток виден серый пунктирный каркас.

```mermaid
sequenceDiagram
    participant C as DrawingCanvas
    participant S as ShadowDecorator
    participant B as BorderDecorator
    participant F as FillDecorator
    participant P as Polygon
    C->>S: draw(graphics)
    S->>B: drawShadow(graphics)
    B->>F: drawShadow(graphics)
    S->>B: getVertices()
    B->>F: getVertices()
    F->>P: getVertices()
    Note over S: Нарисовать тень
    S->>B: drawFill(graphics)
    B->>F: drawFill(graphics)
    F->>P: getVertices()
    Note over F: Нарисовать заливку
    S->>B: drawBorder(graphics)
    B->>F: drawBorder(graphics)
    B->>F: getVertices()
    F->>P: getVertices()
    Note over B: Нарисовать контур
```

Три прохода сохраняют порядок «тень → заливка → контур» при перестановке обёрток.
Методы `getVertices()` и `getArea()` делегируются внутренней фигуре, как на новой
UML-схеме. Площадь не зависит от оформления. У растровых отпечатков список вершин
пустой, а площадь соответствует кругу или квадрату выбранного размера.
Поиск исходного `Polygon` внутри цепочки обёрток больше не используется.

Исходники UML для плагина PlantUML: [классы](classes.puml),
[последовательность вызовов](decorators.puml). Готовые SVG лежат рядом.

## Новый паттерн: Строитель

```mermaid
classDiagram
    class ExportBuilder~T~ {
        <<interface>>
        +begin(settings)
        +addPixel(type, x, y, size, color)
        +addPolygon(vertices, style)
        +finish() T
        +close()
    }
    DrawingExporter --> Drawing : reads
    DrawingExporter --> ExportBuilder : calls steps
    ExportBuilder <|.. SvgBuilder
    ExportBuilder <|.. JsonBuilder
    SvgBuilder ..> SvgFile : returns
    JsonBuilder ..> JsonFile : returns
```

`DrawingExporter` — директор: один раз проходит список фигур от нижнего слоя
к верхнему, читает координаты и извлекает оформление. Он не знает синтаксиса SVG/JSON.
Строители получают обычные данные и сразу записывают их через `BufferedWriter`.
В памяти не накапливается документ целиком; вершины передаются для одного полигона.

`T` — тип результата строителя: для SVG это `SvgFile`, для JSON — `JsonFile`.
Оба класса содержат путь к готовому файлу и наследуются только от `Object`.
Иерархия базового класса файла не нужна. Новому формату нужен свой строитель;
изменения `Drawing`, фигур и общего обхода не требуются.
Вершины читаются через `Shape.getVertices()`, без приведения к `Polygon`.

```mermaid
sequenceDiagram
    participant UI as GraphEditor
    participant E as DrawingExporter
    participant B as ExportBuilder
    UI->>E: export(drawing, builder)
    E->>B: begin(settings)
    loop Каждый объект в порядке рисования
        E->>B: addPixel(...) или addPolygon(...)
    end
    E->>B: finish()
    B-->>E: SvgFile или JsonFile
    E->>B: close()
    E-->>UI: результат
```

FR-3.9.1: обход и чтение геометрии отделены от формата.
FR-3.10.1: два независимых класса результата.
FR-3.10.2: последовательная обработка и запись объектов.

`DrawingStore` остаётся отдельным простым хранилищем редактируемого проекта `.ser`.
Цвета хранятся строками, так как JavaFX Color не Serializable. Чтение ограничено
фильтром классов и проверками модели. Экспортные SVG/JSON обратно не импортируются.
