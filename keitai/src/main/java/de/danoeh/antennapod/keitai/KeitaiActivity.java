package de.danoeh.antennapod.keitai;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

abstract class KeitaiActivity extends AppCompatActivity {
    private String appliedAppearance;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        appliedAppearance = KeitaiAppearance.signature(this);
        KeitaiAppearance.apply(this);
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!appliedAppearance.equals(KeitaiAppearance.signature(this))) {
            recreate();
        }
    }
}
