package com.prismaglass.browser;

import android.content.Context;
import android.webkit.WebView;

/** WebView que avisa del desplazamiento para compactar la pildora de cristal. */
public class BrowserWebView extends WebView {
    public interface ScrollListener {
        void onWebScroll(int dy, int scrollY);
    }

    private ScrollListener listener;
    private int lastY = 0;

    public BrowserWebView(Context context) {
        super(context);
    }

    public void setScrollListener(ScrollListener listener) {
        this.listener = listener;
    }

    @Override
    protected void onScrollChanged(int l, int t, int oldl, int oldt) {
        super.onScrollChanged(l, t, oldl, oldt);
        int dy = t - lastY;
        lastY = t;
        if (listener != null) listener.onWebScroll(dy, t);
    }
}
