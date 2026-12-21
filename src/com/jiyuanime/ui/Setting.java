package com.jiyuanime.ui;

import com.intellij.openapi.fileChooser.FileChooser;
import com.intellij.openapi.fileChooser.FileChooserDescriptor;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.project.ProjectUtil;
import com.intellij.openapi.util.Comparing;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.ColorPanel;
import com.intellij.util.ui.JBUI;
import com.jiyuanime.ActivatePowerModeBundle;
import com.jiyuanime.ActivatePowerModeManage;
import com.jiyuanime.config.Config;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.Objects;

public class Setting implements Configurable {

    private ColorPanel colorChooser;
    private JPanel rootPanel;
    private JCheckBox colorAutoCheckBox;
    private JSlider particleSizeSlider;
    private JSlider particleMaxCountSlider;
    private JLabel maxCountValue;
    private JLabel sizeValue;
    private JTextField comboFont;
    private JButton setDefaultButton;
    private JButton chooseFontButton;
    private JTextField activateBorder;

    private Config.State state = Config.getInstance().state;

    ActivatePowerModeManage manager = ActivatePowerModeManage.getInstance();

    @Nls
    @Override
    public String getDisplayName() {
        return ActivatePowerModeBundle.message("settings.displayName");
    }

    @Nullable
    @Override
    public JComponent createComponent() {
        initComponents();
        initListener();
        initSetting();
        return this.rootPanel;
    }

    private void initComponents() {
        rootPanel = new JPanel(new BorderLayout());
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = JBUI.insets(4);
        c.anchor = GridBagConstraints.WEST;

        // Row 0: Particle max count
        particleMaxCountSlider = new JSlider(1, 30, 5);
        particleMaxCountSlider.setPaintLabels(true);
        maxCountValue = new JLabel("0");
        c.gridx = 0; c.gridy = 0; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.particleMaxCount")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(particleMaxCountSlider, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(maxCountValue, c);

        // Row 1: Particle color
        colorChooser = new ColorPanel();
        colorAutoCheckBox = new JCheckBox(message("settings.particleColor.auto"));
        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.particleColor")), c);
        c.gridx = 1;
        formPanel.add(colorChooser, c);
        c.gridx = 2;
        formPanel.add(colorAutoCheckBox, c);

        // Row 2: Particle size
        particleSizeSlider = new JSlider(1, 20, 6);
        particleSizeSlider.setPaintLabels(true);
        sizeValue = new JLabel("0");
        c.gridx = 0; c.gridy = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.particleSize")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(particleSizeSlider, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(sizeValue, c);

        // Row 3: Combo font
        comboFont = new JTextField(15);
        chooseFontButton = new JButton(message("settings.comboFont.fromFile"));
        setDefaultButton = new JButton(message("settings.comboFont.reset"));
        c.gridx = 0; c.gridy = 3; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.comboFont")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(comboFont, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(chooseFontButton, c);
        c.gridx = 3;
        formPanel.add(setDefaultButton, c);

        // Row 4: Effect trigger border
        activateBorder = new JTextField(15);
        c.gridx = 0; c.gridy = 4; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.triggerBorder")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(activateBorder, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.triggerBorder.unit")), c);

        rootPanel.add(formPanel, BorderLayout.NORTH);
    }

    @Override
    public boolean isModified() {
        try {
            return !Comparing.equal(state.PARTICLE_MAX_COUNT, particleMaxCountSlider.getValue()) ||
                    !Comparing.equal(state.PARTICLE_SIZE, particleSizeSlider.getValue()) ||
                    !Comparing.strEqual(String.valueOf(state.OPEN_FUNCTION_BORDER), activateBorder.getText()) ||
                    !Comparing.strEqual(state.FONT_FILE_LOCATION == null? Config.DEFAULT: state.FONT_FILE_LOCATION, comboFont.getText()) ||
                    !Comparing.equal(state.PARTICLE_COLOR, colorAutoCheckBox.isSelected() ? null : colorChooser.getSelectedColor());
        } catch (NumberFormatException $ex) {
            return true;
        }
    }

    @Override
    public void apply() throws ConfigurationException {
        state.PARTICLE_MAX_COUNT = particleMaxCountSlider.getValue();
        state.PARTICLE_SIZE = particleSizeSlider.getValue();
        if(!colorAutoCheckBox.isSelected() && colorChooser.getSelectedColor() == null) {
            throw new ConfigurationException(message("settings.error.colorEmpty"));
        }
        state.PARTICLE_COLOR = colorAutoCheckBox.isSelected() ? null : colorChooser.getSelectedColor();

        if ("".equals(comboFont.getText())) {
            throw new ConfigurationException(message("settings.error.fontEmpty"));
        } else if (!Comparing.strEqual(Config.DEFAULT, comboFont.getText()) && !new File(comboFont.getText()).exists()) {
            throw new ConfigurationException(message("settings.error.fontNotFound"));
        }

        try {
            int border = Integer.parseInt(activateBorder.getText());
            state.OPEN_FUNCTION_BORDER = border;
        } catch (NumberFormatException $ex) {
            throw new ConfigurationException(message("settings.error.borderNotNumber"));
        }

        String selectFonts = comboFont.getText().equals(Config.DEFAULT) ? null : comboFont.getText();
        if (!Comparing.strEqual(selectFonts, state.FONT_FILE_LOCATION)) {
            // 检测到变化，重启 power mode 组件
            state.FONT_FILE_LOCATION = selectFonts;
            for (Project project : ProjectManager.getInstance().getOpenProjects()) {
                manager.clearComboView(project);
                manager.initComboView(project);
            }
        }
    }

    @Override
    public void reset() {
        this.initSetting();
    }

    private void initListener() {
        colorAutoCheckBox.addItemListener(event -> {
            JCheckBox item = (JCheckBox) event.getItem();
            colorChooser.setSelectedColor(null);
            colorChooser.setEditable(!item.isSelected());
        });
        particleSizeSlider.addChangeListener(event -> {
            JSlider source = (JSlider) event.getSource();
            sizeValue.setText(String.valueOf(source.getValue()));
        });
        particleMaxCountSlider.addChangeListener(event -> {
            JSlider source = (JSlider) event.getSource();
            maxCountValue.setText(String.valueOf(source.getValue()));
        });
        setDefaultButton.addActionListener(event -> this.comboFont.setText(Config.DEFAULT));
        FileChooserDescriptor fontFileConfig = new FileChooserDescriptor(true, false, false, false, false, false);
        chooseFontButton.addActionListener(event -> {
            VirtualFile currentDir = LocalFileSystem.getInstance().findFileByIoFile(new File("./"));
            Project project = currentDir != null ? ProjectUtil.guessProjectForFile(currentDir) : null;
            FileChooser.chooseFile(fontFileConfig, project, currentDir, file ->
                    this.comboFont.setText(file.getPath()));
        });
    }

    private void initSetting() {
        particleMaxCountSlider.setValue(state.PARTICLE_MAX_COUNT);
        maxCountValue.setText(String.valueOf(state.PARTICLE_MAX_COUNT));
        particleSizeSlider.setValue(state.PARTICLE_SIZE);
        sizeValue.setText(String.valueOf(state.PARTICLE_SIZE));
        activateBorder.setText(String.valueOf(state.OPEN_FUNCTION_BORDER));

        if(state.PARTICLE_COLOR == null) {
            colorAutoCheckBox.setSelected(true);
        } else {
            colorChooser.setSelectedColor(state.PARTICLE_COLOR);
        }

        if (Objects.isNull(state.FONT_FILE_LOCATION)) {
            this.comboFont.setText(Config.DEFAULT);
        } else {
            this.comboFont.setText(state.FONT_FILE_LOCATION);
        }
    }

    private static String message(String key) {
        return ActivatePowerModeBundle.message(key);
    }
}
