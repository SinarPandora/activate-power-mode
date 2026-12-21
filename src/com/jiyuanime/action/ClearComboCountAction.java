package com.jiyuanime.action;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.jiyuanime.ActivatePowerModeManage;
import com.jiyuanime.config.Config;
import org.jetbrains.annotations.NotNull;

/**
 * 手动清空计数器
 *
 * Author: sinar
 * 2020/3/24 23:37
 */
public class ClearComboCountAction extends AnAction {

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Config.getInstance().state.MAX_CLICK_COMBO = 0;
        ActivatePowerModeManage manager = ActivatePowerModeManage.getInstance();
        manager.clearComboView(event.getProject());
        manager.initComboView(event.getProject());
    }
}
