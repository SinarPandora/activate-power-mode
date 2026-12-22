package com.jiyuanime.particle;

import com.jiyuanime.config.Config;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.geom.Ellipse2D;

/**
 * 粒子容器。作为编辑器的 Border 直接在编辑器上绘制粒子。
 * <p>
 * 动画全部在界面线程执行：有粒子时每 10ms 推进一帧，只重绘粒子覆盖的区域；粒子全部消失后停止计时器。
 * <p>
 * Created by KADO on 15/12/15.
 */
public class ParticlePanel implements Border {
    private static final int FRAME_MS = 10;
    private static final int MAX_PARTICLE_COUNT = 100;
    /** 编辑器每次排版、重画都会问一次边距，所以只创建一个，反复返回 */
    private static final Insets NO_BORDER_INSETS = new Insets(0, 0, 0, 0);

    private static ParticlePanel mParticlePanel;

    /** 固定长度的粒子池，循环复用 */
    private final ParticleView[] mParticles = new ParticleView[MAX_PARTICLE_COUNT];
    private int mNextParticle = 0;

    private final Timer mFrameTimer = new Timer(FRAME_MS, e -> tick());
    private final Ellipse2D.Float mShape = new Ellipse2D.Float();

    /** 上一帧粒子覆盖的区域，下一帧要连同它一起重绘，才能擦掉旧位置 */
    private final Rectangle mLastDirty = new Rectangle();

    private JComponent mNowEditorJComponent;
    private Point mCurrentCaretPosition = null;
    private boolean isEnable = false;

    private final Config.State state = Config.getInstance().state;

    public static ParticlePanel getInstance() {
        if (mParticlePanel == null) {
            mParticlePanel = new ParticlePanel();
        }
        return mParticlePanel;
    }

    private ParticlePanel() {
        for (int i = 0; i < MAX_PARTICLE_COUNT; i++) {
            mParticles[i] = new ParticleView();
        }
    }

    public void reset(JComponent jComponent) {
        clear();
        mNowEditorJComponent = jComponent;
        isEnable = true;
    }

    public void clear() {
        isEnable = false;
        mFrameTimer.stop();
        for (ParticleView particle : mParticles) {
            particle.setEnable(false);
        }
        mLastDirty.setBounds(0, 0, 0, 0);

        if (mNowEditorJComponent != null) {
            mNowEditorJComponent.setBorder(null);
            mNowEditorJComponent = null;
        }
    }

    public void destroy() {
        clear();
        mCurrentCaretPosition = null;
    }

    public void sparkAtPositionAction(Color color, int fontSize) {
        if (mCurrentCaretPosition == null || mNowEditorJComponent == null) {
            return;
        }
        Point position = mCurrentCaretPosition;
        mCurrentCaretPosition = null;

        for (int i = 0; i < state.PARTICLE_MAX_COUNT; i++) {
            mParticles[mNextParticle].init(position.x, position.y, color);
            mNextParticle = (mNextParticle + 1) % MAX_PARTICLE_COUNT;
        }

        if (!mFrameTimer.isRunning()) {
            mFrameTimer.start();
        }
    }

    private void tick() {
        Rectangle dirty = null;
        int pad = (int) Math.ceil(state.PARTICLE_SIZE) + 1;

        for (ParticleView particle : mParticles) {
            if (!particle.isEnable()) {
                continue;
            }
            particle.update();
            if (!particle.isEnable()) {
                continue;
            }
            int px = (int) particle.x;
            int py = (int) particle.y;
            if (dirty == null) {
                dirty = new Rectangle(px, py, 0, 0);
            } else {
                dirty.add(px, py);
            }
        }

        if (dirty != null) {
            dirty.grow(pad, pad);
        }

        if (mNowEditorJComponent != null) {
            Rectangle repaintArea = dirty == null ? new Rectangle(mLastDirty) : dirty.union(mLastDirty);
            if (!repaintArea.isEmpty()) {
                mNowEditorJComponent.repaint(repaintArea);
            }
        }

        if (dirty == null) {
            mLastDirty.setBounds(0, 0, 0, 0);
            mFrameTimer.stop();
        } else {
            mLastDirty.setBounds(dirty);
        }
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        if (!mFrameTimer.isRunning()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float size = state.PARTICLE_SIZE;
            for (ParticleView particle : mParticles) {
                if (!particle.isEnable()) {
                    continue;
                }
                g2.setComposite(AlphaComposite.SrcOver.derive(particle.paintAlpha()));
                g2.setColor(particle.mColor);
                mShape.setFrame(particle.x, particle.y, size, size);
                g2.fill(mShape);
            }
        } finally {
            g2.dispose();
        }
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return NO_BORDER_INSETS;
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }

    public boolean isEnable() {
        return isEnable;
    }

    public JComponent getNowEditorJComponent() {
        return mNowEditorJComponent;
    }

    public void setCurrentCaretPosition(Point currentCaretPosition) {
        mCurrentCaretPosition = currentCaretPosition;
    }
}
