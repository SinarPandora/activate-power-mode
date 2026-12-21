package com.jiyuanime;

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
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Timer;
import java.util.*;

/**
 * 效果管理器
 * Created by KADO on 2017/1/11.
 */
public class ActivatePowerModeManage {

    private static ActivatePowerModeManage sActivatePowerModeManage;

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
                mExclamationPanel.setFont(mComboLabel.getFont().deriveFont(Font.BOLD, 16f));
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
        panel.setLayout(new BorderLayout());

        return panel;
    }

    private JLabel initComboLabel() {
        JLabel comboLabel = new JLabel("0");
        comboLabel.setHorizontalAlignment(SwingConstants.CENTER);
        comboLabel.setBackground(new JBColor(new Color(0x00FFFFFF, true), new Color(0x00FFFFFF, true)));
        comboLabel.setForeground(ComboColors.colorFor(0));

        try {
            Font font = initFile().deriveFont(Font.BOLD, 64f);
            comboLabel.setFont(font);
        } catch (FontFormatException | IOException e) {
            e.printStackTrace();
            comboLabel.setFont(new Font("Default", Font.BOLD, 64));
        }

        return comboLabel;
    }

    private Font initFile() throws IOException, FontFormatException {
        InputStream fontInputStream;

        if (Objects.isNull(state.FONT_FILE_LOCATION)) {
            fontInputStream = getClass().getResourceAsStream("/font/PressStart2P-Regular.ttf");
        } else {
            File fontFile = new File(state.FONT_FILE_LOCATION);
            if (fontFile.exists()) {
                fontInputStream = new FileInputStream(fontFile);
            } else {
                throw new IOException("Cannot load font file: " + state.FONT_FILE_LOCATION);
            }
        }

        return Font.createFont(Font.TRUETYPE_FONT, fontInputStream);
    }

    private JLabel initMaxComboLabel() {
        JLabel comboLabel = new JLabel(maxComboText());
        comboLabel.setHorizontalAlignment(SwingConstants.CENTER);
        comboLabel.setBackground(new JBColor(new Color(0x00FFFFFF, true), new Color(0x00FFFFFF, true)));
        comboLabel.setForeground(ComboColors.colorFor(0));

        try {
            Font font = initFile();
            font = font.deriveFont(Font.BOLD, 24f);
            comboLabel.setFont(font);
        } catch (FontFormatException | IOException e) {
            e.printStackTrace();
            comboLabel.setFont(new Font("Default", Font.BOLD, 24));
        }

        return comboLabel;
    }

    private String maxComboText() {
        return ActivatePowerModeBundle.message("combo.max", String.valueOf(Config.getInstance().state.MAX_CLICK_COMBO));
    }

    private JProgressBar initClickTimeStampProgressBar() {
        JProgressBar clickTimeStampProgressBar = new JProgressBar() {
            @Override
            protected void paintComponent(Graphics g) {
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
        clickTimeStampProgressBar.setPreferredSize(new Dimension(0, 8));
        clickTimeStampProgressBar.setVisible(false);

        return clickTimeStampProgressBar;
    }

    private void addComboLabel(JComponent parentComponent) {
        if (parentComponent == null || mComboPanel == null || mMaxComboLabel == null || mComboLabel == null)
            return;

        mMaxComboLabel.setText(maxComboText());

        mComboPanel.removeAll();
        mComboPanel.add(mMaxComboLabel, BorderLayout.NORTH);
        mComboPanel.add(mComboLabel, BorderLayout.CENTER);
        mComboPanel.add(mClickTimeStampProgressBar, BorderLayout.SOUTH);

        // 计算可见区域右上角位置（随滚动保持固定）
        Dimension size = mComboPanel.getPreferredSize();
        int inset = 32; // 距离边缘距离
        Rectangle visibleRect = parentComponent.getVisibleRect();
        int px = visibleRect.x + visibleRect.width - size.width - inset;
        int py = visibleRect.y + inset;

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

        parentComponent.revalidate();
        parentComponent.repaint();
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

        if (combo > 0 && combo % EXCLAMATION_STEP == 0 && mExclamationPanel != null) {
            mExclamationPanel.spawn(color);
        }
        if (mClickTimeStampProgressBar != null) {
            mClickTimeStampProgressBar.repaint();
        }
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
                        mClickTimeStampProgressBar.setVisible(true);
                    }
                });
            } else {
                cancelClickTimeStamp();
                setClickCombo(0);

                SwingUtilities.invokeLater(() -> {
                    if (mClickTimeStampProgressBar != null) {
                        mClickTimeStampProgressBar.setValue(0);
                        mClickTimeStampProgressBar.setVisible(false);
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
