package com.jiyuanime.config;

import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.util.JDOMUtil;
import com.intellij.util.xmlb.XmlSerializer;
import com.jiyuanime.combo.ComboColors;
import org.jdom.Element;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.util.xmlb.XmlSerializerUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import com.intellij.openapi.application.ApplicationManager;

import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 配置文件
 * Created by KADO on 15/12/17.
 */
@State(
        name = "activate-power-mode-x",
        storages = {
                @Storage("activate-power-mode-x_setting.xml")
        }
)
public class Config implements PersistentStateComponent<Config.State> {

    public static final String DEFAULT = "default";

    private static final Logger LOG = Logger.getInstance(Config.class);
    /** 0.2.5.x 及更早版本使用的组件名和配置文件名 */
    private static final String LEGACY_COMPONENT_NAME = "activate-power-mode";
    private static final String LEGACY_FILE_NAME = "activate-power-mode_setting.xml";

    @Nullable
    @Override
    public State getState() {
        return this.state;
    }

    @Override
    public void loadState(@NotNull State state) {
        XmlSerializerUtil.copyBean(state, this.state);
        ComboColors.invalidate();
    }

    /**
     * 新配置文件不存在时调用：从 0.2.5.x 及更早版本的配置文件迁移设置
     */
    @Override
    public void noStateLoaded() {
        Path legacyFile = Path.of(PathManager.getOptionsPath(), LEGACY_FILE_NAME);
        if (!Files.isRegularFile(legacyFile)) {
            return;
        }
        try {
            Element root = JDOMUtil.load(legacyFile);
            for (Element component : root.getChildren("component")) {
                if (LEGACY_COMPONENT_NAME.equals(component.getAttributeValue("name"))) {
                    XmlSerializer.deserializeInto(this.state, component);
                    ComboColors.invalidate();
                    return;
                }
            }
        } catch (Exception e) {
            LOG.warn("Failed to migrate legacy settings from " + legacyFile, e);
        }
    }

    public State state = new State();

    public Config() {
        defaultInitState();
    }

    public void defaultInitState() {

        state.IS_ENABLE = true;

        state.IS_SPARK = true;

        state.IS_SHAKE = true;

        state.IS_COMBO = true;

        state.IS_COLORFUL = false;

        state.PARTICLE_MAX_COUNT = 5;

        state.PARTICLE_COLOR = null;

        state.PARTICLE_SIZE = 6f;

        state.OPEN_FUNCTION_BORDER = 30;
    }

    public static Config getInstance() {
        return ApplicationManager.getApplication().getService(Config.class);
    }

    public static final class State {

        /**
         * 是否开启
         */
        public boolean IS_ENABLE = true;

        /**
         * 是否震动
         */
        public boolean IS_SHAKE = true;

        /**
         * 是否显示火花
         */
        public boolean IS_SPARK = true;

        /**
         * 粒子颜色是否跟随连击颜色
         */
        public boolean IS_FOLLOW_COMBO_COLOR = false;

        /**
         * 瀑布感叹文字是否启用激进模式（连击数越高出现概率越高）
         */
        public boolean IS_EXCLAMATION_AGGRESSIVE = false;

        /**
         * 色彩鲜艳的配置项
         */
        public boolean IS_COLORFUL = false;

        /**
         * 开启效果的界限
         */
        public int OPEN_FUNCTION_BORDER = 30;

        /**
         * 敲击的时间间隔
         */
        public long CLICK_TIME_INTERVAL = 7777;

        /**
         * 敲击的最大连击数
         */
        public int MAX_CLICK_COMBO;

        /**
         * 是否开启 Combo
         */
        public boolean IS_COMBO = true;

        /**
         * 每次生成的粒子量
         */
        public int PARTICLE_MAX_COUNT = 5;

        /**
         * 粒子颜色,为null则代表auto
         */
        public Color PARTICLE_COLOR = null;

        /**
         * 粒子大小
         */
        public float PARTICLE_SIZE = 6f;

        /**
         * 字体文件位置
         */
        /** 连击字体的系统字体名，为空时使用默认像素字体 */
        public String FONT_FAMILY = null;
        /** 旧版本选择的字体文件路径，保留用于兼容 */
        public String FONT_FILE_LOCATION = null;
        /** 连击计数器语言：auto（跟随 IDE）、en（英文）、zh（中文） */
        public String COMBO_LANGUAGE = "auto";
        /** 连击计数器右边距（像素，支持正负微调，默认比原先 32px 更靠左） */
        public int COMBO_MARGIN_RIGHT = 56;
        /** 连击计数器上边距（像素，支持正负微调） */
        public int COMBO_MARGIN_TOP = 32;
        /** 连击计数器整体缩放百分比（50 ~ 200） */
        public int COMBO_SCALE_PERCENT = 100;
        /** 随机粒子色系：macaron（默认）、morandi、grayscale、chinese、nord、catppuccin、dracula */
        public String COLOR_SCHEME = "macaron";

        /**
         * 连击弹出感叹词库
         */
        public List<String> EXCLAMATION_WORDS = defaultExclamationWords();

        /**
         * 连击色阶（按阈值升序，支持深浅主题分别配色）
         */
        public List<ComboColorStep> COMBO_COLOR_STEPS = defaultComboColorSteps();
    }

    public static List<String> defaultExclamationWords() {
        return new ArrayList<>(Arrays.asList(
                "Super!", "Grand!", "Awesome!!", "Fantastic!",
                "Unbelievable!", "Impressive!", "Incredible!", "Wow!"
        ));
    }

    public static List<ComboColorStep> defaultComboColorSteps() {
        List<ComboColorStep> list = new ArrayList<>();
        list.add(new ComboColorStep(0, "#00A600", "#00E600"));
        list.add(new ComboColorStep(10, "#007A99", "#00E5FF"));
        list.add(new ComboColorStep(30, "#1F5FBF", "#4D9FFF"));
        list.add(new ComboColorStep(60, "#7A1FC7", "#B36BFF"));
        list.add(new ComboColorStep(100, "#C25400", "#FF9A1F"));
        list.add(new ComboColorStep(150, "#C21A1A", "#FF3B3B"));
        return list;
    }

    public static class ComboColorStep {
        public int threshold;
        public String lightColor = "#00A600";
        public String darkColor = "#00E600";

        public ComboColorStep() {
        }

        public ComboColorStep(int threshold, String lightColor, String darkColor) {
            this.threshold = threshold;
            this.lightColor = lightColor;
            this.darkColor = darkColor;
        }

        public ComboColorStep copy() {
            return new ComboColorStep(threshold, lightColor, darkColor);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ComboColorStep that)) return false;
            return threshold == that.threshold
                    && Objects.equals(lightColor, that.lightColor)
                    && Objects.equals(darkColor, that.darkColor);
        }

        @Override
        public int hashCode() {
            return Objects.hash(threshold, lightColor, darkColor);
        }
    }


}
