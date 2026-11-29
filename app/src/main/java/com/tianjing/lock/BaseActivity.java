package com.tianjing.lock;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;

public class BaseActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
    }

    /**
     * Android 15 强制 edge-to-edge：给根视图补上状态栏和导航栏的高度。
     */
    protected void applyInsets(final View root) {
        final int left = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int right = root.getPaddingRight();
        final int bottom = root.getPaddingBottom();
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets ins) {
                int t = 0;
                int b = 0;
                if (Build.VERSION.SDK_INT >= 30) {
                    Insets i = ins.getInsets(WindowInsets.Type.systemBars());
                    t = i.top;
                    b = i.bottom;
                } else {
                    t = ins.getSystemWindowInsetTop();
                    b = ins.getSystemWindowInsetBottom();
                }
                v.setPadding(left, top + t, right, bottom + b);
                return ins;
            }
        });
        root.requestApplyInsets();
    }
}
