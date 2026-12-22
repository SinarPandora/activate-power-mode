package com.jiyuanime.utils;

import java.awt.Font;

public final class FontUtil {

    private FontUtil() {
    }

    /**
     * 字体缺字时（如像素字体没有中文字形）换成同样式、同字号的系统字体，避免显示成方框
     */
    public static Font withFallback(Font font, String text) {
        if (font == null || text == null || font.canDisplayUpTo(text) == -1) {
            return font;
        }
        return new Font(Font.DIALOG, font.getStyle(), font.getSize());
    }
}
