package com.jiyuanime.ui;

import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.util.Comparing;
import com.intellij.ui.ColorChooserService;
import com.intellij.ui.ColorPanel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBUI;
import com.jiyuanime.ActivatePowerModeBundle;
import com.jiyuanime.ActivatePowerModeManage;
import com.jiyuanime.combo.ComboColors;
import com.jiyuanime.config.Config;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class Setting implements Configurable {

    /** 粒子大小滑块的刻度：1 格 = 0.1 */
    private static final int SIZE_SLIDER_STEP = 10;
    private static final int SIZE_SLIDER_MIN = 1 * SIZE_SLIDER_STEP;
    private static final int SIZE_SLIDER_MAX = 10 * SIZE_SLIDER_STEP;

    private static final String COLOR_MODE_AUTO = "auto";
    private static final String COLOR_MODE_FOLLOW_COMBO = "followCombo";
    private static final String COLOR_MODE_COLORFUL = "colorful";
    private static final String COLOR_MODE_CUSTOM = "custom";

    private ColorPanel colorChooser;
    private JPanel rootPanel;
    private JComboBox<ChoiceOption> particleColorModeBox;
    private JComboBox<ChoiceOption> colorSchemeBox;
    private JSlider particleSizeSlider;
    private JSlider particleMaxCountSlider;
    private JLabel maxCountValue;
    private JLabel sizeValue;
    private JComboBox<FontOption> comboFontBox;
    private JComboBox<LanguageOption> comboLanguageBox;
    private JSlider comboScaleSlider;
    private JLabel comboScaleValue;
    private JSpinner comboMarginRightSpinner;
    private JSpinner comboMarginTopSpinner;
    private JTextField activateBorder;

    private JTextArea exclamationWordsArea;
    private JCheckBox exclamationAggressiveCheckBox;
    private JButton resetWordsButton;
    private JBTable colorStepsTable;
    private ColorStepsTableModel colorStepsModel;
    private JButton addColorStepButton;
    private JButton removeColorStepButton;
    private JButton resetColorStepsButton;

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
        particleMaxCountSlider = new JSlider(1, 10, 5);
        particleMaxCountSlider.setMajorTickSpacing(1);
        particleMaxCountSlider.setPaintTicks(true);
        particleMaxCountSlider.setPaintLabels(true);
        particleMaxCountSlider.setSnapToTicks(true);
        maxCountValue = new JLabel("0");
        c.gridx = 0; c.gridy = 0; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.particleMaxCount")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(particleMaxCountSlider, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(maxCountValue, c);

        // Row 1: Particle color
        colorChooser = new ColorPanel();
        particleColorModeBox = new JComboBox<>(new ChoiceOption[]{
                new ChoiceOption(COLOR_MODE_AUTO, message("settings.particleColor.auto")),
                new ChoiceOption(COLOR_MODE_FOLLOW_COMBO, message("settings.particleColor.followCombo")),
                new ChoiceOption(COLOR_MODE_COLORFUL, message("settings.particleColor.colorful")),
                new ChoiceOption(COLOR_MODE_CUSTOM, message("settings.particleColor.custom"))
        });
        colorSchemeBox = new JComboBox<>(new ChoiceOption[]{
                new ChoiceOption("macaron", message("settings.particleColor.scheme.macaron")),
                new ChoiceOption("morandi", message("settings.particleColor.scheme.morandi")),
                new ChoiceOption("grayscale", message("settings.particleColor.scheme.grayscale")),
                new ChoiceOption("chinese", message("settings.particleColor.scheme.chinese")),
                new ChoiceOption("nord", message("settings.particleColor.scheme.nord")),
                new ChoiceOption("catppuccin", message("settings.particleColor.scheme.catppuccin")),
                new ChoiceOption("dracula", message("settings.particleColor.scheme.dracula"))
        });
        JPanel colorControlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0));
        colorControlPanel.add(particleColorModeBox);
        colorControlPanel.add(colorChooser);
        colorControlPanel.add(colorSchemeBox);
        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.particleColor")), c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(colorControlPanel, c);
        c.gridwidth = 1;

        // Row 2: Particle size
        // 滑块只能取整数，这里以 0.1 为一格：滑块值 10 表示粒子大小 1.0，100 表示 10.0
        particleSizeSlider = new JSlider(SIZE_SLIDER_MIN, SIZE_SLIDER_MAX, SIZE_SLIDER_MIN);
        particleSizeSlider.setMajorTickSpacing(SIZE_SLIDER_STEP);
        particleSizeSlider.setMinorTickSpacing(1);
        particleSizeSlider.setPaintTicks(true);
        particleSizeSlider.setPaintLabels(true);
        particleSizeSlider.setSnapToTicks(true);
        Hashtable<Integer, JComponent> sizeLabels = new Hashtable<>();
        for (int v = SIZE_SLIDER_MIN; v <= SIZE_SLIDER_MAX; v += SIZE_SLIDER_STEP) {
            sizeLabels.put(v, new JLabel(String.valueOf(v / SIZE_SLIDER_STEP)));
        }
        particleSizeSlider.setLabelTable(sizeLabels);
        sizeValue = new JLabel("0");
        c.gridx = 0; c.gridy = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.particleSize")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(particleSizeSlider, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(sizeValue, c);

        // Row 3: Combo font
        comboFontBox = new JComboBox<>();
        comboFontBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                Component component = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                // 每一项用它自己的字体显示，方便预览
                if (value instanceof FontOption option && option.family != null) {
                    component.setFont(new Font(option.family, Font.PLAIN, component.getFont().getSize()));
                }
                return component;
            }
        });
        c.gridx = 0; c.gridy = 3; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.comboFont")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(comboFontBox, c);

        // Row 4: Combo language
        comboLanguageBox = new JComboBox<>(new LanguageOption[]{
                new LanguageOption("auto", message("settings.comboLanguage.auto")),
                new LanguageOption("en", message("settings.comboLanguage.en")),
                new LanguageOption("zh", message("settings.comboLanguage.zh"))
        });
        c.gridx = 0; c.gridy = 4; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.comboLanguage")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(comboLanguageBox, c);

        // Row 5: Combo scale (50% ~ 200%)
        comboScaleSlider = new JSlider(50, 200, 100);
        comboScaleSlider.setMajorTickSpacing(50);
        comboScaleSlider.setMinorTickSpacing(10);
        comboScaleSlider.setPaintTicks(true);
        comboScaleSlider.setPaintLabels(true);
        comboScaleSlider.setSnapToTicks(true);
        comboScaleValue = new JLabel("100%");
        c.gridx = 0; c.gridy = 5; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.comboScale")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(comboScaleSlider, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(comboScaleValue, c);

        // Row 6: Combo margin (right & top, px, supports negative values)
        comboMarginRightSpinner = new JSpinner(new SpinnerNumberModel(56, -200, 500, 4));
        comboMarginTopSpinner = new JSpinner(new SpinnerNumberModel(32, -200, 500, 4));
        JPanel marginPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0));
        marginPanel.add(new JLabel(message("settings.comboMargin.right")));
        marginPanel.add(comboMarginRightSpinner);
        marginPanel.add(new JLabel(message("settings.comboMargin.top")));
        marginPanel.add(comboMarginTopSpinner);
        marginPanel.add(new JLabel("px"));
        c.gridx = 0; c.gridy = 6; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.comboMargin")), c);
        c.gridx = 1; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(marginPanel, c);
        c.gridwidth = 1;

        // Row 7: Effect trigger border
        activateBorder = new JTextField(15);
        c.gridx = 0; c.gridy = 7; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.triggerBorder")), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formPanel.add(activateBorder, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(new JLabel(message("settings.triggerBorder.unit")), c);

        // Row 8: Exclamation words
        exclamationWordsArea = new JTextArea(5, 20);
        exclamationWordsArea.setLineWrap(false);
        exclamationAggressiveCheckBox = new JCheckBox(message("settings.exclamationWords.aggressive"));
        resetWordsButton = new JButton(message("settings.comboColors.reset"));
        JPanel wordsLabelPanel = new JPanel(new BorderLayout());
        wordsLabelPanel.add(new JLabel(message("settings.exclamationWords")), BorderLayout.NORTH);
        JLabel wordsHint = new JLabel(message("settings.exclamationWords.hint"));
        wordsHint.setForeground(UIManager.getColor("Label.disabledForeground"));
        wordsLabelPanel.add(wordsHint, BorderLayout.SOUTH);

        JPanel wordsContentPanel = new JPanel(new BorderLayout(0, JBUI.scale(4)));
        JBScrollPane wordsScroll = new JBScrollPane(exclamationWordsArea);
        wordsScroll.setPreferredSize(new Dimension(260, 100));
        wordsContentPanel.add(wordsScroll, BorderLayout.CENTER);
        wordsContentPanel.add(exclamationAggressiveCheckBox, BorderLayout.SOUTH);

        c.gridx = 0; c.gridy = 8; c.fill = GridBagConstraints.NONE; c.weightx = 0; c.anchor = GridBagConstraints.NORTHWEST;
        formPanel.add(wordsLabelPanel, c);
        c.gridx = 1; c.gridwidth = 2; c.fill = GridBagConstraints.BOTH; c.weightx = 1.0;
        formPanel.add(wordsContentPanel, c);
        c.gridx = 3; c.gridwidth = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(resetWordsButton, c);

        // Row 9: Combo color levels (Light & Dark theme)
        colorStepsModel = new ColorStepsTableModel();
        colorStepsTable = new JBTable(colorStepsModel);
        colorStepsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        colorStepsTable.setRowHeight(JBUI.scale(26));
        colorStepsTable.getColumnModel().getColumn(1).setCellRenderer(new ColorCellRenderer());
        colorStepsTable.getColumnModel().getColumn(2).setCellRenderer(new ColorCellRenderer());

        JBScrollPane tableScroll = new JBScrollPane(colorStepsTable);
        tableScroll.setPreferredSize(new Dimension(320, 160));

        addColorStepButton = new JButton(message("settings.comboColors.add"));
        removeColorStepButton = new JButton(message("settings.comboColors.remove"));
        resetColorStepsButton = new JButton(message("settings.comboColors.reset"));
        JPanel colorButtons = new JPanel(new GridLayout(3, 1, 0, JBUI.scale(4)));
        colorButtons.add(addColorStepButton);
        colorButtons.add(removeColorStepButton);
        colorButtons.add(resetColorStepsButton);

        c.gridx = 0; c.gridy = 9; c.fill = GridBagConstraints.NONE; c.weightx = 0; c.anchor = GridBagConstraints.NORTHWEST;
        formPanel.add(new JLabel(message("settings.comboColors")), c);
        c.gridx = 1; c.gridwidth = 2; c.fill = GridBagConstraints.BOTH; c.weightx = 1.0;
        formPanel.add(tableScroll, c);
        c.gridx = 3; c.gridwidth = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formPanel.add(colorButtons, c);

        rootPanel.add(formPanel, BorderLayout.NORTH);
    }

    @Override
    public boolean isModified() {
        try {
            return !Comparing.equal(state.PARTICLE_MAX_COUNT, particleMaxCountSlider.getValue()) ||
                    Math.round(state.PARTICLE_SIZE * SIZE_SLIDER_STEP) != particleSizeSlider.getValue() ||
                    !Comparing.strEqual(String.valueOf(state.OPEN_FUNCTION_BORDER), activateBorder.getText()) ||
                    !Objects.equals(selectedFont().family, state.FONT_FAMILY) ||
                    !Objects.equals(selectedFont().file, state.FONT_FILE_LOCATION) ||
                    !Objects.equals(selectedLanguage(), normalizedLanguage(state.COMBO_LANGUAGE)) ||
                    state.COMBO_SCALE_PERCENT != comboScaleSlider.getValue() ||
                    state.COMBO_MARGIN_RIGHT != (Integer) comboMarginRightSpinner.getValue() ||
                    state.COMBO_MARGIN_TOP != (Integer) comboMarginTopSpinner.getValue() ||
                    !Objects.equals(selectedParticleColorMode(), currentParticleColorMode()) ||
                    (COLOR_MODE_CUSTOM.equals(selectedParticleColorMode())
                            && !Comparing.equal(state.PARTICLE_COLOR, colorChooser.getSelectedColor())) ||
                    !Objects.equals(selectedColorScheme(), normalizedColorScheme(state.COLOR_SCHEME)) ||
                    !Objects.equals(parseExclamationWords(), state.EXCLAMATION_WORDS) ||
                    state.IS_EXCLAMATION_AGGRESSIVE != exclamationAggressiveCheckBox.isSelected() ||
                    !Objects.equals(colorStepsModel.getSteps(), state.COMBO_COLOR_STEPS);
        } catch (NumberFormatException $ex) {
            return true;
        }
    }

    @Override
    public void apply() throws ConfigurationException {
        if (colorStepsTable.isEditing()) {
            colorStepsTable.getCellEditor().stopCellEditing();
        }

        state.PARTICLE_MAX_COUNT = particleMaxCountSlider.getValue();
        state.PARTICLE_SIZE = particleSizeSlider.getValue() / (float) SIZE_SLIDER_STEP;
        String colorMode = selectedParticleColorMode();
        if (COLOR_MODE_CUSTOM.equals(colorMode) && colorChooser.getSelectedColor() == null) {
            throw new ConfigurationException(message("settings.error.colorEmpty"));
        }
        state.PARTICLE_COLOR = COLOR_MODE_CUSTOM.equals(colorMode) ? colorChooser.getSelectedColor() : null;
        state.IS_FOLLOW_COMBO_COLOR = COLOR_MODE_FOLLOW_COMBO.equals(colorMode);
        state.IS_COLORFUL = COLOR_MODE_COLORFUL.equals(colorMode);
        state.COLOR_SCHEME = selectedColorScheme();

        FontOption font = selectedFont();
        if (font.file != null && !new File(font.file).exists()) {
            throw new ConfigurationException(message("settings.error.fontNotFound"));
        }

        try {
            int border = Integer.parseInt(activateBorder.getText());
            state.OPEN_FUNCTION_BORDER = border;
        } catch (NumberFormatException $ex) {
            throw new ConfigurationException(message("settings.error.borderNotNumber"));
        }

        List<Config.ComboColorStep> steps = colorStepsModel.getSteps();
        if (steps.isEmpty()) {
            throw new ConfigurationException(message("settings.error.colorStepsEmpty"));
        }
        for (Config.ComboColorStep step : steps) {
            if (step.threshold < 0) {
                throw new ConfigurationException(message("settings.error.colorStepThreshold"));
            }
        }
        steps.sort(Comparator.comparingInt(s -> s.threshold));
        state.COMBO_COLOR_STEPS = steps;
        colorStepsModel.setSteps(steps);

        state.EXCLAMATION_WORDS = parseExclamationWords();
        state.IS_EXCLAMATION_AGGRESSIVE = exclamationAggressiveCheckBox.isSelected();

        String newLanguage = selectedLanguage();
        boolean languageChanged = !Objects.equals(newLanguage, normalizedLanguage(state.COMBO_LANGUAGE));
        state.COMBO_LANGUAGE = newLanguage;

        int newScale = comboScaleSlider.getValue();
        boolean scaleChanged = newScale != state.COMBO_SCALE_PERCENT;
        state.COMBO_SCALE_PERCENT = newScale;

        int newMarginRight = (Integer) comboMarginRightSpinner.getValue();
        int newMarginTop = (Integer) comboMarginTopSpinner.getValue();
        boolean marginChanged = newMarginRight != state.COMBO_MARGIN_RIGHT || newMarginTop != state.COMBO_MARGIN_TOP;
        state.COMBO_MARGIN_RIGHT = newMarginRight;
        state.COMBO_MARGIN_TOP = newMarginTop;

        ComboColors.invalidate();
        manager.updateComboView();

        boolean fontChanged = !Objects.equals(font.family, state.FONT_FAMILY)
                || !Objects.equals(font.file, state.FONT_FILE_LOCATION);
        if (fontChanged || scaleChanged) {
            // 字体或缩放变化时，重建计数器组件以生效
            state.FONT_FAMILY = font.family;
            state.FONT_FILE_LOCATION = font.file;
            for (Project project : ProjectManager.getInstance().getOpenProjects()) {
                manager.clearComboView(project);
                manager.initComboView(project);
            }
        } else if (languageChanged || marginChanged) {
            manager.refreshMaxComboLabel();
        }
    }

    @Override
    public void reset() {
        this.initSetting();
    }

    private void initListener() {
        particleColorModeBox.addItemListener(event -> updateParticleColorControls());
        particleSizeSlider.addChangeListener(event -> {
            JSlider source = (JSlider) event.getSource();
            sizeValue.setText(formatSize(source.getValue() / (float) SIZE_SLIDER_STEP));
        });
        particleMaxCountSlider.addChangeListener(event -> {
            JSlider source = (JSlider) event.getSource();
            maxCountValue.setText(String.valueOf(source.getValue()));
        });
        comboScaleSlider.addChangeListener(event -> {
            JSlider source = (JSlider) event.getSource();
            comboScaleValue.setText(source.getValue() + "%");
        });
        resetWordsButton.addActionListener(event ->
                exclamationWordsArea.setText(String.join("\n", Config.defaultExclamationWords())));

        colorStepsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = colorStepsTable.rowAtPoint(e.getPoint());
                int col = colorStepsTable.columnAtPoint(e.getPoint());
                if (row >= 0 && (col == 1 || col == 2)) {
                    String currentHex = (String) colorStepsModel.getValueAt(row, col);
                    Color initial = ComboColors.parseHex(currentHex, Color.GREEN);
                    Color picked = ColorChooserService.getInstance().showDialog(
                            rootPanel,
                            message("settings.comboColors.pickTitle"),
                            initial
                    );
                    if (picked != null) {
                        colorStepsModel.setValueAt(ComboColors.toHex(picked), row, col);
                    }
                }
            }
        });

        addColorStepButton.addActionListener(event -> {
            List<Config.ComboColorStep> current = colorStepsModel.getSteps();
            int nextThreshold = current.isEmpty() ? 0 : current.get(current.size() - 1).threshold + 20;
            colorStepsModel.addStep(new Config.ComboColorStep(nextThreshold, "#00A600", "#00E600"));
        });

        removeColorStepButton.addActionListener(event -> {
            int row = colorStepsTable.getSelectedRow();
            if (row >= 0 && colorStepsModel.getRowCount() > 1) {
                colorStepsModel.removeStep(row);
            }
        });

        resetColorStepsButton.addActionListener(event ->
                colorStepsModel.setSteps(Config.defaultComboColorSteps()));
    }

    private void initSetting() {
        particleMaxCountSlider.setValue(state.PARTICLE_MAX_COUNT);
        maxCountValue.setText(String.valueOf(particleMaxCountSlider.getValue()));
        particleSizeSlider.setValue(Math.round(state.PARTICLE_SIZE * SIZE_SLIDER_STEP));
        sizeValue.setText(formatSize(particleSizeSlider.getValue() / (float) SIZE_SLIDER_STEP));
        activateBorder.setText(String.valueOf(state.OPEN_FUNCTION_BORDER));

        String colorMode = currentParticleColorMode();
        for (int i = 0; i < particleColorModeBox.getItemCount(); i++) {
            if (colorMode.equals(particleColorModeBox.getItemAt(i).code)) {
                particleColorModeBox.setSelectedIndex(i);
                break;
            }
        }
        colorChooser.setSelectedColor(state.PARTICLE_COLOR);
        String scheme = normalizedColorScheme(state.COLOR_SCHEME);
        for (int i = 0; i < colorSchemeBox.getItemCount(); i++) {
            if (scheme.equals(colorSchemeBox.getItemAt(i).code)) {
                colorSchemeBox.setSelectedIndex(i);
                break;
            }
        }
        updateParticleColorControls();

        List<FontOption> fontOptions = buildFontOptions();
        comboFontBox.setModel(new DefaultComboBoxModel<>(fontOptions.toArray(new FontOption[0])));
        for (FontOption option : fontOptions) {
            if (Objects.equals(option.family, state.FONT_FAMILY) && Objects.equals(option.file, state.FONT_FILE_LOCATION)) {
                comboFontBox.setSelectedItem(option);
                break;
            }
        }

        String lang = normalizedLanguage(state.COMBO_LANGUAGE);
        for (int i = 0; i < comboLanguageBox.getItemCount(); i++) {
            if (lang.equals(comboLanguageBox.getItemAt(i).code)) {
                comboLanguageBox.setSelectedIndex(i);
                break;
            }
        }

        comboScaleSlider.setValue(state.COMBO_SCALE_PERCENT);
        comboScaleValue.setText(comboScaleSlider.getValue() + "%");
        comboMarginRightSpinner.setValue(state.COMBO_MARGIN_RIGHT);
        comboMarginTopSpinner.setValue(state.COMBO_MARGIN_TOP);

        List<String> words = state.EXCLAMATION_WORDS != null ? state.EXCLAMATION_WORDS : Config.defaultExclamationWords();
        exclamationWordsArea.setText(String.join("\n", words));
        exclamationAggressiveCheckBox.setSelected(state.IS_EXCLAMATION_AGGRESSIVE);

        List<Config.ComboColorStep> steps = (state.COMBO_COLOR_STEPS != null && !state.COMBO_COLOR_STEPS.isEmpty())
                ? state.COMBO_COLOR_STEPS
                : Config.defaultComboColorSteps();
        colorStepsModel.setSteps(steps);
    }

    /**
     * 字体下拉框的选项：默认像素字体、旧版字体文件（如果有）、已保存但未安装的字体（如果有），以及本机全部字体
     */
    private List<FontOption> buildFontOptions() {
        List<FontOption> options = new ArrayList<>();
        options.add(new FontOption(message("settings.comboFont.default"), null, null));
        if (state.FONT_FILE_LOCATION != null) {
            String fileName = new File(state.FONT_FILE_LOCATION).getName();
            options.add(new FontOption(message("settings.comboFont.file", fileName), null, state.FONT_FILE_LOCATION));
        }
        List<String> installed = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        if (state.FONT_FAMILY != null && !installed.contains(state.FONT_FAMILY)) {
            options.add(new FontOption(state.FONT_FAMILY, state.FONT_FAMILY, null));
        }
        for (String family : installed) {
            options.add(new FontOption(family, family, null));
        }
        return options;
    }

    private FontOption selectedFont() {
        return (FontOption) comboFontBox.getSelectedItem();
    }

    private String currentParticleColorMode() {
        if (state.PARTICLE_COLOR != null) {
            return COLOR_MODE_CUSTOM;
        }
        if (state.IS_FOLLOW_COMBO_COLOR) {
            return COLOR_MODE_FOLLOW_COMBO;
        }
        if (state.IS_COLORFUL) {
            return COLOR_MODE_COLORFUL;
        }
        return COLOR_MODE_AUTO;
    }

    private String selectedParticleColorMode() {
        ChoiceOption option = (ChoiceOption) particleColorModeBox.getSelectedItem();
        return option != null ? option.code : COLOR_MODE_AUTO;
    }

    private void updateParticleColorControls() {
        String mode = selectedParticleColorMode();
        boolean custom = COLOR_MODE_CUSTOM.equals(mode);
        boolean colorful = COLOR_MODE_COLORFUL.equals(mode);
        if (!custom) {
            colorChooser.setSelectedColor(null);
        }
        colorChooser.setEditable(custom);
        colorSchemeBox.setEnabled(colorful);
    }

    private String selectedColorScheme() {
        ChoiceOption option = (ChoiceOption) colorSchemeBox.getSelectedItem();
        return option != null ? option.code : "macaron";
    }

    private static String normalizedColorScheme(String code) {
        if ("morandi".equals(code) || "grayscale".equals(code)
                || "chinese".equals(code) || "nord".equals(code)
                || "catppuccin".equals(code) || "dracula".equals(code)) {
            return code;
        }
        return "macaron";
    }

    private static final class ChoiceOption {
        final String code;
        final String label;

        ChoiceOption(String code, String label) {
            this.code = code;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private String selectedLanguage() {
        LanguageOption option = (LanguageOption) comboLanguageBox.getSelectedItem();
        return option != null ? option.code : "auto";
    }

    private static String normalizedLanguage(String code) {
        return ("en".equals(code) || "zh".equals(code)) ? code : "auto";
    }

    private static final class LanguageOption {
        final String code;
        final String label;

        LanguageOption(String code, String label) {
            this.code = code;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static String formatSize(float size) {
        return String.format(Locale.ROOT, "%.1f", size);
    }

    private List<String> parseExclamationWords() {
        List<String> result = new ArrayList<>();
        String text = exclamationWordsArea.getText();
        if (text != null) {
            for (String line : text.split("\\R")) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    result.add(trimmed);
                }
            }
        }
        return result;
    }

    private static String message(String key, Object... params) {
        return ActivatePowerModeBundle.message(key, params);
    }

    /**
     * 字体下拉框的一项。family 是系统字体名；file 是旧版本选过的字体文件；两者都为空表示默认像素字体
     */
    private static final class FontOption {
        final String label;
        final String family;
        final String file;

        FontOption(String label, String family, String file) {
            this.label = label;
            this.family = family;
            this.file = file;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final class ColorStepsTableModel extends AbstractTableModel {
        private final List<Config.ComboColorStep> rows = new ArrayList<>();

        void setSteps(List<Config.ComboColorStep> steps) {
            rows.clear();
            for (Config.ComboColorStep step : steps) {
                rows.add(step.copy());
            }
            fireTableDataChanged();
        }

        List<Config.ComboColorStep> getSteps() {
            List<Config.ComboColorStep> copy = new ArrayList<>(rows.size());
            for (Config.ComboColorStep step : rows) {
                copy.add(step.copy());
            }
            return copy;
        }

        void addStep(Config.ComboColorStep step) {
            rows.add(step);
            fireTableRowsInserted(rows.size() - 1, rows.size() - 1);
        }

        void removeStep(int row) {
            rows.remove(row);
            fireTableRowsDeleted(row, row);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return 3;
        }

        @Override
        public String getColumnName(int column) {
            return switch (column) {
                case 0 -> message("settings.comboColors.col.threshold");
                case 1 -> message("settings.comboColors.col.light");
                case 2 -> message("settings.comboColors.col.dark");
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 0;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Config.ComboColorStep step = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> step.threshold;
                case 1 -> step.lightColor;
                case 2 -> step.darkColor;
                default -> "";
            };
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            Config.ComboColorStep step = rows.get(rowIndex);
            switch (columnIndex) {
                case 0 -> {
                    try {
                        step.threshold = Integer.parseInt(String.valueOf(aValue).trim());
                    } catch (NumberFormatException ignored) {
                        step.threshold = -1;
                    }
                }
                case 1 -> step.lightColor = String.valueOf(aValue);
                case 2 -> step.darkColor = String.valueOf(aValue);
            }
            fireTableCellUpdated(rowIndex, columnIndex);
        }
    }

    private static final class ColorCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String hex = value != null ? value.toString() : "#00A600";
            Color color = ComboColors.parseHex(hex, Color.GREEN);
            label.setText(hex);
            label.setIcon(new ColorSwatchIcon(color));
            return label;
        }
    }

    private static final class ColorSwatchIcon implements Icon {
        private final Color color;
        private static final int SIZE = 12;

        ColorSwatchIcon(Color color) {
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(color);
            g.fillRect(x, y, SIZE, SIZE);
            g.setColor(Color.GRAY);
            g.drawRect(x, y, SIZE - 1, SIZE - 1);
        }

        @Override
        public int getIconWidth() {
            return SIZE;
        }

        @Override
        public int getIconHeight() {
            return SIZE;
        }
    }
}
