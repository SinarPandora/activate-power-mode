package com.jiyuanime.particle;

import java.awt.*;

/**
 * 粒子类。坐标直接使用编辑器坐标，每帧只更新数值，不创建新对象
 * <p>
 * Created by KADO on 15/12/15.
 */
class ParticleView {
    /** 低于这个透明度就视为消失 */
    private static final float MIN_ALPHA = 0.1f;

    Color mColor;
    float mAlpha;
    float x, y;
    float vX, vY;

    private boolean isEnable = false;

    void init(float x, float y, Color color) {
        this.isEnable = true;
        this.mColor = color;
        this.mAlpha = 1.0f;
        this.x = x;
        this.y = y;

        vX = (float) (-1.0 + ((Math.round(Math.random() * 100)) / 100.0) * 2);
        vY = (float) (-3.5 + ((Math.round(Math.random() * 100)) / 100.0) * 2);
    }

    void update() {
        mAlpha *= 0.96f;
        if (mAlpha <= MIN_ALPHA) {
            isEnable = false;
            return;
        }

        vY += 0.075f;
        x += vX;
        y += vY;
    }

    /**
     * 实际绘制用的透明度：比衰减值高 0.3，让粒子在消失前一直清晰可见
     */
    float paintAlpha() {
        return Math.min(1.0f, mAlpha + 0.3f);
    }

    boolean isEnable() {
        return isEnable;
    }

    void setEnable(boolean enable) {
        isEnable = enable;
    }
}
