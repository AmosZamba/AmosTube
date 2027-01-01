package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build.VERSION;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class SettingsCardPresenter extends Presenter {
    private int mDefaultBackgroundColor;
    private int mDefaultTextColor;
    private int mSelectedBackgroundColor;
    private int mSelectedTextColor;

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        Context context = parent.getContext();

        mDefaultBackgroundColor =
                ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.cardDefaultBackground));
        mDefaultTextColor =
                ContextCompat.getColor(context, R.color.card_default_text);
        mSelectedBackgroundColor =
                ContextCompat.getColor(context, R.color.card_selected_background_white);
        mSelectedTextColor =
                ContextCompat.getColor(context, R.color.card_selected_text_grey);

        @SuppressLint("InflateParams")
        View container = LayoutInflater.from(context).inflate(R.layout.settings_card, null);
        container.setBackgroundColor(mDefaultBackgroundColor);
        //if (VERSION.SDK_INT >= 23 && MainUIData.instance(context).isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS)) {
        //    container.setForeground(ContextCompat.getDrawable(context, R.drawable.lb_card_outline));
        //}

        TextView textView = container.findViewById(R.id.settings_title);
        textView.setBackgroundColor(mDefaultBackgroundColor);
        textView.setTextColor(mDefaultTextColor);

        ViewUtil.setTextScrollSpeed(textView, getCardTextScrollSpeed(context));

        container.setOnFocusChangeListener((v, hasFocus) -> {
            int backgroundColor = hasFocus ? mSelectedBackgroundColor : mDefaultBackgroundColor;
            int textColor = hasFocus ? mSelectedTextColor : mDefaultTextColor;
            
            textView.setBackgroundColor(backgroundColor);
            textView.setTextColor(textColor);

            if (hasFocus) {
                ViewUtil.enableMarquee(textView);
            } else {
                ViewUtil.disableMarquee(textView);
            }
        });

        if (context.getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_TOUCHSCREEN)) {
            // Keep D-pad focus, but do not consume the first tap acquiring focus.
            container.setFocusableInTouchMode(false);
            float density = context.getResources().getDisplayMetrics().density;
            int screen = parent.getWidth() > 0 ? parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight() : com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper.touchContentWidth(context, context.getResources().getDisplayMetrics().widthPixels);
            int spacing = context.getResources().getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);
            int columns = touchColumns(context, screen);
            int width = com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper.touchCardWidth((int) (screen * 0.88f), spacing, columns);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(0xff252b33);
            bg.setCornerRadius(16 * density);
            container.setBackground(bg);
            container.setLayoutParams(new ViewGroup.LayoutParams(width, Math.max((int) (140 * density), (int) (width * 0.64f))));
            textView.getLayoutParams().width = width;
            textView.setSingleLine(false);
            textView.setMaxLines(2);
            textView.setTextSize(16);
            textView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            textView.setTextColor(0xffeaf2fa);
            ImageView image = container.findViewById(R.id.settings_image);
            image.setColorFilter(0xff9bd5f5);
            sizeTouchContent(container, width);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            container.setOnFocusChangeListener((v, focused) -> {
                bg.setStroke((int) (2 * density), focused ? 0xff9bd5f5 : 0xff252b33);
            });
        }
        return new ViewHolder(container);
    }

    private static void sizeTouchContent(View card, int width) {
        float density = card.getResources().getDisplayMetrics().density;
        int height = Math.max(Math.round(140 * density), Math.round(width * 0.64f));
        int iconSize = Math.round(Math.max(48 * density, Math.min(76 * density, height * 0.43f)));
        android.widget.LinearLayout root = (android.widget.LinearLayout) card;
        root.setGravity(android.view.Gravity.CENTER);
        ImageView image = card.findViewById(R.id.settings_image);
        android.widget.LinearLayout.LayoutParams ip = (android.widget.LinearLayout.LayoutParams) image.getLayoutParams();
        ip.width = ip.height = iconSize;
        ip.setMargins(0, 0, 0, Math.round(16 * density));
        image.setLayoutParams(ip);
        TextView label = card.findViewById(R.id.settings_title);
        android.widget.LinearLayout.LayoutParams lp = (android.widget.LinearLayout.LayoutParams) label.getLayoutParams();
        lp.width = width;
        label.setTextSize(width / density >= 220 ? 19 : 17);
        label.setPadding(Math.round(4 * density), 0, Math.round(4 * density), 0);
        label.setGravity(android.view.Gravity.CENTER);
        lp.height = label.getLineHeight() * 2 + Math.round(4 * density);
        label.setLayoutParams(lp);
    }

    public static int touchColumns(Context context) {
        return touchColumns(context, context.getResources().getDisplayMetrics().widthPixels);
    }

    public static int touchColumns(Context context, int widthPx) {
        float width = widthPx / context.getResources().getDisplayMetrics().density;
        return width >= 600 ? 3 : width >= 300 ? 2 : 1;
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        SettingsItem settingsItem = (SettingsItem) item;

        TextView textView = viewHolder.view.findViewById(R.id.settings_title);

        Context ctx = viewHolder.view.getContext();
        if (ctx.getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_TOUCHSCREEN)) {
            float density = ctx.getResources().getDisplayMetrics().density;
            int spacing = ctx.getResources().getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);
            View parent = viewHolder.view.getParent() instanceof View ? (View) viewHolder.view.getParent() : null;
            int screen = parent instanceof androidx.leanback.widget.VerticalGridView && parent.getWidth() > 0 ? parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight() : com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper.touchContentWidth(ctx, ctx.getResources().getDisplayMetrics().widthPixels);
            int columns = touchColumns(ctx, screen);
            int width = com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper.touchCardWidth((int) (screen * 0.88f), spacing, columns);
            ViewGroup.LayoutParams params = viewHolder.view.getLayoutParams();
            if (params != null) {
                params.width = width;
                params.height = Math.max((int) (140 * density), (int) (width * 0.64f));
                viewHolder.view.setLayoutParams(params);
            }
            sizeTouchContent(viewHolder.view, width);
        }
        textView.setText(settingsItem.title);

        if (settingsItem.imageResId > 0) {
            Context context = viewHolder.view.getContext();
            ImageView imageView = viewHolder.view.findViewById(R.id.settings_image);
            imageView.setImageDrawable(ContextCompat.getDrawable(context, settingsItem.imageResId));
            imageView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onUnbindViewHolder(ViewHolder viewHolder) {
    }

    protected boolean isCardTextAutoScrollEnabled(Context context) {
        return MainUIData.instance(context).isCardTextAutoScrollEnabled();
    }

    protected float getCardTextScrollSpeed(Context context) {
        return MainUIData.instance(context).getCardTextScrollSpeed();
    }
}
