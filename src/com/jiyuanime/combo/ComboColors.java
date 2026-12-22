package com.jiyuanime.combo;

import com.intellij.ui.JBColor;
import com.jiyuanime.config.Config;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 连击颜色阶梯：从配置读取每一档的阈值和深浅主题色，配置变更时调用 {@link #invalidate()}，下次取色时重新解析。
 */
public final class ComboColors {

    private static final Color FALLBACK_COLOR = new JBColor(new Color(0x00A600), new Color(0x00E600));

    private static volatile List<ResolvedStep> cachedSteps;

    private ComboColors() {
    }

    /**
     * 配置变更后调用。这里不能读取 Config，因为 Config 加载配置时也会调用它，读取会造成服务循环初始化
     */
    public static void invalidate() {
        cachedSteps = null;
    }

    /**
     * 返回连击数对应的颜色，颜色会随主题自动切换
     */
    public static Color colorFor(int combo) {
        List<ResolvedStep> steps = cachedSteps;
        if (steps == null) {
            steps = buildSteps(Config.getInstance().state.COMBO_COLOR_STEPS);
            cachedSteps = steps;
        }
        if (steps.isEmpty()) {
            return FALLBACK_COLOR;
        }
        for (int i = steps.size() - 1; i >= 0; i--) {
            if (combo >= steps.get(i).threshold) {
                return steps.get(i).color;
            }
        }
        return steps.get(0).color;
    }

    public static Color parseHex(String hex, Color fallback) {
        if (hex == null) return fallback;
        String s = hex.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() != 6) return fallback;
        try {
            return new Color(Integer.parseInt(s, 16));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public static String toHex(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    private static List<ResolvedStep> buildSteps(List<Config.ComboColorStep> raw) {
        List<Config.ComboColorStep> source = (raw == null || raw.isEmpty())
                ? Config.defaultComboColorSteps()
                : raw;
        List<ResolvedStep> result = new ArrayList<>(source.size());
        for (Config.ComboColorStep step : source) {
            Color light = parseHex(step.lightColor, new Color(0x00A600));
            Color dark = parseHex(step.darkColor, new Color(0x00E600));
            result.add(new ResolvedStep(step.threshold, new JBColor(light, dark)));
        }
        result.sort(Comparator.comparingInt(s -> s.threshold));
        return result;
    }

    private record ResolvedStep(int threshold, Color color) {
    }
}
