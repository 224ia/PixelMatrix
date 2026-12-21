package com.example.projectmatrix.main;

import com.example.projectmatrix.records.Frame;

import java.util.ArrayList;
import java.util.List;

public class FrameList {
    public static final int MAX_FRAMES = 255, MIN_DELAY = 50, MAX_DELAY = 65535;

    private final List<Frame> frames = new ArrayList<>();
    private long nextId = 1;
    private long selectedId = -1;

    public List<Frame> snapshot() {
        return List.copyOf(frames);
    }
    public int getSelectedIndex() {
        return getIndexById(selectedId);
    }

    public boolean add(int[] pixels, int delay) {
        if (frames.size() >= MAX_FRAMES) return false;
        Frame frame = new Frame(nextId++, pixels.clone(), delay);
        frames.add(frame);
        return true;
    }

    public void addAll(List<Frame> frames) {
        if (frames.size() >= MAX_FRAMES) return;
        for (Frame frame : frames) {
            if (!add(frame.pixels(), frame.delay())) break;
        }
    }

    public boolean remove(int index) {
        if (!validIndex(index)) return false;
        long id = frames.remove(index).id();
        if (id == selectedId) {
            selectedId = -1;
            return true;
        }
        return false;
    }

    public void clear() {
        frames.clear();
        selectedId = -1;
    }

    public void move(int from, int to) {
        if (!validIndex(from) || !validIndex(to) || from == to) return;
        frames.add(to, frames.remove(from));
    }

    public void setDelay(int index, int delay) {
        if (!validIndex(index)) return;
        if (delay <= MIN_DELAY || delay > MAX_DELAY) return;
        Frame frame = frames.get(index);
        frames.set(index, new Frame(frame.id(), frame.pixels(), delay));
    }

    public void select(int index) {
        selectedId = validIndex(index) ? index : -1;
    }

    public void updateSelected(int[] pixels) {
        int i = getSelectedIndex();
        if (i < 0) return;
        Frame frame = frames.get(i);
        frames.set(i, new Frame(frame.id(), pixels.clone(), frame.delay()));
    }

    public int size() {
        return frames.size();
    }

    public Frame get(int index) {
        return frames.get(index);
    }

    private boolean validIndex(int index) {
        return index >= 0 && index < frames.size();
    }

    private int getIndexById(long id) {
        for (int i = 0; i < frames.size(); i++) {
            if (frames.get(i).id() == id) {
                return i;
            }
        }
        return -1;
    }
}
