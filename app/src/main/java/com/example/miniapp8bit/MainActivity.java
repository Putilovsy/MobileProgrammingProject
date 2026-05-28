package com.example.miniapp8bit;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import android.widget.ViewFlipper;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private ViewFlipper viewFlipper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewFlipper = findViewById(R.id.viewFlipper);
        Button btnPrev = findViewById(R.id.btnPrev);
        Button btnNext = findViewById(R.id.btnNext);
        Button btnPlay = findViewById(R.id.btnPlay);

        btnPrev.setOnClickListener(v -> {
            viewFlipper.setInAnimation(this, R.anim.slide_in_left);
            viewFlipper.setOutAnimation(this, R.anim.slide_out_right);
            viewFlipper.showPrevious();
        });

        btnNext.setOnClickListener(v -> {
            viewFlipper.setInAnimation(this, R.anim.slide_in_right);
            viewFlipper.setOutAnimation(this, R.anim.slide_out_left);
            viewFlipper.showNext();
        });

        btnPlay.setOnClickListener(v -> {
            int displayedChild = viewFlipper.getDisplayedChild();
            if (displayedChild == 0) {
                // Retro Racing
                Intent intent = new Intent(MainActivity.this, RetroRacingActivity.class);
                startActivity(intent);
            } else if (displayedChild == 1) {
                // Space Shooter
                Intent intent = new Intent(MainActivity.this, SpaceShooterActivity.class);
                startActivity(intent);
            } else if (displayedChild == 2) {
                // Snake
                Intent intent = new Intent(MainActivity.this, SnakeActivity.class);
                startActivity(intent);
            } else if (displayedChild == 3) {
                // Tic Tac Toe
                Intent intent = new Intent(MainActivity.this, TicTacToeActivity.class);
                startActivity(intent);
            } else {
                Toast.makeText(this, "В разработке!", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
