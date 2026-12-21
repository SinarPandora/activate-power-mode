package com.jiyuanime.action;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.jiyuanime.ActivatePowerModeManage;


/**
 * ActivatePower 开启 Action
 * Created by KADO on 2016/12/1.
 */
public class ActivatePowerEnableAction extends BaseSwitchAction {

    @Override
    protected void disable(AnActionEvent event) {
        setSwitchFieldValue(false);
        ActivatePowerModeManage.getInstance().destroyAll();
    }

    @Override
    protected void enable(AnActionEvent event) {
        setSwitchFieldValue(true);
        ActivatePowerModeManage.getInstance().init(event.getProject());
    }

    @Override
    boolean getSwitchFieldValue() {
        return state.IS_ENABLE;
    }

    @Override
    void setSwitchFieldValue(boolean isEnable) {
        state.IS_ENABLE = isEnable;
    }
}
