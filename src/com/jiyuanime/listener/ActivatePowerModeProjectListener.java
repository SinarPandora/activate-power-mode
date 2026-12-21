package com.jiyuanime.listener;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import com.intellij.openapi.project.ProjectManagerListener;
import com.jiyuanime.ActivatePowerModeManage;
import com.jiyuanime.config.Config;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Author: sinar
 * 2020/3/23 20:57
 */
public class ActivatePowerModeProjectListener implements ProjectActivity, ProjectManagerListener {
    @Override
    public @Nullable Object execute(@NotNull Project project, @NotNull Continuation<? super Unit> continuation) {
        if (Config.getInstance().state.IS_ENABLE) {
            ApplicationManager.getApplication().invokeLater(() -> {
                if (!project.isDisposed()) {
                    ActivatePowerModeManage.getInstance().init(project);
                }
            });
        }
        return Unit.INSTANCE;
    }

    @Override
    public void projectClosed(@NotNull Project project) {
        ActivatePowerModeManage.getInstance().destroy(project, true);
    }
}
