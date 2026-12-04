package com.nuitinfo.explorer.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class VigilanceComponents {

    @Column(name = "comp_reaction", nullable = false)
    private Integer reaction;

    @Column(name = "comp_activity", nullable = false)
    private Integer activity;

    @Column(name = "comp_gait", nullable = false)
    private Integer gait;

    @Column(name = "comp_alert_resp", nullable = false)
    private Integer alertResponsiveness;

    @Column(name = "comp_physiology", nullable = false)
    private Integer physiology;

    public VigilanceComponents() {}

    public VigilanceComponents(Integer reaction, Integer activity, Integer gait,
                               Integer alertResponsiveness, Integer physiology) {
        this.reaction = reaction;
        this.activity = activity;
        this.gait = gait;
        this.alertResponsiveness = alertResponsiveness;
        this.physiology = physiology;
    }

    public Integer getReaction() {
        return reaction;
    }

    public void setReaction(Integer reaction) {
        this.reaction = reaction;
    }

    public Integer getActivity() {
        return activity;
    }

    public void setActivity(Integer activity) {
        this.activity = activity;
    }

    public Integer getGait() {
        return gait;
    }

    public void setGait(Integer gait) {
        this.gait = gait;
    }

    public Integer getAlertResponsiveness() {
        return alertResponsiveness;
    }

    public void setAlertResponsiveness(Integer alertResponsiveness) {
        this.alertResponsiveness = alertResponsiveness;
    }

    public Integer getPhysiology() {
        return physiology;
    }

    public void setPhysiology(Integer physiology) {
        this.physiology = physiology;
    }
}
