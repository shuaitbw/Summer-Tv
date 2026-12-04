package com.github.tvbox.osc.util;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.app.UiModeManager;
import android.view.InputDevice;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;

import com.github.tvbox.osc.R;

/**
 * 设备形态判定唯一入口：电视 / 盒子保持横屏遥控器形态，带触摸屏的设备允许竖屏浏览。
 * isTvOrBox 从 GridFilterDialog 抽出，五重校验口径与原有行为一致。
 */
public final class UiMode {

    private UiMode() {
    }

    /**
     * 该设备是否允许进入手机竖屏形态。
     *
     * <p>不能直接复用 isTvOrBox：小米等机型把音量 / 电源键挂在 gpio-keys 上并声明
     * SOURCE_DPAD，DPAD 键与输入设备两项校验会把几乎所有手机误判成电视，导致竖屏永远不生效。
     * 这里只按"真实手机 / 平板形态"判定：触摸屏是必要条件，电视 UI 模式与 TV 系特性一票否决。
     */
    public static boolean allowPortrait(Context c) {
        if (!c.getResources().getBoolean(R.bool.ui_allow_portrait)) {
            return false;
        }
        UiModeManager uiMode = (UiModeManager) c.getSystemService(Context.UI_MODE_SERVICE);
        if (uiMode != null && uiMode.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION) {
            return false;
        }
        PackageManager pm = c.getPackageManager();
        if (pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
                || pm.hasSystemFeature("android.software.leanback_only")
                || pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
                || pm.hasSystemFeature("amazon.hardware.fire_tv")
                || pm.hasSystemFeature("com.google.android.tv")) {
            return false;
        }
        return pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN);
    }

    /**
     * 当前是否处于竖屏方向。
     *
     * <p>只读 {@link Resources#getSystem()}：BaseActivity 重写了 getResources() 并在其中触发
     * AutoSize 密度换算，密度换算又会回调 getSizeInDp / isBaseOnWidth，若这里再取调用方的
     * Resources 就会形成无限递归直接 StackOverflow。系统 Resources 不参与按密度换算，
     * 且 orientation 由框架在配置变更时统一刷新，取值同样可靠。
     */
    public static boolean isPortrait(Context c) {
        return Resources.getSystem().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT;
    }

    /** 平板级别的大屏（允许自由旋转而不是锁竖屏），同上不取用 Context 的 Resources */
    public static boolean isTablet(Context c) {
        return Resources.getSystem().getConfiguration().smallestScreenWidthDp >= 600;
    }

    public static boolean isTvOrBox(Context context) {
        // 1. UiMode 判断
        UiModeManager uiMode = (UiModeManager) context.getSystemService(Context.UI_MODE_SERVICE);
        if (uiMode != null && uiMode.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION) {
            return true;
        }
        // 2. Android TV / Leanback 特性判断
        PackageManager pm = context.getPackageManager();
        if (pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
                || pm.hasSystemFeature("android.software.leanback_only")   // Strict leanback
                || pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
                // Amazon Fire TV
                || pm.hasSystemFeature("amazon.hardware.fire_tv")
                // Google TV (part of Android TV 家族)
                || pm.hasSystemFeature("com.google.android.tv")) {
            return true;
        }
        // 3. 没有触摸屏：大多数机顶盒、电视不带触摸
        if (!pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)) {
            return true;
        }
        // 4. 物理遥控器 / D-pad 键存在判断 兼容一些既有触摸也支持遥控的设备
        if (KeyCharacterMap.deviceHasKey(KeyEvent.KEYCODE_DPAD_UP)
                && KeyCharacterMap.deviceHasKey(KeyEvent.KEYCODE_DPAD_DOWN)
                && KeyCharacterMap.deviceHasKey(KeyEvent.KEYCODE_DPAD_LEFT)
                && KeyCharacterMap.deviceHasKey(KeyEvent.KEYCODE_DPAD_RIGHT)
                && KeyCharacterMap.deviceHasKey(KeyEvent.KEYCODE_DPAD_CENTER)) {
            return true;
        }
        // 5. 输入设备源中有 DPAD
        int[] deviceIds = InputDevice.getDeviceIds();
        for (int id : deviceIds) {
            InputDevice dev = InputDevice.getDevice(id);
            if (dev == null) continue;
            int sources = dev.getSources();
            if ((sources & InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD) {
                return true;
            }
        }
        return false;
    }
}
