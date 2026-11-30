package de.danoeh.antennapod.keitai;

import android.app.Application;

public class KeitaiApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        KeitaiClientConfigurator.initialize(this);
        KeitaiDiagnostics.init(this);
    }
}
