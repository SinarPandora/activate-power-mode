package com.jiyuanime.action;

import com.intellij.openapi.actionSystem.ActionGroup;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.Separator;
import com.intellij.openapi.actionSystem.ToggleAction;
import com.intellij.openapi.project.DumbAware;
import com.intellij.ui.ColorChooserService;
import com.jiyuanime.ActivatePowerModeBundle;
import com.jiyuanime.colorful.ColorFactory;
import com.jiyuanime.config.Config;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.*;

/**
 * 窗口菜单中的「颜色」二级菜单：可直接切换粒子颜色模式与随机色系
 */
public class ParticleColorActionGroup extends ActionGroup implements DumbAware {

    private final AnAction[] children;

    public ParticleColorActionGroup() {
        setPopup(true);
        this.children = new AnAction[]{
                new ModeAction("action.ParticleColor.followCode", Mode.FOLLOW_CODE),
                new ModeAction("action.ParticleColor.followCombo", Mode.FOLLOW_COMBO),
                new ModeAction("action.ParticleColor.random", Mode.RANDOM),
                new CustomColorAction(),
                Separator.getInstance(),
                new SchemeAction(ColorFactory.SCHEME_MACARON, "settings.particleColor.scheme.macaron"),
                new SchemeAction(ColorFactory.SCHEME_MORANDI, "settings.particleColor.scheme.morandi"),
                new SchemeAction(ColorFactory.SCHEME_GRAYSCALE, "settings.particleColor.scheme.grayscale"),
                new SchemeAction(ColorFactory.SCHEME_CHINESE, "settings.particleColor.scheme.chinese"),
                new SchemeAction(ColorFactory.SCHEME_NORD, "settings.particleColor.scheme.nord"),
                new SchemeAction(ColorFactory.SCHEME_CATPPUCCIN, "settings.particleColor.scheme.catppuccin"),
                new SchemeAction(ColorFactory.SCHEME_DRACULA, "settings.particleColor.scheme.dracula")
        };
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public AnAction @NotNull [] getChildren(@Nullable AnActionEvent e) {
        return children;
    }

    private enum Mode {
        FOLLOW_CODE,
        FOLLOW_COMBO,
        RANDOM
    }

    private static final class ModeAction extends ToggleAction implements DumbAware {
        private final Mode mode;

        ModeAction(String messageKey, Mode mode) {
            super(() -> ActivatePowerModeBundle.message(messageKey));
            this.mode = mode;
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() {
            return ActionUpdateThread.EDT;
        }

        @Override
        public boolean isSelected(@NotNull AnActionEvent e) {
            Config.State state = Config.getInstance().state;
            if (state.PARTICLE_COLOR != null) {
                return false;
            }
            return switch (mode) {
                case FOLLOW_CODE -> !state.IS_FOLLOW_COMBO_COLOR && !state.IS_COLORFUL;
                case FOLLOW_COMBO -> state.IS_FOLLOW_COMBO_COLOR;
                case RANDOM -> !state.IS_FOLLOW_COMBO_COLOR && state.IS_COLORFUL;
            };
        }

        @Override
        public void setSelected(@NotNull AnActionEvent e, boolean selected) {
            if (!selected) {
                return;
            }
            Config.State state = Config.getInstance().state;
            state.PARTICLE_COLOR = null;
            state.IS_FOLLOW_COMBO_COLOR = (mode == Mode.FOLLOW_COMBO);
            state.IS_COLORFUL = (mode == Mode.RANDOM);
        }
    }

    private static final class CustomColorAction extends ToggleAction implements DumbAware {
        CustomColorAction() {
            super(() -> ActivatePowerModeBundle.message("action.ParticleColor.custom"));
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() {
            return ActionUpdateThread.EDT;
        }

        @Override
        public boolean isSelected(@NotNull AnActionEvent e) {
            return Config.getInstance().state.PARTICLE_COLOR != null;
        }

        @Override
        public void setSelected(@NotNull AnActionEvent e, boolean selected) {
            Config.State state = Config.getInstance().state;
            Color initial = state.PARTICLE_COLOR != null ? state.PARTICLE_COLOR : Color.WHITE;
            Color picked = ColorChooserService.getInstance().showDialog(
                    e.getProject(),
                    null,
                    ActivatePowerModeBundle.message("settings.comboColors.pickTitle"),
                    initial
            );
            if (picked != null) {
                state.PARTICLE_COLOR = picked;
                state.IS_FOLLOW_COMBO_COLOR = false;
                state.IS_COLORFUL = false;
            }
        }
    }

    private static final class SchemeAction extends ToggleAction implements DumbAware {
        private final String schemeCode;

        SchemeAction(String schemeCode, String messageKey) {
            super(() -> ActivatePowerModeBundle.message(messageKey));
            this.schemeCode = schemeCode;
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() {
            return ActionUpdateThread.EDT;
        }

        @Override
        public boolean isSelected(@NotNull AnActionEvent e) {
            Config.State state = Config.getInstance().state;
            if (state.PARTICLE_COLOR != null || state.IS_FOLLOW_COMBO_COLOR || !state.IS_COLORFUL) {
                return false;
            }
            String current = state.COLOR_SCHEME != null ? state.COLOR_SCHEME : ColorFactory.SCHEME_MACARON;
            return schemeCode.equals(current);
        }

        @Override
        public void setSelected(@NotNull AnActionEvent e, boolean selected) {
            if (!selected) {
                return;
            }
            Config.State state = Config.getInstance().state;
            state.PARTICLE_COLOR = null;
            state.IS_FOLLOW_COMBO_COLOR = false;
            state.IS_COLORFUL = true;
            state.COLOR_SCHEME = schemeCode;
        }
    }
}
