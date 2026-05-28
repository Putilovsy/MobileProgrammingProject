package com.example.miniapp8bit;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class SpaceShooterActivity extends AppCompatActivity {

    private SpaceShooterView spaceShooterView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        spaceShooterView = new SpaceShooterView(this);
        setContentView(spaceShooterView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        spaceShooterView.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        spaceShooterView.pause();
    }
}

