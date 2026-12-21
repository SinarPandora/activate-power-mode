package com.jiyuanime.action;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.jiyuanime.ActivatePowerModeManage;

/**
 * Combo开关
 */
public class ComboSwitchAction extends BaseSwitchAction {

    @Override
    boolean getSwitchFieldValue() {
        return state.IS_COMBO;
    }

    @Override
    void setSwitchFieldValue(boolean isEnable) {
        state.IS_COMBO = isEnable;
    }

    @Override
    protected void disable(AnActionEvent event) {
        setSwitchFieldValue(false);
        if (event.getProject() != null) {
            ActivatePowerModeManage.getInstance().clearComboView(event.getProject());
        }
    }

    @Override
    protected void enable(AnActionEvent event) {
        setSwitchFieldValue(true);
        if (state.IS_ENABLE) {
            ActivatePowerModeManage.getInstance().initComboView(event.getProject());
        }
    }
}
