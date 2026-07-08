package com.navkunj.ishqify;

import android.app.Application;
import android.util.Log;

import org.schabi.newpipe.extractor.NewPipe;

public class IshqifyApp extends Application {
    private static final String TAG = "IshqifyApp";

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            NewPipe.init(new NewPipeHttpDownloader());
        } catch (Throwable t) {
            Log.e(TAG, "NewPipe initialization failed", t);
        }
    }
}
