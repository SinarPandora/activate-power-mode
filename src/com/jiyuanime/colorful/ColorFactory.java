package com.jiyuanime.colorful;

import com.intellij.ui.JBColor;
import com.jiyuanime.config.Config;

import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 随机颜色工厂：支持马卡龙、莫兰迪、黑白灰、中国传统色、Nord、Catppuccin、Dracula 七种色系，
 * 并按当前浅色 / 深色主题自动适配明度与色板以保证清晰可见。
 * <p>
 * Created by hentai_mew on 15-12-24.
 */
public class ColorFactory {

    public static final String SCHEME_MACARON = "macaron";
    public static final String SCHEME_MORANDI = "morandi";
    public static final String SCHEME_GRAYSCALE = "grayscale";
    public static final String SCHEME_CHINESE = "chinese";
    public static final String SCHEME_NORD = "nord";
    public static final String SCHEME_CATPPUCCIN = "catppuccin";
    public static final String SCHEME_DRACULA = "dracula";

    /** 中国传统色（浅色主题：浓雅深调） */
    private static final Color[] CHINESE_LIGHT = palette(
            0xC04851, // 玉红
            0x9D2933, // 胭脂
            0xD96831, // 橘红
            0xB8860B, // 琥珀
            0x3D6B4F, // 竹青
            0x2E6E65, // 石绿
            0x2B5F75, // 靛青
            0x1E4E79, // 群青
            0x4A4266, // 黛紫
            0x7A4B7B  // 紫棠
    );

    /** 中国传统色（深色主题：清亮明调） */
    private static final Color[] CHINESE_DARK = palette(
            0xF07C82, // 桃红
            0xF9906F, // 酡颜
            0xF2BE45, // 赤金
            0xBCE672, // 松花
            0x7BCFA6, // 碧色
            0x66C18C, // 翠微
            0x70F3FF, // 蔚蓝
            0x7BBFEA, // 天青
            0xB0A4E3, // 雪青
            0xE0A9B8  // 藕荷
    );

    /** Nord（浅色主题：加深 Frost + Aurora 保证白底清晰） */
    private static final Color[] NORD_LIGHT = palette(
            0x4C7A79, 0x3D7A91, 0x4A6B8F, 0x3E5E87,
            0xA33E47, 0xB35E42, 0xB58932, 0x5E8248, 0x8A5C83
    );

    /** Nord（深色主题：官方 Frost + Aurora） */
    private static final Color[] NORD_DARK = palette(
            0x8FBCBB, 0x88C0D0, 0x81A1C1, 0x5E81AC,
            0xBF616A, 0xD08770, 0xEBCB8B, 0xA3BE8C, 0xB48EAD
    );

    /** Catppuccin Latte（官方浅色主题） */
    private static final Color[] CATPPUCCIN_LIGHT = palette(
            0xDC8A78, 0xDD7878, 0xEA76CB, 0x8839EF, 0xD20F39, 0xE64553,
            0xFE640B, 0xDF8E1D, 0x40A02B, 0x179299, 0x04A5E5, 0x209FB5,
            0x1E66F5, 0x7287FD
    );

    /** Catppuccin Mocha（官方深色主题） */
    private static final Color[] CATPPUCCIN_DARK = palette(
            0xF5E0DC, 0xF2CDCD, 0xF5C2E7, 0xCBA6F7, 0xF38BA8, 0xEBA0AC,
            0xFAB387, 0xF9E2AF, 0xA6E3A1, 0x94E2D5, 0x89DCEB, 0x74C7EC,
            0x89B4FA, 0xB4BEFE
    );

    /** Dracula Alucard（官方浅色主题） */
    private static final Color[] DRACULA_LIGHT = palette(
            0x036A96, 0x14710A, 0xA34D14, 0xA3144D, 0x644AC9, 0xCB3A2A, 0x846E15
    );

    /** Dracula（官方深色主题） */
    private static final Color[] DRACULA_DARK = palette(
            0x8BE9FD, 0x50FA7B, 0xFFB86C, 0xFF79C6, 0xBD93F9, 0xFF5555, 0xF1FA8C
    );

    private ColorFactory() {}

    /**
     * 按当前配置的色系生成一个随机颜色
     */
    public static Color gen() {
        String scheme = Config.getInstance().state.COLOR_SCHEME;
        if (SCHEME_MORANDI.equals(scheme)) {
            return genMorandi();
        }
        if (SCHEME_GRAYSCALE.equals(scheme)) {
            return genGrayscale();
        }
        if (SCHEME_CHINESE.equals(scheme)) {
            return pick(CHINESE_LIGHT, CHINESE_DARK);
        }
        if (SCHEME_NORD.equals(scheme)) {
            return pick(NORD_LIGHT, NORD_DARK);
        }
        if (SCHEME_CATPPUCCIN.equals(scheme)) {
            return pick(CATPPUCCIN_LIGHT, CATPPUCCIN_DARK);
        }
        if (SCHEME_DRACULA.equals(scheme)) {
            return pick(DRACULA_LIGHT, DRACULA_DARK);
        }
        return genMacaron();
    }

    /** 马卡龙：高明度、粉嫩柔和 */
    private static Color genMacaron() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        float h = r.nextFloat();
        float s = 0.36f + r.nextFloat() * 0.20f;
        float b = JBColor.isBright()
                ? 0.76f + r.nextFloat() * 0.16f
                : 0.84f + r.nextFloat() * 0.14f;
        return Color.getHSBColor(h, s, b);
    }

    /** 莫兰迪：低饱和度、柔和灰调 */
    private static Color genMorandi() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        float h = r.nextFloat();
        float s = 0.18f + r.nextFloat() * 0.16f;
        float b = JBColor.isBright()
                ? 0.56f + r.nextFloat() * 0.18f
                : 0.62f + r.nextFloat() * 0.18f;
        return Color.getHSBColor(h, s, b);
    }

    /** 黑白灰：不同灰度的无彩色，避开与当前背景融为一体的极端亮度 */
    private static Color genGrayscale() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        float b = JBColor.isBright()
                ? 0.12f + r.nextFloat() * 0.52f
                : 0.36f + r.nextFloat() * 0.56f;
        return Color.getHSBColor(0f, 0f, b);
    }

    private static Color pick(Color[] light, Color[] dark) {
        Color[] list = JBColor.isBright() ? light : dark;
        return list[ThreadLocalRandom.current().nextInt(list.length)];
    }

    private static Color[] palette(int... rgb) {
        Color[] result = new Color[rgb.length];
        for (int i = 0; i < rgb.length; i++) {
            result[i] = new Color(rgb[i]);
        }
        return result;
    }
}
