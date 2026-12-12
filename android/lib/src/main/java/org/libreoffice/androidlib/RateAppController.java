/* -*- tab-width: 4; indent-tabs-mode: nil; c-basic-offset: 4 -*- */
/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package org.libreoffice.androidlib;

import android.annotation.SuppressLint;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.view.MotionEvent;
import android.view.View;
import android.widget.RatingBar;

import androidx.appcompat.app.AlertDialog;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Class to take care of reminding user that it is a good idea to rate the app. */
public class RateAppController {
    private static String RATE_ASK_COUNTER_KEY = "RATE_ASK_COUNTER";
    private static String RATE_COUNTER_LAST_UPDATE_KEY = "RATE_COUNTER_LAST_UPDATE_DATE";
    private static String RATE_ALREADY_RATED_KEY = "RATE_ALREADY_RATED";

    private LOActivity mActivity;

    RateAppController(LOActivity activity) {
        this.mActivity = activity;
    }

    /** Opens up the app page in Google Play. */
    private void openInGooglePlay() {
        String marketUri = String.format("market://details?id=%1$s", mActivity.getPackageName());
        String webUri = String.format("https://play.google.com/store/apps/details?id=%1$s", mActivity.getPackageName());

        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(marketUri));
        if (mActivity.getPackageManager().queryIntentActivities(intent, 0).size() <= 0) {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(webUri));
            if (mActivity.getPackageManager().queryIntentActivities(intent, 0).size() <= 0) {
                intent = null;
            }
        }

        if (intent != null) {
            mActivity.getPrefs().edit().putBoolean(RATE_ALREADY_RATED_KEY, true).apply();
            mActivity.startActivity(intent);
        }
    }

    /** Disabled for YuukinOffice offline private build. */
    public void askUserForRating() {
        // Rate Us / Google Play prompts are permanently disabled.
    }

    private boolean shouldAsk() {
        return false;
    }
}

/* vim:set shiftwidth=4 softtabstop=4 expandtab cinoptions=b1,g0,N-s cinkeys+=0=break: */
