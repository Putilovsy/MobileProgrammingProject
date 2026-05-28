package com.example.miniapp8bit;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class RetroRacingActivity extends AppCompatActivity {

    private GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Создаем наш GameView и устанавливаем его как содержимое экрана
        gameView = new GameView(this);
        setContentView(gameView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        gameView.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameView.pause();
    }
}

