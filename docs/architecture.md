# Архитектура

## Разделение ответственности

GraphEditor получает события мыши и кнопок. ToolSelector сообщает выбранный Tool.
EditorModel выполняет действия с Drawing и History; PixelFactory создаёт только
растровые элементы. DrawingCanvas отображает объекты через общий интерфейс Shape.
DrawingStore отвечает за файлы и не используется моделью для рисования.

Общий интерфейс Shape объединяет обе ветви. Pixel — требуемый абстрактный базовый
класс растровых элементов. Polygon хранит копию списка вершин, вычисляет попадание
точки и границы. Его оформление не зашито в наследников для каждой комбинации свойств.

## UML классов

```mermaid
classDiagram
    class Shape {
        <<interface>>
        +draw(GraphicsContext)
        +contains(x, y) boolean
        +bounds() Rectangle2D
        +move(dx, dy)
        +copy() Shape
    }
    class Pixel {
        <<abstract>>
        #x double
        #y double
        #size double
        #color String
    }
    class Polygon {
        -vertices List~Vertex~
        +getVertices() List~Vertex~
    }
    class ShapeDecorator {
        <<abstract>>
        #shape Shape
        +polygon() Polygon
        #drawShadow(GraphicsContext)
        #drawFill(GraphicsContext)
        #drawBorder(GraphicsContext)
    }
    Shape <|.. Pixel
    Pixel <|-- Point
    Pixel <|-- Circle
    Pixel <|-- Square
    Shape <|.. Polygon
    Shape <|.. ShapeDecorator
    ShapeDecorator o-- Shape : wrapped
    ShapeDecorator <|-- FillDecorator
    ShapeDecorator <|-- BorderDecorator
    ShapeDecorator <|-- ShadowDecorator
    Polygon *-- Vertex
    PixelFactory ..> Pixel : creates
    PixelFactory ..> Tool
    Drawing *-- Shape : shapes
    Drawing *-- Settings
    History o-- Drawing : snapshots
    EditorModel *-- Drawing
    EditorModel *-- History
    EditorModel --> PixelFactory
    GraphEditor --> EditorModel
    GraphEditor --> DrawingCanvas
    GraphEditor --> ToolSelector
    ToolSelector --> Tool
    DrawingCanvas ..> Shape : draws
    DrawingStore ..> Drawing : save / load
    GraphEditor --> DrawingStore
```

## Последовательность создания штриха

```mermaid
sequenceDiagram
    actor User
    participant UI as GraphEditor
    participant Model as EditorModel
    participant History
    participant Factory as PixelFactory
    participant Drawing
    participant Canvas as DrawingCanvas
    User->>UI: Нажать левую кнопку
    UI->>Model: beginGesture()
    loop Нажатие и движение мыши
        UI->>Model: addPixel(x, y)
        Model->>Factory: create(tool, x, y, size, color)
        Factory-->>Model: Pixel
        opt Первый элемент штриха
            Model->>History: remember(drawing)
            History->>Drawing: copy()
        end
        Model->>Drawing: add(pixel)
        UI->>Canvas: render(drawing, selected, draft)
    end
    User->>UI: Отпустить кнопку
    UI->>Model: endGesture()
```

## Последовательность отображения декорированного полигона

Вызов draw() проходит через три слоя: тень, заливка, контур. Каждый слой
делегируется по цепочке обёрток. Благодаря этому тень остаётся под фигурой,
а контур над заливкой даже при перестановке декораторов. Геометрия берётся
из Polygon через polygon(); пунктирный каркас Polygon.draw() нужен только
для полигона совсем без декораторов.

```mermaid
sequenceDiagram
    participant C as DrawingCanvas
    participant S as ShadowDecorator
    participant B as BorderDecorator
    participant F as FillDecorator
    participant P as Polygon
    C->>S: draw(graphics)
    S->>S: drawShadow(graphics)
    S->>B: drawShadow(graphics)
    B->>F: drawShadow(graphics)
    S->>P: xs(), ys(), getVertices()
    Note over S: Нарисовать смещённую тень
    S->>B: drawFill(graphics)
    B->>F: drawFill(graphics)
    F->>P: xs(), ys(), getVertices()
    Note over F: Нарисовать заливку
    S->>B: drawBorder(graphics)
    B->>F: drawBorder(graphics)
    B->>P: xs(), ys(), getVertices()
    Note over B: Нарисовать контур
```

Для нового оформления добавляется ещё один ShapeDecorator; Polygon менять
не требуется. Это проверяется внешней тестовой обёрткой прозрачности.
В Settings.decorate() определяется набор оформления, доступный пользователю.

## Хранитель и Прототип

Перед изменением History сохраняет Drawing.copy(). Drawing копирует Settings
и каждый Shape через copy(). Геометрия и цепочки декораторов независимы,
поэтому дальнейшее перемещение не изменяет снимки истории. Стек Undo хранит
до 50 снимков. Undo переносит текущее состояние в Redo; новое действие очищает Redo.
История не сериализуется. Новый рисунок и открытие очищают её.

Это вариант паттерна «Хранитель», а не иерархия команд: методичка допускает
архитектуру истории как один из вариантов, и снимки позволяют сохранить код короче.
Drawing — составной объект с коллекцией Shape; отдельные вложенные группы
и рекурсивный Composite не требуются функциональной таблицей и не добавлялись.

## Хранение

DrawingStore использует стандартную сериализацию Java, опционально через GZIP.
Color хранится строкой, так как javafx.scene.paint.Color не Serializable.
Все сохраняемые классы имеют фиксированный serialVersionUID, кроме record Vertex,
для которого правила сериализации Java определяют значение по умолчанию.

При чтении ObjectInputFilter ограничивает классы, глубину и объём данных.
Проверка настроек и копирование через конструкторы отбрасывают повреждённую модель.
Редактор заменяет текущий Drawing только после успешного чтения.
При записи временный файл заменяет целевой после завершения сериализации.
