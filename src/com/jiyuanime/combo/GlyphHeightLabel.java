package com.jiyuanime.combo;

import javax.swing.*;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;

/**
 * 高度按数字实际墨迹计算的文字标签。
 * 像素字体的默认行高远大于字形本身（64 号时行高 96 像素，数字只有 50 像素），
 * 直接用 JLabel 会在上下留出大片空白，所以这里按数字的墨迹高度定高，并把文字对齐到墨迹顶部。
 */
public class GlyphHeightLabel extends JLabel {

    private static final String SAMPLE = "0123456789";
    /** 墨迹上下各留的空白，避免字形顶端贴着标签边缘 */
    private static final int PAD = 2;

    private Font measuredFont;
    private String measuredText;
    /** 墨迹顶部到基线的距离（基线以上的高度） */
    private double inkAscent;
    /** 墨迹的总高度 */
    private double inkHeight;

    public GlyphHeightLabel(String text) {
        super(text);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        measure();
        size.height = (int) Math.ceil(inkHeight) + PAD * 2;
        return size;
    }

    @Override
    protected void paintComponent(Graphics g) {
        measure();
        FontMetrics fm = getFontMetrics(getFont());
        // JLabel 默认把整行（上升 + 下降）居中，这里算出它的基线位置，再平移到墨迹顶部对齐
        int centeredBaseline = (getHeight() - (fm.getAscent() + fm.getDescent())) / 2 + fm.getAscent();
        int shift = PAD + (int) Math.round(inkAscent) - centeredBaseline;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(0, shift);
        super.paintComponent(g2);
        g2.dispose();
    }

    private void measure() {
        Font font = getFont();
        String text = getText();
        if (font == null || (font == measuredFont && java.util.Objects.equals(text, measuredText))) {
            return;
        }
        String sample = (text == null || text.isEmpty()) ? SAMPLE : SAMPLE + text;
        FontRenderContext frc = getFontMetrics(font).getFontRenderContext();
        GlyphVector glyphs = font.createGlyphVector(frc, sample);
        Rectangle2D ink = glyphs.getVisualBounds();
        inkAscent = -ink.getY();
        inkHeight = ink.getHeight();
        measuredFont = font;
        measuredText = text;
    }
}
