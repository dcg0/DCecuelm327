package org.cz.android.androbd.ui;

import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

import com.fr3ts0n.ecu.EcuDataPv;
import com.fr3ts0n.ecu.gui.androbd.R;
import com.fr3ts0n.ecu.prot.obd.ObdProt;
import com.fr3ts0n.pvs.PvChangeEvent;
import com.fr3ts0n.pvs.PvChangeListener;
import com.fr3ts0n.pvs.PvList;

import org.json.JSONObject;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DashboardActivity extends AppCompatActivity implements PvChangeListener {

    private WebView webView;
    private volatile PvList watchedPvs;
    private volatile boolean active;
    private volatile boolean pageReady;
    private final Map<String, DashboardValue> latestValues = new ConcurrentHashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard_webview);

        webView = findViewById(R.id.dashboardWebView);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                pageReady = true;
                if (active) {
                    for (Map.Entry<String, DashboardValue> entry : latestValues.entrySet()) {
                        renderValue(entry.getKey(), entry.getValue());
                    }
                }
            }
        });
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onResume() {
        super.onResume();
        active = true;
        watchedPvs = ObdProt.PidPvs;
        watchedPvs.addPvChangeListener(this,
                PvChangeEvent.PV_ADDED | PvChangeEvent.PV_MODIFIED | PvChangeEvent.PV_CLEARED);

        synchronized (watchedPvs) {
            for (Object item : watchedPvs.values()) {
                if (item instanceof EcuDataPv) {
                    updateValue((EcuDataPv) item);
                }
            }
        }
    }

    @Override
    protected void onPause() {
        active = false;
        PvList currentPvs = watchedPvs;
        if (currentPvs != null) {
            currentPvs.removePvChangeListener(this);
            watchedPvs = null;
        }
        super.onPause();
    }

    @Override
    public void pvChanged(PvChangeEvent event) {
        PvList currentPvs = watchedPvs;
        if (!active || currentPvs == null || event.getSource() != currentPvs) {
            return;
        }

        if (!event.isChildEvent() && (event.getType() & PvChangeEvent.PV_CLEARED) != 0) {
            latestValues.clear();
            runOnUiThread(() -> {
                if (pageReady && webView != null) {
                    webView.evaluateJavascript("if(window.clearOBDData){window.clearOBDData();}", null);
                }
            });
            return;
        }

        Object changedValue = event.getValue();
        if (changedValue instanceof EcuDataPv) {
            updateValue((EcuDataPv) changedValue);
        } else if (changedValue instanceof Object[]) {
            for (Object item : (Object[]) changedValue) {
                if (item instanceof EcuDataPv) {
                    updateValue((EcuDataPv) item);
                }
            }
        }
    }

    private void updateValue(EcuDataPv pv) {
        String pid;
        DashboardValue value;
        synchronized (pv) {
            Object key = pv.getKeyValue();
            Object rawValue = pv.get(EcuDataPv.FID_VALUE);
            if (key == null || !(rawValue instanceof Number || rawValue instanceof CharSequence)) {
                return;
            }

            Object description = pv.get(EcuDataPv.FID_DESCRIPT);
            String label = description instanceof CharSequence
                    ? description.toString()
                    : String.valueOf(key);
            String units = pv.getUnits();
            if (units != null && !units.trim().isEmpty()) {
                label = label + " · " + units;
            }
            pid = String.valueOf(key);
            value = new DashboardValue(String.valueOf(rawValue), label);
        }

        latestValues.put(pid, value);
        if (pageReady) {
            runOnUiThread(() -> renderValue(pid, value));
        }
    }

    private void renderValue(String pid, DashboardValue value) {
        if (!active || !pageReady || webView == null) {
            return;
        }
        String javascript = "if(window.updateOBDData){window.updateOBDData("
                + JSONObject.quote(pid) + ","
                + JSONObject.quote(value.value) + ","
                + JSONObject.quote(value.label) + ");}";
        webView.evaluateJavascript(javascript, null);
    }

    private static final class DashboardValue {
        private final String value;
        private final String label;

        private DashboardValue(String value, String label) {
            this.value = value;
            this.label = label;
        }
    }
}
