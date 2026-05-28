package com.example.miniapp8bit;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class TicTacToeActivity extends AppCompatActivity {

    private TicTacToeView ticTacToeView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ticTacToeView = new TicTacToeView(this);
        setContentView(ticTacToeView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ticTacToeView.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        ticTacToeView.pause();
    }
}

