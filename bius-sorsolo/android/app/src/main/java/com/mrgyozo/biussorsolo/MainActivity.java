package com.mrgyozo.biussorsolo;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.webkit.WebViewAssetLoader;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Bius sorsoló: a sorsoló oldal (assets/index.html) egy WebView-ban fut.
 * Az oldal két dolgot kér a telefontól a "Android" nevű hídon keresztül:
 *  - kepOlvasas(): képernyőképek kiválasztása és szövegfelismerés (ML Kit, internet nélkül)
 *  - masol(szoveg): szöveg a vágólapra
 */
public class MainActivity extends ComponentActivity {

    private static final String KEZDOLAP = "https://appassets.androidplatform.net/assets/index.html";

    private WebView web;
    private ActivityResultLauncher<PickVisualMediaRequest> kepValaszto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);          // a névlista és a napló mentése
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);

        final WebViewAssetLoader betolto = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return betolto.shouldInterceptRequest(request.getUrl());
            }
        });

        web.addJavascriptInterface(new Hid(), "Android");

        kepValaszto = registerForActivityResult(
                new ActivityResultContracts.PickMultipleVisualMedia(30),
                this::kepekKivalasztva);

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl(KEZDOLAP);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    /** Amit az oldal JavaScriptből hívhat. */
    private class Hid {
        @JavascriptInterface
        public void kepOlvasas() {
            runOnUiThread(() -> kepValaszto.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build()));
        }

        @JavascriptInterface
        public void masol(String szoveg) {
            runOnUiThread(() -> {
                ClipboardManager cm = getSystemService(ClipboardManager.class);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Résztvevők", szoveg));
            });
        }
    }

    private void kepekKivalasztva(List<Uri> kepek) {
        if (kepek == null || kepek.isEmpty()) {
            js("ocrKesz(null)");
            return;
        }
        TextRecognizer felismero = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        olvas(felismero, kepek, 0, new StringBuilder());
    }

    /** A képeket egymás után olvassa be; a sorokat fentről lefelé rendezi. */
    private void olvas(TextRecognizer felismero, List<Uri> kepek, int i, StringBuilder osszes) {
        if (i >= kepek.size()) {
            felismero.close();
            String szoveg = JSONObject.quote(osszes.toString())
                    .replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
            js("ocrKesz(" + szoveg + ")");
            return;
        }
        js("ocrAllapot(" + (i + 1) + "," + kepek.size() + ")");

        InputImage kep;
        try {
            kep = InputImage.fromFilePath(this, kepek.get(i));
        } catch (Exception e) {
            olvas(felismero, kepek, i + 1, osszes);
            return;
        }

        felismero.process(kep)
                .addOnSuccessListener(eredmeny -> {
                    List<Text.Line> sorok = new ArrayList<>();
                    for (Text.TextBlock blokk : eredmeny.getTextBlocks()) sorok.addAll(blokk.getLines());
                    sorok.sort((a, b) -> Integer.compare(teteje(a), teteje(b)));
                    if (osszes.length() > 0) osszes.append("\n@@KEP@@\n");
                    for (Text.Line sor : sorok) osszes.append(sor.getText()).append('\n');
                    olvas(felismero, kepek, i + 1, osszes);
                })
                .addOnFailureListener(e -> olvas(felismero, kepek, i + 1, osszes));
    }

    private static int teteje(Text.Line sor) {
        Rect r = sor.getBoundingBox();
        return r == null ? 0 : r.top;
    }

    private void js(String kod) {
        web.post(() -> web.evaluateJavascript(kod, null));
    }
}
