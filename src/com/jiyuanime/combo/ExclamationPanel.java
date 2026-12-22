package com.jiyuanime.combo;

import com.jiyuanime.config.Config;
import com.jiyuanime.utils.FontUtil;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 连击弹出文字：连击每满一个阈值，在计数器下方随机位置冒出一句感叹词，
 * 向下飘落并逐渐变淡。面板不拦截鼠标事件，点击和输入都会穿透到编辑器。
 */
public class ExclamationPanel extends JComponent {

    private static final int TICK_MS = 16;
    private static final long LIFE_MS = 1400;
    private static final float FALL_PX_PER_TICK = 1.6f;
    private static final int MAX_ITEMS = 6;
    private static final int SHADOW_ALPHA = 120;

    private final List<Item> items = new ArrayList<>();
    private final Random random = new Random();
    private final Timer timer = new Timer(TICK_MS, e -> tick());

    public ExclamationPanel() {
        setOpaque(false);
    }

    /**
     * 返回 false，让鼠标事件直接穿透到下面的编辑器
     */
    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    /**
     * 弹出一句感叹词
     *
     * @param color 当前连击对应的颜色
     */
    public void spawn(Color color) {
        List<String> words = Config.getInstance().state.EXCLAMATION_WORDS;
        if (words == null || words.isEmpty()) {
            return;
        }
        if (items.size() >= MAX_ITEMS) {
            items.remove(0);
        }

        Item item = new Item();
        item.text = words.get(random.nextInt(words.size()));
        item.font = FontUtil.withFallback(getFont(), item.text);
        FontMetrics metrics = getFontMetrics(item.font);
        item.color = color;
        item.bornAt = System.currentTimeMillis();
        item.y = metrics.getAscent();
        int maxX = Math.max(0, getWidth() - metrics.stringWidth(item.text));
        item.x = random.nextInt(maxX + 1);
        items.add(item);

        if (!timer.isRunning()) {
            timer.start();
        }
        repaint();
    }

    /**
     * 停止动画并清空文字
     */
    public void dispose() {
        timer.stop();
        items.clear();
    }

    private void tick() {
        long now = System.currentTimeMillis();
        items.removeIf(item -> now - item.bornAt >= LIFE_MS);
        for (Item item : items) {
            item.y += FALL_PX_PER_TICK;
        }
        if (items.isEmpty()) {
            timer.stop();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (items.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            long now = System.currentTimeMillis();
            for (Item item : items) {
                g2.setFont(item.font);
                float life = Math.min(1f, (now - item.bornAt) / (float) LIFE_MS);
                int alpha = Math.round(255 * (1 - life));

                // 文字阴影，深浅主题下都能看清
                g2.setColor(new Color(0, 0, 0, Math.round(SHADOW_ALPHA * (1 - life))));
                g2.drawString(item.text, item.x + 2, item.y + 2);

                Color c = item.color;
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha));
                g2.drawString(item.text, item.x, item.y);
            }
        } finally {
            g2.dispose();
        }
    }

    private static final class Item {
        String text;
        Font font;
        Color color;
        float x;
        float y;
        long bornAt;
    }
}
