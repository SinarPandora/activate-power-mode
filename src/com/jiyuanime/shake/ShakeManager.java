package com.jiyuanime.shake;

import javax.swing.*;

/**
 * 震动控制器。在界面线程把编辑器挪开一点，75ms 后由 Swing 计时器挪回原位
 * <p>
 * Created by KADO on 15/12/15.
 */
public class ShakeManager {
    private static final int SHAKE_MIN = 1;
    private static final int SHAKE_MAX = 3;
    private static final int SHAKE_DURATION_MS = 75;

    private static ShakeManager mShakeManager;

    private boolean isShaking = false;
    private boolean isEnable = false;
    private JComponent mNowEditorJComponent;
    /** 当前被挪开的编辑器，可能在复原前就切换了编辑器，所以单独记下 */
    private JComponent mShakenComponent;

    private final Timer mRestoreTimer;

    public static ShakeManager getInstance() {
        if (mShakeManager == null) {
            mShakeManager = new ShakeManager();
        }
        return mShakeManager;
    }

    private ShakeManager() {
        mRestoreTimer = new Timer(SHAKE_DURATION_MS, e -> restore());
        mRestoreTimer.setRepeats(false);
    }

    public void init(JComponent jComponent) {
        this.mNowEditorJComponent = jComponent;
        isEnable = true;
    }

    public void reset(JComponent jComponent) {
        clear();
        init(jComponent);
    }

    public void clear() {
        if (mRestoreTimer.isRunning()) {
            mRestoreTimer.stop();
            restore();
        }
        isEnable = false;
        mNowEditorJComponent = null;
    }

    public void destroy() {
        clear();
    }

    public void shake() {
        if (!isEnable || mNowEditorJComponent == null) {
            return;
        }
        isShaking = true;
        int x = shakeIntensity(SHAKE_MIN, SHAKE_MAX);
        int y = shakeIntensity(SHAKE_MIN, SHAKE_MAX);
        JComponent target = mNowEditorJComponent;
        SwingUtilities.invokeLater(() -> {
            mShakenComponent = target;
            target.setLocation(x, y);
            mRestoreTimer.restart();
        });
    }

    private void restore() {
        if (mShakenComponent != null) {
            mShakenComponent.setLocation(0, 0);
            mShakenComponent = null;
        }
        isShaking = false;
    }

    private int shakeIntensity(int min, int max) {
        int direction = Math.random() > 0.5 ? -1 : 1;
        return ((int) Math.round(Math.random() * (max - min) + min)) * direction;
    }

    public boolean isShaking() {
        return isShaking;
    }

    public JComponent getNowEditorJComponent() {
        return mNowEditorJComponent;
    }

    public boolean isEnable() {
        return isEnable;
    }
}
