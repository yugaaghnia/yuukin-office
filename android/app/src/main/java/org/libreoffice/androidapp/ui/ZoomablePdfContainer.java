/* -*- tab-width: 4; indent-tabs-mode: nil; c-basic-offset: 4 -*- */
/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.libreoffice.androidapp.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Lightweight pinch-to-zoom and pan container wrapping the Fast-PDF RecyclerView.
 */
public class ZoomablePdfContainer extends FrameLayout {

    private static final float MIN_SCALE = 1.0f;
    private static final float MAX_SCALE = 4.0f;

    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

    private float scaleFactor = 1.0f;
    private float translateX = 0f;
    private float lastTouchX = 0f;
    private boolean isDragging = false;

    public ZoomablePdfContainer(@NonNull Context context) {
        this(context, null);
    }

    public ZoomablePdfContainer(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ZoomablePdfContainer(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                float next = scaleFactor * detector.getScaleFactor();
                scaleFactor = Math.max(MIN_SCALE, Math.min(next, MAX_SCALE));
                applyTransform();
                return true;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(@NonNull MotionEvent e) {
                if (scaleFactor > 1.05f) {
                    scaleFactor = 1.0f;
                    translateX = 0f;
                } else {
                    scaleFactor = 2.0f;
                }
                applyTransform();
                return true;
            }
        });
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        scaleDetector.onTouchEvent(ev);
        gestureDetector.onTouchEvent(ev);

        if (scaleFactor > 1.01f && !scaleDetector.isInProgress()) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastTouchX = ev.getX();
                    isDragging = true;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (isDragging && ev.getPointerCount() == 1) {
                        float dx = ev.getX() - lastTouchX;
                        translateX += dx;
                        lastTouchX = ev.getX();
                        applyTransform();
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    isDragging = false;
                    break;
            }
        } else {
            isDragging = false;
        }

        return super.dispatchTouchEvent(ev);
    }

    private void applyTransform() {
        if (getChildCount() == 0)
            return;
        View child = getChildAt(0);
        float maxDx = (getWidth() * (scaleFactor - 1.0f)) / 2.0f;
        if (scaleFactor <= 1.01f) {
            translateX = 0f;
        } else {
            translateX = Math.max(-maxDx, Math.min(translateX, maxDx));
        }
        child.setScaleX(scaleFactor);
        child.setScaleY(scaleFactor);
        child.setTranslationX(translateX);
    }
}
