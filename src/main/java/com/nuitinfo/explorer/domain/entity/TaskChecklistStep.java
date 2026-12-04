package com.nuitinfo.explorer.domain.entity;

public class TaskChecklistStep {
    private String id;
    private String label;
    private boolean done;

    public TaskChecklistStep() {}

    public TaskChecklistStep(String id, String label, boolean done) {
        this.id = id;
        this.label = label;
        this.done = done;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }
}
