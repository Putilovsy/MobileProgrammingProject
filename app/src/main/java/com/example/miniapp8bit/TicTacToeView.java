package com.example.miniapp8bit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.List;

public class TicTacToeView extends SurfaceView implements Runnable {

    private Thread gameThread;
    private boolean isPlaying;
    private SurfaceHolder surfaceHolder;
    private Paint paint;
    private int screenWidth, screenHeight;

    // Пикселизация
    private android.graphics.Bitmap pixelBitmap;
    private Canvas pixelCanvas;
    private Paint pixelPaint;
    private static final int PIXEL_SCALE = 4; // Во сколько раз укрупняем пиксели

    private int cellSize;
    private int boardYOffset;

    // 0 = пусто, 1 = крестик, 2 = нолик
    private int[][] board = new int[3][3];
    private List<Point> xMoves = new ArrayList<>();
    private List<Point> oMoves = new ArrayList<>();

    private boolean isXTurn = true;
    private boolean isGameOver = false;
    private String winner = "";

    public TicTacToeView(Context context) {
        super(context);
        surfaceHolder = getHolder();
        paint = new Paint();
        paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD));
    }

    private void initGame() {
        board = new int[3][3];
        xMoves.clear();
        oMoves.clear();
        isXTurn = true;
        isGameOver = false;
        winner = "";
        
        cellSize = screenWidth / 3;
        boardYOffset = (screenHeight - screenWidth) / 2; // центрируем поле по вертикали
    }

    @Override
    public void run() {
        while (isPlaying) {
            update();
            draw();
            sleep();
        }
    }

    private void update() {
        // Логика завязана на кликах, тут в постоянном цикле ничего не нужно обновлять
    }

    private void draw() {
        if (surfaceHolder.getSurface().isValid()) {
            Canvas realCanvas = surfaceHolder.lockCanvas();

            if (screenWidth == 0) {
                screenWidth = realCanvas.getWidth();
                screenHeight = realCanvas.getHeight();
                
                int pWidth = screenWidth / PIXEL_SCALE;
                int pHeight = screenHeight / PIXEL_SCALE;
                pixelBitmap = android.graphics.Bitmap.createBitmap(pWidth, pHeight, android.graphics.Bitmap.Config.ARGB_8888);
                pixelCanvas = new Canvas(pixelBitmap);
                pixelCanvas.scale(1f / PIXEL_SCALE, 1f / PIXEL_SCALE);
                
                pixelPaint = new Paint();
                pixelPaint.setFilterBitmap(false); // Отключаем интерполяцию для четких пикселей
                pixelPaint.setAntiAlias(false);
                
                initGame();
            }

            // Отключаем сглаживание у основной кисти, чтобы получить жесткие "лесенки"
            paint.setAntiAlias(false);

            pixelCanvas.drawColor(Color.parseColor("#2E3440"));

            paint.setStyle(Paint.Style.FILL);
            paint.setStrokeWidth(0);

            // Кнопка назад (контейнер + текст)
            paint.setColor(Color.parseColor("#434C5E"));
            // Увеличили контейнер
            pixelCanvas.drawRoundRect(20, 60, 220, 160, 20, 20, paint);
            paint.setColor(Color.parseColor("#ECEFF4"));
            paint.setTextSize(60);
            paint.setTextAlign(Paint.Align.CENTER);
            // Используем цельный символ треугольника (◀)
            pixelCanvas.drawText("\u25C0", 120, 130, paint);

            // Текст хода
            if (!isGameOver) {
                paint.setColor(Color.parseColor("#3B4252"));
                // Поднимаем на 20px выше (до -30 вместо -10)
                pixelCanvas.drawRoundRect(screenWidth / 2f - 350, boardYOffset - 200, screenWidth / 2f + 350, boardYOffset - 30, 30, 30, paint);
                paint.setColor(isXTurn ? Color.parseColor("#A3BE8C") : Color.parseColor("#BF616A"));
                paint.setTextSize(55);
                pixelCanvas.drawText(isXTurn ? "ХОД: КРЕСТИК" : "ХОД: НОЛИК", screenWidth / 2f, boardYOffset - 95, paint);
            } else {
                paint.setColor(Color.parseColor("#3B4252"));
                // Game over тоже поднимаем, чтобы не налезал на поле (до -20 вместо +20)
                pixelCanvas.drawRoundRect(screenWidth / 2f - 450, boardYOffset - 280, screenWidth / 2f + 450, boardYOffset - 20, 30, 30, paint);
                paint.setColor(Color.parseColor("#BF616A"));
                paint.setTextSize(70);
                pixelCanvas.drawText("GAME OVER", screenWidth / 2f, boardYOffset - 160, paint);
                paint.setColor(Color.parseColor("#EBCB8B"));
                paint.setTextSize(55);
                pixelCanvas.drawText(winner, screenWidth / 2f, boardYOffset - 80, paint);

                paint.setColor(Color.parseColor("#434C5E"));
                // Опускаем тап ту рестарт на 20px ниже (начинается с +30 вместо +10)
                pixelCanvas.drawRoundRect(screenWidth / 2f - 400, boardYOffset + screenWidth + 30, screenWidth / 2f + 400, boardYOffset + screenWidth + 200, 30, 30, paint);
                paint.setColor(Color.parseColor("#ECEFF4"));
                paint.setTextSize(55);
                pixelCanvas.drawText("Tap to restart", screenWidth / 2f, boardYOffset + screenWidth + 135, paint);
            }

            // Рамка вокруг поля
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(16);
            paint.setColor(Color.parseColor("#81A1C1")); // Делаем светлее и контрастнее
            pixelCanvas.drawRoundRect(8, boardYOffset + 8, screenWidth - 8, boardYOffset + screenWidth - 8, 20, 20, paint);

            // Сетка поля
            paint.setStrokeWidth(12);
            for (int i = 1; i <= 2; i++) {
                // Вертикальные
                pixelCanvas.drawLine(i * cellSize, boardYOffset, i * cellSize, boardYOffset + screenWidth, paint);
                // Горизонтальные
                pixelCanvas.drawLine(0, boardYOffset + i * cellSize, screenWidth, boardYOffset + i * cellSize, paint);
            }

            // Фигуры
            for (int x = 0; x < 3; x++) {
                for (int y = 0; y < 3; y++) {
                    if (board[x][y] == 1) {
                        drawX(pixelCanvas, x, y);
                    } else if (board[x][y] == 2) {
                        drawO(pixelCanvas, x, y);
                    }
                }
            }

            // Рендерим пикселизированный буфер на реальный экран!
            android.graphics.Matrix matrix = new android.graphics.Matrix();
            matrix.setScale(PIXEL_SCALE, PIXEL_SCALE);
            realCanvas.drawBitmap(pixelBitmap, matrix, pixelPaint);

            surfaceHolder.unlockCanvasAndPost(realCanvas);
        }
    }

    private void drawX(Canvas canvas, int x, int y) {
        paint.setColor(Color.parseColor("#A3BE8C"));
        paint.setStyle(Paint.Style.STROKE);
        // Самый старый крестик будет полупрозрачным, так как он исчезнет следующим
        if (xMoves.size() == 3 && xMoves.get(0).x == x && xMoves.get(0).y == y) {
            paint.setAlpha(100);
        } else {
            paint.setAlpha(255);
        }

        int padding = cellSize / 4;
        int startX = x * cellSize + padding;
        int startY = boardYOffset + y * cellSize + padding;
        int endX = (x + 1) * cellSize - padding;
        int endY = boardYOffset + (y + 1) * cellSize - padding;
        
        canvas.drawLine(startX, startY, endX, endY, paint);
        canvas.drawLine(endX, startY, startX, endY, paint);
        paint.setAlpha(255);
    }

    private void drawO(Canvas canvas, int x, int y) {
        paint.setColor(Color.parseColor("#BF616A"));
        paint.setStyle(Paint.Style.STROKE);
        if (oMoves.size() == 3 && oMoves.get(0).x == x && oMoves.get(0).y == y) {
            paint.setAlpha(100);
        } else {
            paint.setAlpha(255);
        }

        int cx = x * cellSize + cellSize / 2;
        int cy = boardYOffset + y * cellSize + cellSize / 2;
        int radius = cellSize / 2 - cellSize / 4;
        
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setAlpha(255);
    }

    private void sleep() {
        try {
            Thread.sleep(30);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public void resume() {
        isPlaying = true;
        gameThread = new Thread(this);
        gameThread.start();
    }

    public void pause() {
        try {
            isPlaying = false;
            gameThread.join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    private void checkWin() {
        // Проверка победы (строки, столбцы, диагонали)
        for (int i = 0; i < 3; i++) {
            if (board[i][0] != 0 && board[i][0] == board[i][1] && board[i][1] == board[i][2]) {
                declareWinner(board[i][0]); return;
            }
            if (board[0][i] != 0 && board[0][i] == board[1][i] && board[1][i] == board[2][i]) {
                declareWinner(board[0][i]); return;
            }
        }
        if (board[0][0] != 0 && board[0][0] == board[1][1] && board[1][1] == board[2][2]) {
            declareWinner(board[0][0]); return;
        }
        if (board[2][0] != 0 && board[2][0] == board[1][1] && board[1][1] == board[0][2]) {
            declareWinner(board[2][0]); return;
        }
    }

    private void declareWinner(int player) {
        isGameOver = true;
        winner = player == 1 ? "КРЕСТИКИ ПОБЕДИЛИ!" : "НОЛИКИ ПОБЕДИЛИ!";
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float tx = event.getX();
            float ty = event.getY();

            // Кнопка назад
            if (tx < 200 && ty < 150) {
                if (getContext() instanceof android.app.Activity) {
                    ((android.app.Activity) getContext()).finish();
                }
                return true;
            }

            if (isGameOver) {
                initGame();
                return true;
            }

            if (ty >= boardYOffset && ty <= boardYOffset + screenWidth) {
                int cellX = (int) (tx / cellSize);
                int cellY = (int) ((ty - boardYOffset) / cellSize);

                if (cellX >= 0 && cellX < 3 && cellY >= 0 && cellY < 3) {
                    if (board[cellX][cellY] == 0) {
                        if (isXTurn) {
                            board[cellX][cellY] = 1;
                            xMoves.add(new Point(cellX, cellY));
                            // Очередь (удаляем первый крестик, если их больше 3)
                            if (xMoves.size() > 3) {
                                Point removed = xMoves.remove(0);
                                board[removed.x][removed.y] = 0;
                            }
                        } else {
                            board[cellX][cellY] = 2;
                            oMoves.add(new Point(cellX, cellY));
                            // Очередь (удаляем первый нолик, если их больше 3)
                            if (oMoves.size() > 3) {
                                Point removed = oMoves.remove(0);
                                board[removed.x][removed.y] = 0;
                            }
                        }
                        checkWin();
                        if (!isGameOver) {
                            isXTurn = !isXTurn;
                        }
                    }
                }
            }
        }
        return true;
    }
}

