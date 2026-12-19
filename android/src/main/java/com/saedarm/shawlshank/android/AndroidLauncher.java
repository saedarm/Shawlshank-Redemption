package com.saedarm.shawlshank.android;

import android.os.Bundle;
import android.view.Display;
import android.view.WindowManager;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.saedarm.shawlshank.Shawlshank;

public class AndroidLauncher extends AndroidApplication {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        useFastestRefresh();
        AndroidApplicationConfiguration c = new AndroidApplicationConfiguration();
        c.useImmersiveMode = true;
        c.useAccelerometer = false;
        c.useCompass = false;
        c.numSamples = 4;
        initialize(new Shawlshank(), c);
    }

    /** Samsung phones often hold games at 60 Hz unless they ask for more. */
    private void useFastestRefresh() {
        Display d = getWindowManager().getDefaultDisplay();
        Display.Mode now = d.getMode(), best = now;
        for (Display.Mode m : d.getSupportedModes())
            if (m.getPhysicalWidth() == now.getPhysicalWidth() && m.getPhysicalHeight() == now.getPhysicalHeight()
                && m.getRefreshRate() > best.getRefreshRate()) best = m;
        WindowManager.LayoutParams p = getWindow().getAttributes();
        p.preferredDisplayModeId = best.getModeId();
        getWindow().setAttributes(p);
    }
}
