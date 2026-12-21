package com.jiyuanime;

import com.intellij.DynamicBundle;
import org.jetbrains.annotations.PropertyKey;

/**
 * 界面文案读取入口，文案在 resources/messages 下的 properties 文件中。
 * IDE 语言为中文时显示简体中文，否则显示英文。
 */
public final class ActivatePowerModeBundle extends DynamicBundle {

    private static final String BUNDLE = "messages.ActivatePowerModeBundle";
    private static final ActivatePowerModeBundle INSTANCE = new ActivatePowerModeBundle();

    private ActivatePowerModeBundle() {
        super(ActivatePowerModeBundle.class, BUNDLE);
    }

    public static String message(@PropertyKey(resourceBundle = BUNDLE) String key, Object... params) {
        return INSTANCE.getMessage(key, params);
    }
}
