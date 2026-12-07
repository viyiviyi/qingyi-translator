package com.dsh.translator;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class MainActivity extends Activity {
    public static final String EXTRA_TEXT = "com.dsh.translator.EXTRA_TEXT";
    private TranslatorScreen screen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        screen = new TranslatorScreen(this, findViewById(R.id.root), false);
        screen.start();
        String incoming = textFromIntent(getIntent());
        if (incoming != null) screen.openWithText(incoming);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (screen != null) screen.resume();
    }

    @Override
    protected void onPause() {
        if (screen != null) screen.pause();
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String incoming = textFromIntent(intent);
        if (incoming != null && screen != null) screen.openWithText(incoming);
    }

    @Override
    protected void onDestroy() {
        if (screen != null) screen.destroy();
        super.onDestroy();
    }

    private String textFromIntent(Intent intent) {
        if (intent == null) return null;
        CharSequence text = intent.getCharSequenceExtra(EXTRA_TEXT);
        if (text == null && Intent.ACTION_PROCESS_TEXT.equals(intent.getAction())) {
            text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        }
        String value = text == null ? null : text.toString().trim();
        if (value == null || value.isEmpty()) return null;
        intent.removeExtra(EXTRA_TEXT);
        return value;
    }
}
