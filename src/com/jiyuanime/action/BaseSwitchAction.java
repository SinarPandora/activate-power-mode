package com.jiyuanime.action;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.ToggleAction;
import com.intellij.openapi.project.DumbAware;
import com.jiyuanime.ActivatePowerModeManage;
import com.jiyuanime.config.Config;
import org.jetbrains.annotations.NotNull;

abstract class BaseSwitchAction extends ToggleAction implements DumbAware {

    protected Config.State state = Config.getInstance().state;

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public boolean isSelected(@NotNull AnActionEvent event) {
        return getSwitchFieldValue();
    }

    @Override
    public void setSelected(@NotNull AnActionEvent event, boolean selected) {
        if (selected) {
            enable(event);
        } else {
            disable(event);
        }
    }

    protected void disable(AnActionEvent event) {
        setSwitchFieldValue(false);
        ActivatePowerModeManage.getInstance().refreshEffects();
    }

    protected void enable(AnActionEvent event) {
        setSwitchFieldValue(true);
        ActivatePowerModeManage.getInstance().refreshEffects();
    }

    abstract boolean getSwitchFieldValue();

    abstract void setSwitchFieldValue(boolean isEnable);
}
