
package com.schoolapp;

import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.PermissionRequest;
import android.webkit.WebResourceRequest;
import android.content.pm.PackageManager;
import android.widget.Toast;

public class MainActivity extends Activity {

    private WebView webView;
    private static final String WORKER_URL =
        "https://school-app-link.rusdrill687.workers.dev/current-url";

    private PermissionRequest pendingRequest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setMediaPlaybackRequiresUserGesture(false);

        webView.setWebViewClient(new WebViewClient());

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    pendingRequest = request;

                    if (checkSelfPermission(Manifest.permission.CAMERA)
                            == PackageManager.PERMISSION_GRANTED) {
                        request.grant(request.getResources());
                    } else {
                        requestPermissions(
                            new String[]{Manifest.permission.CAMERA}, 100
                        );
                    }
                });
            }
        });

        openCurrentSchoolApp();
    }

    private void openCurrentSchoolApp() {
        new Thread(() -> {
            try {
                java.net.URL url = new java.net.URL(WORKER_URL);
                java.net.HttpURLConnection connection =
                    (java.net.HttpURLConnection) url.openConnection();

                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                java.io.BufferedReader reader =
                    new java.io.BufferedReader(
                        new java.io.InputStreamReader(
                            connection.getInputStream()
                        )
                    );

                StringBuilder result = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }

                reader.close();
                connection.disconnect();

                org.json.JSONObject data =
                    new org.json.JSONObject(result.toString());

                String appUrl = data.optString("url", "");

                if (appUrl.isEmpty() ||
                    !appUrl.matches("https://[a-zA-Z0-9-]+\\.trycloudflare\\.com/?")) {
                    throw new Exception("School App URL haipatikani.");
                }

                runOnUiThread(() -> webView.loadUrl(appUrl));

            } catch (Exception e) {
                runOnUiThread(() ->
                    Toast.makeText(
                        this,
                        "Imeshindwa kupata School App URL. Hakikisha PC na internet vipo.",
                        Toast.LENGTH_LONG
                    ).show()
                );
            }
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] grantResults
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        );

        if (requestCode == 100 && pendingRequest != null) {
            if (grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                pendingRequest.grant(pendingRequest.getResources());
            } else {
                pendingRequest.deny();
            }
            pendingRequest = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
