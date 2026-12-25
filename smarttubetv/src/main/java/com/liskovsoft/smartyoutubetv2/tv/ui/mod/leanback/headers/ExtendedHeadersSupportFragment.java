package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.headers;

import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnLayoutChangeListener;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowHeaderPresenter;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;

public class ExtendedHeadersSupportFragment extends HeadersSupportFragment {
    public interface OnHeaderLongPressedListener {
        /**
         * Called when a header item has been long pressed.
         *
         * @param viewHolder Row ViewHolder object corresponding to the selected Header.
         * @param row Row object corresponding to the selected Header.
         */
        void onHeaderLongPressed(RowHeaderPresenter.ViewHolder viewHolder, Row row);
    }

    private OnHeaderLongPressedListener mOnHeaderLongPressedListener;

    public ExtendedHeadersSupportFragment() {
        Helpers.setField(this, "mAdapterListener", mCustomAdapterListener);
    }

    @Override
    public void onViewCreated(View view, android.os.Bundle state) {
        super.onViewCreated(view, state);
        if (view.getContext().getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_TOUCHSCREEN)) {
            int width = Math.round(150 * view.getResources().getDisplayMetrics().density);
            android.view.ViewGroup.LayoutParams params = view.getLayoutParams();
            if (params != null) {
                params.width = width;
                view.setLayoutParams(params);
            }
            View grid = view.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.browse_headers);
            if (grid != null && grid.getLayoutParams() != null) {
                grid.getLayoutParams().width = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
                grid.setPaddingRelative(Math.round(12 * view.getResources().getDisplayMetrics().density), grid.getPaddingTop(), 0, grid.getPaddingBottom());
                if (("eu.haamos.amostube.beta".equals(view.getContext().getPackageName()) || "eu.haamos.amostube".equals(view.getContext().getPackageName())) && view instanceof android.widget.RelativeLayout && grid.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams) {
                    android.widget.Button exit = new android.widget.Button(view.getContext());
                    exit.setId(View.generateViewId());
                    exit.setText("⏻ " + getString(com.liskovsoft.smartyoutubetv2.tv.R.string.app_exit_shortcut));
                    exit.setTextSize(14);
                    exit.setAllCaps(false);
                    android.widget.RelativeLayout.LayoutParams footer = new android.widget.RelativeLayout.LayoutParams(-1, Math.round(48 * view.getResources().getDisplayMetrics().density));
                    footer.addRule(android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM);
                    ((android.widget.RelativeLayout) view).addView(exit, footer);
                    ((android.widget.RelativeLayout.LayoutParams) grid.getLayoutParams()).addRule(android.widget.RelativeLayout.ABOVE, exit.getId());
                    exit.setOnClickListener(v -> {
                        if (getActivity() != null) com.liskovsoft.smartyoutubetv2.common.utils.Utils.properlyFinishTheApp(getActivity());
                    });
                }
                grid.requestLayout();
            }
        }
    }

    public void setOnHeaderLongPressedListener(OnHeaderLongPressedListener listener) {
        mOnHeaderLongPressedListener = listener;
    }

    private final ItemBridgeAdapter.AdapterListener mCustomAdapterListener =
            new ItemBridgeAdapter.AdapterListener() {
                @Override
                public void onCreate(final ItemBridgeAdapter.ViewHolder viewHolder) {
                    ItemBridgeAdapter.Wrapper wrapper = (ItemBridgeAdapter.Wrapper) Helpers.getField(ExtendedHeadersSupportFragment.this, "mWrapper");
                    OnLayoutChangeListener layoutChangeListener = (OnLayoutChangeListener) Helpers.getField(ExtendedHeadersSupportFragment.this, "sLayoutChangeListener");

                    View headerView = viewHolder.getViewHolder().view;
                    headerView.setOnClickListener(v -> {
                        OnHeaderClickedListener onHeaderClickedListener =
                                (OnHeaderClickedListener) Helpers.getField(ExtendedHeadersSupportFragment.this, "mOnHeaderClickedListener");
                        if (onHeaderClickedListener != null) {
                            onHeaderClickedListener.onHeaderClicked(
                                    (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                    (Row) viewHolder.getItem());
                        }
                    });

                    // NEW CODE
                    headerView.setOnLongClickListener(v -> {
                        if (mOnHeaderLongPressedListener != null) {
                            mOnHeaderLongPressedListener.onHeaderLongPressed(
                                    (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                    (Row) viewHolder.getItem());
                            return true; // don't provoke single click event
                        }

                        return false; // work as usual
                    });

                    // NEW CODE
                    headerView.setOnKeyListener((v, keyCode, event) -> {
                        if (mOnHeaderLongPressedListener != null) {
                            if (KeyHelpers.isMenuKey(keyCode)) {
                                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                                    mOnHeaderLongPressedListener.onHeaderLongPressed(
                                            (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                            (Row) viewHolder.getItem());
                                }
                            }
                        }

                        return false; // enable navigation events
                    });

                    if (wrapper != null) {
                        viewHolder.itemView.addOnLayoutChangeListener(layoutChangeListener);
                    } else {
                        headerView.addOnLayoutChangeListener(layoutChangeListener);
                    }
                }

            };
}
