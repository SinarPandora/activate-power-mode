package com.jiyuanime.combo;

import com.intellij.ui.JBColor;

import java.awt.Color;

/**
 * 连击颜色阶梯：连击越高颜色越亮，浅色和深色主题各配一套。
 */
public final class ComboColors {

    /** 每一档开始的连击数 */
    private static final int[] THRESHOLDS = {0, 10, 30, 60, 100, 150};
    /** 浅色主题用的颜色，比深色主题略深，保证白底上看得清 */
    private static final int[] LIGHT_RGB = {0x00A600, 0x007A99, 0x1F5FBF, 0x7A1FC7, 0xC25400, 0xC21A1A};
    /** 深色主题用的颜色 */
    private static final int[] DARK_RGB = {0x00E600, 0x00E5FF, 0x4D9FFF, 0xB36BFF, 0xFF9A1F, 0xFF3B3B};

    private static final Color[] COLORS = new Color[THRESHOLDS.length];

    static {
        for (int i = 0; i < THRESHOLDS.length; i++) {
            COLORS[i] = new JBColor(new Color(LIGHT_RGB[i]), new Color(DARK_RGB[i]));
        }
    }

    private ComboColors() {
    }

    /**
     * 返回连击数对应的颜色，颜色会随主题自动切换
     */
    public static Color colorFor(int combo) {
        for (int i = THRESHOLDS.length - 1; i >= 0; i--) {
            if (combo >= THRESHOLDS[i]) {
                return COLORS[i];
            }
        }
        return COLORS[0];
    }
}
