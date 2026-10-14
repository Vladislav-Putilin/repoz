package com.example.repoz2;

import java.util.ArrayDeque;
import java.util.Deque;

/** Хранитель: стек независимых снимков состояния до каждого действия. */
public class History {
    private static final int LIMIT = 50;
    private final Deque<Drawing> undo = new ArrayDeque<>();
    private final Deque<Drawing> redo = new ArrayDeque<>();

    public void remember(Drawing drawing) {
        undo.push(drawing.copy());
        if (undo.size() > LIMIT) undo.removeLast();
        redo.clear();
    }

    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }

    public Drawing undo(Drawing current) {
        if (!canUndo()) return current;
        redo.push(current.copy());
        return undo.pop();
    }

    public Drawing redo(Drawing current) {
        if (!canRedo()) return current;
        undo.push(current.copy());
        return redo.pop();
    }

    public void clear() { undo.clear(); redo.clear(); }
}
