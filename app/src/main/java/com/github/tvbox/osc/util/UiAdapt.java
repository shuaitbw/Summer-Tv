package com.github.tvbox.osc.util;

import android.content.Context;
import android.view.ViewGroup;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.owen.tvrecyclerview.widget.V7GridLayoutManager;
import com.owen.tvrecyclerview.widget.V7LinearLayoutManager;

import me.jessyan.autosize.utils.AutoSizeUtils;

/**
 * 竖屏 / 触屏形态下的列数、LayoutManager 与弹窗宽度统一入口。
 * 横屏与电视全部沿用原逻辑（V7 对齐滚动 + 原列数），保证遥控器行为零变化。
 */
public final class UiAdapt {

    /** 竖屏海报墙列数上限 */
    public static final int PORTRAIT_MAX_SPAN = 3;

    private UiAdapt() {
    }

    /** 是否处于需要触摸化布局的形态（允许竖屏的设备且当前为竖屏） */
    public static boolean portraitTouch(Context c) {
        return UiMode.allowPortrait(c) && UiMode.isPortrait(c);
    }

    /** 海报墙列数：横屏与电视沿用原值，竖屏按当前画布实测可用宽度推导，上限 3 */
    public static int posterSpan(Context c, int landSpan) {
        if (!portraitTouch(c)) {
            return landSpan;
        }
        int screen = c.getResources().getDisplayMetrics().widthPixels;
        int poster = AutoSizeUtils.mm2px(c, 178);   // 与 st_grid_poster_width 对齐
        int gap = AutoSizeUtils.mm2px(c, 18);       // 与 st_poster_gap 对齐
        int side = AutoSizeUtils.mm2px(c, 24);      // 与 st_page_gutter 对齐
        int span = (screen - 2 * side + gap) / (poster + gap);
        return Math.max(1, Math.min(span, PORTRAIT_MAX_SPAN));
    }

    /** 竖屏详情页选集格列数：5~8 列小格，按屏宽推导 */
    public static int episodeSpan(Context c, int defaultSpan) {
        if (!portraitTouch(c)) {
            return defaultSpan;
        }
        int screen = c.getResources().getDisplayMetrics().widthPixels;
        int item = AutoSizeUtils.mm2px(c, 88);      // 与 st_episode_item_width 对齐
        int gap = AutoSizeUtils.mm2px(c, 10);
        int side = AutoSizeUtils.mm2px(c, 24);
        int span = (screen - 2 * side + gap) / (item + gap);
        return Math.max(4, Math.min(span, 8));
    }

    /**
     * 海报网格 LayoutManager：竖屏触摸用标准 GridLayoutManager（接口兼容，
     * 支持手指惯性滚动），其余保持 TvRecyclerView 的对齐滚动。
     */
    public static RecyclerView.LayoutManager gridLayoutManager(Context c, int spanCount) {
        if (spanCount == 1) {
            return linearLayoutManager(c, RecyclerView.VERTICAL);
        }
        if (portraitTouch(c)) {
            return new GridLayoutManager(c, spanCount);
        }
        return new V7GridLayoutManager(c, spanCount);
    }

    public static RecyclerView.LayoutManager linearLayoutManager(Context c, int orientation) {
        if (portraitTouch(c)) {
            return new LinearLayoutManager(c, orientation, false);
        }
        return new V7LinearLayoutManager(c, orientation, false);
    }

    /**
     * 弹窗宽度钳制：按画布算出的期望宽度不得超过屏宽减去边距，
     * 防止竖屏下筛选框 / 选源框被裁切。
     */
    public static int clampDialogWidth(Context c, int wantedPx) {
        int max = c.getResources().getDisplayMetrics().widthPixels
                - AutoSizeUtils.mm2px(c, 32);
        return Math.min(wantedPx, max);
    }

    /** 供直接给 dialog 根布局设宽度时用 */
    public static void clampDialogRoot(ViewGroup root, Context c, int wantedPx) {
        ViewGroup.LayoutParams lp = root.getLayoutParams();
        if (lp != null) {
            lp.width = clampDialogWidth(c, wantedPx);
            root.setLayoutParams(lp);
        }
    }
}
