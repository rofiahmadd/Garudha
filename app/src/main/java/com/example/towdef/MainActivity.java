package com.example.towdef;

import android.app.Activity;
import android.os.Bundle;

public class MainActivity extends Activity {
    GameView gameView;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        gameView = new GameView(this);
        setContentView(gameView);
    }
    @Override
    protected void onPause() {
        super.onPause();
        if (gameView != null) gameView.saveProgressPublic();
    }
    @Override
    protected void onDestroy() {
        if (gameView != null) gameView.saveProgressPublic();
        super.onDestroy();
    }
}
