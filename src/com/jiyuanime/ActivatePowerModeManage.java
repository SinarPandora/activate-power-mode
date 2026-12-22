package com.jiyuanime;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.FileEditorManagerEvent;
import com.intellij.openapi.fileEditor.FileEditorManagerListener;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.JBColor;
import com.intellij.util.messages.MessageBusConnection;
import com.jiyuanime.combo.ComboColors;
import com.jiyuanime.combo.ExclamationPanel;
import com.jiyuanime.combo.GlyphHeightLabel;
import com.jiyuanime.config.Config;
import com.jiyuanime.listener.ActivatePowerDocumentListener;
import com.jiyuanime.particle.ParticlePanel;
import com.jiyuanime.shake.ShakeManager;
import com.jiyuanime.utils.IntegerUtil;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Timer;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 效果管理器
 * Created by KADO on 2017/1/11.
 */
public class ActivatePowerModeManage {

    private static final Logger LOG = Logger.getInstance(ActivatePowerModeManage.class);
    private static final String DEFAULT_FONT_RESOURCE = "/font/fusion-pixel-8px-proportional-zh_hans.ttf";

    private static ActivatePowerModeManage sActivatePowerModeManage;
    private static Font sDefaultPixelFont;

    public static ActivatePowerModeManage getInstance() {
        if (sActivatePowerModeManage == null) {
            sActivatePowerModeManage = new ActivatePowerModeManage();
        }
        return sActivatePowerModeManage;
    }

    private Config.State state = Config.getInstance().state;

    private HashMap<Project, ActivatePowerDocumentListener> mDocListenerMap = new HashMap<>();
    private Map<String, MessageBusConnection> activeConnections = new HashMap<>();
    private Editor mCurrentEditor;

    private long mClickTimeStamp;
    private int mClickCombo;

    private JLabel mComboLabel, mMaxComboLabel;
    /** 「最高」标签当前显示的数值，用来判断是否需要更新文字 */
    private int mShownMaxCombo = -1;
    private JPanel mComboPanel;
    private JProgressBar mClickTimeStampProgressBar;
    private JComponent mComboHostComponent;
    private JViewport mComboViewport;
    private ChangeListener mViewportChangeListener;
    private ComponentListener mHostComponentListener;
    private ExclamationPanel mExclamationPanel;

    /** 每满多少连击弹出一次感叹文字 */
    private static final int EXCLAMATION_STEP = 10;

    public void init(Project project) {

        if (project != null) {
            // 监听FileEditor的状态
            MessageBusConnection connection = project.getMessageBus().connect();
            this.activeConnections.put(project.getBasePath(), connection);
            connection.subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER, new FileEditorManagerListener() {
                @Override
                public void fileOpened(@NotNull FileEditorManager source, @NotNull VirtualFile file) {
                    destroyShake();
                    destroyParticle();
                    mCurrentEditor = null;

                    initDocument(source.getProject(), FileDocumentManager.getInstance().getDocument(file));
                }

                @Override
                public void fileClosed(@NotNull FileEditorManager source, @NotNull VirtualFile file) {
                    ActivatePowerDocumentListener activatePowerDocumentListener = mDocListenerMap.get(source.getProject());
                    if (activatePowerDocumentListener != null)
                        activatePowerDocumentListener.clean(FileDocumentManager.getInstance().getDocument(file), true);
                }

                @Override
                public void selectionChanged(@NotNull FileEditorManagerEvent event) {
                    if (state.IS_ENABLE) {
                        destroyShake();
                        destroyParticle();
                        mCurrentEditor = null;

                        FileEditorManager fileEditorManager = event.getManager();
                        VirtualFile virtualFile = event.getNewFile();
                        if (virtualFile != null)
                            initDocument(fileEditorManager.getProject(), FileDocumentManager.getInstance().getDocument(virtualFile));
                    }
                }
            });

            FileEditorManager fileEditorManager = FileEditorManager.getInstance(project);

            if (fileEditorManager != null) {
                Editor editor = fileEditorManager.getSelectedTextEditor();
                if (editor != null) {
                    destroyShake();
                    destroyParticle();
                    mCurrentEditor = null;

                    initDocument(project, editor.getDocument());
                }
            }

        } else
            System.out.println("ActivatePowerEnableAction " + "初始化数据失败");

    }

    private void initEditor(Editor editor) {
        if (editor != null) {
            initShake(editor.getComponent());
            initParticle(editor.getContentComponent());
        }
    }

    private void initDocument(Project project, Document document) {
        if (project != null && document != null) {
            ActivatePowerDocumentListener activatePowerDocumentListener = mDocListenerMap.get(project);
            if (activatePowerDocumentListener == null) {
                activatePowerDocumentListener = new ActivatePowerDocumentListener(project);
                mDocListenerMap.put(project, activatePowerDocumentListener);
            }
            activatePowerDocumentListener.addDocument(document);

            initComboView(project);
        }
    }

    public void initComboView(Project project) {
        if (project != null && state.IS_COMBO) {
            if (mMaxComboLabel == null)
                mMaxComboLabel = initMaxComboLabel();
            if (mComboLabel == null)
                mComboLabel = initComboLabel();
            if (mComboPanel == null)
                mComboPanel = initComboPanel();
            if (mClickTimeStampProgressBar == null)
                mClickTimeStampProgressBar = initClickTimeStampProgressBar();
            if (mExclamationPanel == null) {
                mExclamationPanel = new ExclamationPanel();
                mExclamationPanel.setFont(comboFont(16f, 16f));
            }

            Editor selectedTextEditor = FileEditorManager.getInstance(project).getSelectedTextEditor();
            if (selectedTextEditor != null) {
                JComponent editorComponent = selectedTextEditor.getContentComponent();
                detachComboListeners();

                mComboHostComponent = editorComponent;
                mHostComponentListener = new ComponentAdapter() {
                    @Override
                    public void componentResized(ComponentEvent e) {
                        addComboLabel(editorComponent);
                    }
                };
                editorComponent.addComponentListener(mHostComponentListener);

                if (editorComponent.getParent() instanceof JViewport viewport) {
                    mComboViewport = viewport;
                    mViewportChangeListener = e -> addComboLabel(editorComponent);
                    viewport.addChangeListener(mViewportChangeListener);
                }

                addComboLabel(editorComponent);
            }

            ActivatePowerDocumentListener activatePowerDocumentListener = mDocListenerMap.get(project);
            if (activatePowerDocumentListener != null) {
                activatePowerDocumentListener.setComboLabel(mComboLabel);
            }
        }
    }

    public void destroy(Project project, boolean isRemoveProject) {
        destroyShake();
        destroyParticle();
        if (state.IS_COMBO) {
            clearComboView(project);
        }
        destroyDocumentListener(project, isRemoveProject);
        mCurrentEditor = null;
        destroyProjectMessageBus(project, isRemoveProject);
    }

    public void destroyAll() {
        for (Project project : mDocListenerMap.keySet()) {
            destroy(project, false);
        }
        mDocListenerMap.clear();
    }

    private void initShake(JComponent jComponent) {
        // Config.State state = Config.getInstance().state;
        if (state.IS_SHAKE && ShakeManager.getInstance().getNowEditorJComponent() != jComponent) {
            ShakeManager.getInstance().reset(jComponent);
        }
    }

    private void initParticle(JComponent jContentComponent) {
        // Config.State state = Config.getInstance().state;
        if (state.IS_SPARK && ParticlePanel.getInstance().getNowEditorJComponent() != jContentComponent) {
            ParticlePanel.getInstance().reset(jContentComponent);
            jContentComponent.setBorder(ParticlePanel.getInstance());
        }
    }

    private JPanel initComboPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(null);
        panel.setOpaque(false);
        panel.setLayout(new BorderLayout(0, scaledPx(8)));

        return panel;
    }

    private JLabel initComboLabel() {
        JLabel comboLabel = new GlyphHeightLabel("0");
        comboLabel.setHorizontalAlignment(SwingConstants.CENTER);
        comboLabel.setBackground(new JBColor(new Color(0x00FFFFFF, true), new Color(0x00FFFFFF, true)));
        comboLabel.setForeground(ComboColors.colorFor(0));

        comboLabel.setFont(comboFont(64f, 64f));

        return comboLabel;
    }

    private int scaledPx(int basePx) {
        return Math.max(4, Math.round(basePx * (state.COMBO_SCALE_PERCENT / 100f)));
    }

    private float scaledFontSize(float baseSize, boolean snapToPixelGrid) {
        float scaled = baseSize * (state.COMBO_SCALE_PERCENT / 100f);
        if (snapToPixelGrid) {
            return Math.max(8f, Math.round(scaled / 8f) * 8f);
        }
        return Math.max(8f, scaled);
    }

    /**
     * 默认像素字体按 8px 网格绘制，字号必须是 8 的整数倍且不能加粗，否则像素边缘会发虚；
     * 用户自选字体沿用原来的加粗字号
     */
    private Font comboFont(float defaultFontSize, float customFontSize) {
        if (state.FONT_FAMILY != null) {
            return new Font(state.FONT_FAMILY, Font.BOLD, Math.round(scaledFontSize(customFontSize, false)));
        }
        if (Objects.isNull(state.FONT_FILE_LOCATION)) {
            return defaultPixelFont().deriveFont(Font.PLAIN, scaledFontSize(defaultFontSize, true));
        }
        try (InputStream in = new FileInputStream(state.FONT_FILE_LOCATION)) {
            return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(Font.BOLD, scaledFontSize(customFontSize, false));
        } catch (FontFormatException | IOException e) {
            LOG.warn("Cannot load font file: " + state.FONT_FILE_LOCATION, e);
            return new Font(Font.DIALOG, Font.BOLD, Math.round(scaledFontSize(customFontSize, false)));
        }
    }

    private static synchronized Font defaultPixelFont() {
        if (sDefaultPixelFont == null) {
            try (InputStream in = ActivatePowerModeManage.class.getResourceAsStream(DEFAULT_FONT_RESOURCE)) {
                sDefaultPixelFont = Font.createFont(Font.TRUETYPE_FONT, Objects.requireNonNull(in));
            } catch (FontFormatException | IOException | NullPointerException e) {
                LOG.warn("Cannot load bundled font " + DEFAULT_FONT_RESOURCE, e);
                sDefaultPixelFont = new Font(Font.DIALOG, Font.PLAIN, 10);
            }
        }
        return sDefaultPixelFont;
    }

    private JLabel initMaxComboLabel() {
        mShownMaxCombo = Config.getInstance().state.MAX_CLICK_COMBO;
        JLabel comboLabel = new GlyphHeightLabel(maxComboText());
        comboLabel.setHorizontalAlignment(SwingConstants.CENTER);
        comboLabel.setBackground(new JBColor(new Color(0x00FFFFFF, true), new Color(0x00FFFFFF, true)));
        comboLabel.setForeground(ComboColors.colorFor(0));

        comboLabel.setFont(comboFont(24f, 24f));

        return comboLabel;
    }

    private String maxComboText() {
        String value = String.valueOf(Config.getInstance().state.MAX_CLICK_COMBO);
        String lang = Config.getInstance().state.COMBO_LANGUAGE;
        if ("en".equals(lang)) {
            return "Max " + value;
        }
        if ("zh".equals(lang)) {
            return "\u6700\u9ad8 " + value;
        }
        return ActivatePowerModeBundle.message("combo.max", value);
    }

    /**
     * 语言设置变化后调用：强制刷新「最高」标签文字并重新计算计数器位置
     */
    public void refreshMaxComboLabel() {
        mShownMaxCombo = -1;
        if (mCurrentEditor != null) {
            addComboLabel(mCurrentEditor.getContentComponent());
        }
    }

    private JProgressBar initClickTimeStampProgressBar() {
        JProgressBar clickTimeStampProgressBar = new JProgressBar() {
            @Override
            protected void paintComponent(Graphics g) {
                if (getValue() <= 0) return;
                int w = getWidth();
                int h = getHeight();
                if (w <= 0 || h <= 0) return;

                // 颜色跟随当前连击阶梯，轨道用同色半透明
                Color barColor = ComboColors.colorFor(getClickCombo());
                Color trackColor = new Color(barColor.getRed(), barColor.getGreen(), barColor.getBlue(), 0x33);

                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    // 像素风直角轨道背景
                    g2.setColor(trackColor);
                    g2.fillRect(0, 0, w, h);

                    // 像素风直角进度填充（与文字同色）
                    int range = getMaximum() - getMinimum();
                    if (range > 0) {
                        int fillW = (int) Math.round((double) (getValue() - getMinimum()) / range * w);
                        if (fillW > 0) {
                            g2.setColor(barColor);
                            g2.fillRect(0, 0, fillW, h);
                        }
                    }

                    // 像素风细边框
                    g2.setColor(barColor);
                    g2.drawRect(0, 0, w - 1, h - 1);
                } finally {
                    g2.dispose();
                }
            }
        };
        clickTimeStampProgressBar.setOpaque(false);
        clickTimeStampProgressBar.setBorderPainted(false);
        clickTimeStampProgressBar.setPreferredSize(new Dimension(0, scaledPx(8)));
        clickTimeStampProgressBar.setValue(0);

        return clickTimeStampProgressBar;
    }

    private void addComboLabel(JComponent parentComponent) {
        if (parentComponent == null || mComboPanel == null || mMaxComboLabel == null || mComboLabel == null)
            return;

        // 「最高」只在最高连击变化时才更新文字，滚动时不重复生成
        int maxCombo = Config.getInstance().state.MAX_CLICK_COMBO;
        if (maxCombo != mShownMaxCombo) {
            mMaxComboLabel.setText(maxComboText());
            mShownMaxCombo = maxCombo;
        }

        // 子组件只装一次，滚动时只挪位置
        if (mMaxComboLabel.getParent() != mComboPanel || mComboLabel.getParent() != mComboPanel
                || mClickTimeStampProgressBar.getParent() != mComboPanel) {
            mComboPanel.removeAll();
            mComboPanel.add(mMaxComboLabel, BorderLayout.NORTH);
            mComboPanel.add(mComboLabel, BorderLayout.CENTER);
            mComboPanel.add(mClickTimeStampProgressBar, BorderLayout.SOUTH);
        }
        Rectangle oldComboBounds = mComboPanel.getBounds();
        Rectangle oldExclamationBounds = mExclamationPanel != null ? mExclamationPanel.getBounds() : null;

        // 计算可见区域右上角位置（随滚动保持固定，按用户配置的右边距和上边距偏移）
        Dimension size = mComboPanel.getPreferredSize();
        Rectangle visibleRect = parentComponent.getVisibleRect();
        int px = visibleRect.x + visibleRect.width - size.width - state.COMBO_MARGIN_RIGHT;
        int py = visibleRect.y + state.COMBO_MARGIN_TOP;

        mComboPanel.setBounds(px, py, size.width, size.height);

        // 使用绝对定位以支持 setBounds
        if (parentComponent.getLayout() != null) {
            parentComponent.setLayout(null);
        }

        if (mComboPanel.getParent() != parentComponent) {
            if (mComboPanel.getParent() != null) {
                mComboPanel.getParent().remove(mComboPanel);
            }
            parentComponent.add(mComboPanel);
        }

        // 弹出文字区域：紧贴计数器下方，与计数器同宽并略宽一些，飘落到可见区域底部
        if (mExclamationPanel != null) {
            if (mExclamationPanel.getParent() != parentComponent) {
                if (mExclamationPanel.getParent() != null) {
                    mExclamationPanel.getParent().remove(mExclamationPanel);
                }
                parentComponent.add(mExclamationPanel);
            }
            int exclamationX = px - 60;
            int exclamationY = py + size.height;
            int bottom = visibleRect.y + visibleRect.height;
            mExclamationPanel.setBounds(exclamationX, exclamationY, size.width + 120, Math.max(0, bottom - exclamationY));
        }

        mComboPanel.validate();
        // 只重绘计数器和弹出文字的新旧位置，不重绘整个编辑器
        parentComponent.repaint(oldComboBounds);
        parentComponent.repaint(mComboPanel.getBounds());
        if (mExclamationPanel != null) {
            if (oldExclamationBounds != null) {
                parentComponent.repaint(oldExclamationBounds);
            }
            parentComponent.repaint(mExclamationPanel.getBounds());
        }
    }

    private void detachComboListeners() {
        if (mComboViewport != null && mViewportChangeListener != null) {
            mComboViewport.removeChangeListener(mViewportChangeListener);
        }
        if (mComboHostComponent != null && mHostComponentListener != null) {
            mComboHostComponent.removeComponentListener(mHostComponentListener);
        }
        mComboViewport = null;
        mViewportChangeListener = null;
        mComboHostComponent = null;
        mHostComponentListener = null;
    }


    /**
     * 连击数变化后调用：刷新数字、颜色，并在满阈值时弹出感叹文字
     */
    public void updateComboView() {
        renderCombo(getClickCombo());
    }

    private void renderCombo(int combo) {
        if (mComboLabel == null) {
            return;
        }
        mComboLabel.setText(String.valueOf(combo));

        Color color = ComboColors.colorFor(combo);
        mComboLabel.setForeground(color);
        if (mMaxComboLabel != null) {
            mMaxComboLabel.setForeground(color);
        }

        if (shouldSpawnExclamation(combo) && mExclamationPanel != null) {
            mExclamationPanel.spawn(color);
        }
        if (mClickTimeStampProgressBar != null) {
            mClickTimeStampProgressBar.repaint();
        }
    }

    private boolean shouldSpawnExclamation(int combo) {
        if (combo <= 0) {
            return false;
        }
        if (combo % EXCLAMATION_STEP == 0) {
            return true;
        }
        if (!state.IS_EXCLAMATION_AGGRESSIVE) {
            return false;
        }
        // 激进模式：连击数越高概率越高，最高封顶 65% 避免刷屏遮挡代码
        double probability = Math.min(0.65, combo / 200.0);
        return ThreadLocalRandom.current().nextDouble() < probability;
    }

    private void destroyExclamationPanel() {
        if (mExclamationPanel != null) {
            mExclamationPanel.dispose();
            if (mExclamationPanel.getParent() != null) {
                mExclamationPanel.getParent().remove(mExclamationPanel);
            }
            mExclamationPanel = null;
        }
    }

    public void updateComboLabelPosition(Project project) {
        Editor selectedTextEditor = FileEditorManager.getInstance(project).getSelectedTextEditor();
        if (selectedTextEditor != null) {
            JComponent contentJComponent = selectedTextEditor.getContentComponent();
            addComboLabel(contentJComponent);
        }
    }

    public void clearComboView(Project project) {
        detachComboListeners();

        Editor selectedTextEditor = FileEditorManager.getInstance(project).getSelectedTextEditor();
        if (selectedTextEditor != null) {
            JComponent contentJComponent = selectedTextEditor.getContentComponent();
            //noinspection ConstantConditions
            if (Objects.nonNull(contentJComponent) && Objects.nonNull(mComboPanel)) {
                contentJComponent.remove(mComboPanel);
            }
        }

        destroyExclamationPanel();

        mComboLabel = null;
        mMaxComboLabel = null;
        mComboPanel = null;
        mClickTimeStampProgressBar = null;

        for (Project p : mDocListenerMap.keySet()) {
            ActivatePowerDocumentListener activatePowerDocumentListener = mDocListenerMap.get(p);
            if (activatePowerDocumentListener != null) {
                activatePowerDocumentListener.setComboLabel(null);
            }
        }
    }

    private Timer mClickTimeStampTimer;
    private ClickTimeStampTimerTask mClickTimeStampTimerTask;

    private void updateClickTimeStamp() {
        if (mClickTimeStampTimer == null)
            mClickTimeStampTimer = new Timer();
        if (mClickTimeStampTimerTask == null)
            mClickTimeStampTimerTask = new ClickTimeStampTimerTask();
        mClickTimeStampTimer.schedule(mClickTimeStampTimerTask, 0, ClickTimeStampTimerTask.CLICK_TIME_INTERVAL);
    }

    private void cancelClickTimeStamp() {
        if (mClickTimeStampTimer != null) {
            mClickTimeStampTimer.cancel();
            mClickTimeStampTimer.purge();
        }
        mClickTimeStampTimerTask = null;
        mClickTimeStampTimer = null;
    }

    /**
     * 震动 / 粒子开关变化后调用：清掉当前效果，下次输入时按新开关重新初始化
     */
    public void refreshEffects() {
        destroyShake();
        destroyParticle();
        mCurrentEditor = null;
    }

    public void resetEditor(Editor editor) {
        if (mCurrentEditor != editor) {
            mCurrentEditor = editor;
            initEditor(mCurrentEditor);
        }
    }

    private void destroyDocumentListener(Project project, boolean isRemoveProject) {
        ActivatePowerDocumentListener activatePowerDocumentListener = mDocListenerMap.get(project);
        if (activatePowerDocumentListener != null) {
            activatePowerDocumentListener.destroy();
            if (isRemoveProject)
                mDocListenerMap.remove(project);
        }
    }

    private void destroyShake() {
        ShakeManager.getInstance().destroy();
    }

    private void destroyParticle() {
        ParticlePanel.getInstance().destroy();
    }

    private void destroyProjectMessageBus(Project project, boolean isRemoveProject) {
        if (project != null && !project.isDisposed()) {
            Optional.ofNullable(this.activeConnections.remove(project.getBasePath()))
                    .ifPresent(MessageBusConnection::disconnect);
        }
        if (isRemoveProject)
            mDocListenerMap.remove(project);
    }

    public long getClickTimeStamp() {
        return mClickTimeStamp;
    }

    public void setClickTimeStamp(long clickTimeStamp) {
        mClickTimeStamp = clickTimeStamp;
        cancelClickTimeStamp();
        updateClickTimeStamp();
    }

    public int getClickCombo() {
        return mClickCombo;
    }

    public void setClickCombo(int clickCombo) {
        mClickCombo = clickCombo;
    }

    class ClickTimeStampTimerTask extends TimerTask {

        private static final int CLICK_TIME_INTERVAL = 100;

        private long mClickTimeStampInterval;

        ClickTimeStampTimerTask() {
            mClickTimeStampInterval = Config.getInstance().state.CLICK_TIME_INTERVAL;
        }

        @Override
        public void run() {
            if (mClickTimeStampInterval > 0) {
                mClickTimeStampInterval -= CLICK_TIME_INTERVAL;

                int value = (int) ((float) mClickTimeStampInterval / (float) Config.getInstance().state.CLICK_TIME_INTERVAL * 100);
                SwingUtilities.invokeLater(() -> {
                    if (mClickTimeStampProgressBar != null) {
                        mClickTimeStampProgressBar.setValue(value);
                        mClickTimeStampProgressBar.repaint();
                    }
                });
            } else {
                cancelClickTimeStamp();
                setClickCombo(0);

                SwingUtilities.invokeLater(() -> {
                    if (mClickTimeStampProgressBar != null) {
                        mClickTimeStampProgressBar.setValue(0);
                        mClickTimeStampProgressBar.repaint();
                    }

                    if (mComboLabel != null) {
                        renderCombo(getClickCombo());
                        if (IntegerUtil.isSizeTable(getClickCombo())) {
                            if (mCurrentEditor != null) {
                                addComboLabel(mCurrentEditor.getContentComponent());
                            }
                        }
                    }
                });
            }
        }
    }
}
