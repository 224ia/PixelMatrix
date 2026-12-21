package com.example.projectmatrix.controllers;

import java.util.Stack;

public class ActionManager {
    public record Action(int[] prevMatrix, int[] newMatrix, boolean updateDevice) {
        public Action {
            prevMatrix = prevMatrix.clone();
            newMatrix = newMatrix.clone();
        }
    }

    @FunctionalInterface
    public interface OnExecuteOrUndoListener {
        void onAction(Action action, boolean execute);
    }

    private OnExecuteOrUndoListener listener;

    private final Stack<Action> undoStack = new Stack<>();
    private final Stack<Action> redoStack = new Stack<>();

    @FunctionalInterface
    public interface OnStackChangedListener {
        void onChange(boolean undoStackEmpty, boolean redoStackEmpty);
    }

    private final OnStackChangedListener stackListener;

    public ActionManager(OnStackChangedListener stackListener) {
        this.stackListener = stackListener;
    }

    private void execute(Action action) {
        undoStack.push(action);
        redoStack.clear();

        if (stackListener != null) {
            stackListener.onChange(undoStack.empty(), true);
        }

        if (listener != null) {
            listener.onAction(action, true);
        }
    }

    public void execute(int[] prevMatrix, int[] newMatrix) {
        execute(new Action(prevMatrix, newMatrix, true));
    }

    public void execute(int[] prevMatrix, int[] newMatrix, boolean updateDevice) {
        execute(new Action(prevMatrix, newMatrix, updateDevice));
    }

    public void undo() {
        if (undoStack.empty()) return;

        Action action = undoStack.pop();
        redoStack.push(action);

        if (stackListener != null) {
            stackListener.onChange(undoStack.empty(), redoStack.empty());
        }

        if (listener != null) {
            listener.onAction(action, false);
        }
    }

    public void redo() {
        if (redoStack.empty()) return;

        Action action = redoStack.pop();
        undoStack.push(action);

        if (stackListener != null) {
            stackListener.onChange(undoStack.empty(), redoStack.empty());
        }

        if (listener != null) {
            listener.onAction(action, true);
        }
    }

    public boolean canUndo() {
        return !undoStack.empty();
    }
    public boolean canRedo() {
        return !redoStack.empty();
    }

    public void setOnExecuteOrUndoListener(OnExecuteOrUndoListener listener) {
        this.listener = listener;
    }
}
