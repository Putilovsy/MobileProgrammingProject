package com.example.miniapp8bit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class SnakeView extends SurfaceView implements Runnable {

    private Thread gameThread;
    private boolean isPlaying;
    private SurfaceHolder surfaceHolder;
    private Paint paint;
    private int screenWidth, screenHeight;

    private android.graphics.Bitmap pixelBitmap;
    private Canvas pixelCanvas;
    private Paint pixelPaint;
    private static final int PIXEL_SCALE = 4;

    private int cellSize;
    private int gridWidth, gridHeight;
    private int boardYOffset;

    private List<Point> snake;
    private Point food;

    private static class Bomb {
        Point pos;
        boolean isTemp;
        Bomb(Point p, boolean t) {
            this.pos = p;
            this.isTemp = t;
        }
    }
    private List<Bomb> bombs = new ArrayList<>();
    private float bombSpawnChance = 0.20f;
    private final float BOMB_CHANCE_INCREMENT = 0.15f;

    private enum Direction { UP, DOWN, LEFT, RIGHT }
    private Direction currentDirection = Direction.RIGHT;
    private Direction nextDirection = Direction.RIGHT;

    private enum FoodType { APPLE, CHERRY, WATERMELON }
    private FoodType currentFoodType = FoodType.APPLE;

    private int score = 0;
    private boolean isGameOver = false;
    private long lastMoveTime = 0;
    private long moveDelay = 150; // скорость змейки

    private boolean isExploding = false;
    private long explosionStartTime = 0;
    private Point explosionPoint = null;

    private Random random = new Random();

    // Спрайты
    private android.graphics.Bitmap spriteApple, spriteCherry, spriteWatermelon, spriteBomb, spriteSnakeHead, spriteSnakeBody, spriteExplosion;

    public SnakeView(Context context) {
        super(context);
        surfaceHolder = getHolder();
        paint = new Paint();
        paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD));
        snake = new ArrayList<>();
    }

    private void initSprites() {
        if (spriteApple != null) return;

        java.util.Map<Character, Integer> pal = new java.util.HashMap<>();
        pal.put('R', Color.parseColor("#BF616A"));
        pal.put('G', Color.parseColor("#A3BE8C"));
        pal.put('D', Color.parseColor("#4C566A"));
        pal.put('B', Color.parseColor("#2E3440"));
        pal.put('Y', Color.parseColor("#EBCB8B"));
        pal.put('W', Color.parseColor("#ECEFF4"));
        pal.put('O', Color.parseColor("#D08770"));

        spriteApple = createRetroSprite(new String[]{
            "..G.....",
            "...G....",
            ".RRRRRR.",
            "RRRWRRRR",
            "RRRRRRRR",
            "RRRRRRRR",
            ".RRRRRR.",
            "..RRRR.."
        }, pal);

        spriteCherry = createRetroSprite(new String[]{
            "....G...",
            "...G.G..",
            "..G...G.",
            ".RR...RR",
            "RRW..RRW",
            "RRR..RRR",
            ".RR...RR",
            "........"
        }, pal);

        spriteWatermelon = createRetroSprite(new String[]{
            "........",
            "........",
            ".GGGGGG.",
            "G......G",
            "G.R.R..G",
            ".GRRRRG.",
            "..GGGG..",
            "........"
        }, pal);

        spriteBomb = createRetroSprite(new String[]{
            ".....O..",
            "....D...",
            "..DDDD..",
            ".DWDWDW.",
            ".DDDDDD.",
            ".DWDWDW.",
            "..DDDD..",
            "........"
        }, pal);

        spriteSnakeHead = createRetroSprite(new String[]{
            ".GGGGGG.",
            "GGGGGGGG",
            "GGWWGGWW",
            "GGWWGGWW",
            "GGGGGGGG",
            "GGDDDDGG",
            "GGGGGGGG",
            ".GGGGGG."
        }, pal);

        spriteSnakeBody = createRetroSprite(new String[]{
            ".GGGGGG.",
            "G......G",
            "G.GGGG.G",
            "G.GGGG.G",
            "G.GGGG.G",
            "G.GGGG.G",
            "G......G",
            ".GGGGGG."
        }, pal);

        spriteExplosion = createRetroSprite(new String[]{
            "O..OO..O",
            ".O.YY.O.",
            "..YYYY..",
            "OYYWWYYO",
            "OYYWWYYO",
            "..YYYY..",
            ".O.YY.O.",
            "O..OO..O"
        }, pal);
    }

    private android.graphics.Bitmap createRetroSprite(String[] pattern, java.util.Map<Character, Integer> colors) {
        int width = pattern[0].length();
        int height = pattern.length;
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = pattern[y].charAt(x);
                if (colors.containsKey(c)) {
                    bmp.setPixel(x, y, colors.get(c));
                } else {
                    bmp.setPixel(x, y, Color.TRANSPARENT);
                }
            }
        }
        return bmp;
    }

    private boolean isBombAt(Point p) {
        for (Bomb b : bombs) {
            if (b.pos.equals(p)) return true;
        }
        return false;
    }

    private void initGame() {
        gridWidth = 20;
        gridHeight = 20;
        cellSize = (screenWidth - 40) / gridWidth;
        boardYOffset = (screenHeight - (cellSize * gridHeight)) / 2;

        snake.clear();
        bombs.clear();
        bombSpawnChance = 0.20f;

        int startX = gridWidth / 2;
        int startY = gridHeight / 2;

        snake.add(new Point(startX, startY));
        snake.add(new Point(startX - 1, startY));
        snake.add(new Point(startX - 2, startY));

        currentDirection = Direction.RIGHT;
        nextDirection = Direction.RIGHT;

        score = 0;
        isGameOver = false;
        isExploding = false;
        moveDelay = 150;

        initSprites();
        spawnFood();
    }

    private void spawnFood() {
        while (true) {
            int x = random.nextInt(gridWidth);
            int y = random.nextInt(gridHeight);
            Point p = new Point(x, y);

            if (!snake.contains(p) && !isBombAt(p)) {
                food = p;
                break;
            }
        }

        int rand = random.nextInt(3);
        if (rand == 0) currentFoodType = FoodType.APPLE;
        else if (rand == 1) currentFoodType = FoodType.CHERRY;
        else currentFoodType = FoodType.WATERMELON;
    }

    private void spawnBomb(boolean isTemp) {
        while (true) {
            int x = random.nextInt(gridWidth);
            int y = random.nextInt(gridHeight);
            Point p = new Point(x, y);

            if (!snake.contains(p) && !p.equals(food) && !isBombAt(p)) {
                bombs.add(new Bomb(p, isTemp));
                break;
            }
        }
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
        if (screenWidth == 0 || isGameOver) return;

        if (isExploding) {
            if (System.currentTimeMillis() - explosionStartTime > 1000) {
                isGameOver = true;
                isExploding = false;
            }
            return;
        }

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastMoveTime < moveDelay) {
            return;
        }

        lastMoveTime = currentTime;
        currentDirection = nextDirection;

        Point head = snake.get(0);
        Point nextPoint = new Point(head);

        switch (currentDirection) {
            case UP: nextPoint.y--; break;
            case DOWN: nextPoint.y++; break;
            case LEFT: nextPoint.x--; break;
            case RIGHT: nextPoint.x++; break;
        }

        // Прохождение сквозь стены
        if (nextPoint.x < 0) nextPoint.x = gridWidth - 1;
        if (nextPoint.x >= gridWidth) nextPoint.x = 0;
        if (nextPoint.y < 0) nextPoint.y = gridHeight - 1;
        if (nextPoint.y >= gridHeight) nextPoint.y = 0;

        // Коллизия со змейкой
        if (snake.contains(nextPoint)) {
            isGameOver = true;
            return;
        }

        // Коллизия с бомбами
        if (isBombAt(nextPoint)) {
            isExploding = true;
            explosionStartTime = System.currentTimeMillis();
            explosionPoint = nextPoint;
            return;
        }

        snake.add(0, nextPoint);

        // Поедание еды
        if (nextPoint.equals(food)) {
            score += 10;
            if (moveDelay > 50) {
                moveDelay -= 5;
            }

            // Очищаем временные бомбы
            Iterator<Bomb> it = bombs.iterator();
            while(it.hasNext()) {
                if (it.next().isTemp) {
                    it.remove();
                }
            }

            spawnFood();
            
            // Логика спавна новых бомб
            if (random.nextFloat() < bombSpawnChance) {
                bombSpawnChance = 0.20f; // Сброс шанса
                
                float randMulti = random.nextFloat();
                int count = 1;
                boolean temp = false;
                
                if (randMulti < 0.20f) { // 20% шанс на 3 бомбы
                    count = 3;
                    temp = true;
                } else if (randMulti < 0.50f) { // 30% шанс на 2 бомбы
                    count = 2;
                    temp = true;
                } else {
                    Iterator<Bomb> bIt = bombs.iterator();
                    while(bIt.hasNext()) {
                        if (!bIt.next().isTemp) bIt.remove();
                    }
                }
                
                for(int i=0; i<count; i++) {
                    spawnBomb(temp);
                }
            } else {
                bombSpawnChance += BOMB_CHANCE_INCREMENT; // Увеличиваем шанс
            }
        } else {
            snake.remove(snake.size() - 1);
        }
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
                pixelPaint.setFilterBitmap(false);
                pixelPaint.setAntiAlias(false);
                
                initGame();
            }

            paint.setAntiAlias(false);
            Canvas canvas = pixelCanvas;

            // Фон
            canvas.drawColor(Color.parseColor("#2E3440"));

            int offsetX = 20;

            // Рамка вокруг поля
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(8);
            paint.setColor(Color.parseColor("#81A1C1"));
            canvas.drawRoundRect(offsetX - 4, boardYOffset - 4, offsetX + (cellSize * gridWidth) + 4, boardYOffset + (cellSize * gridHeight) + 4, 10, 10, paint);
            paint.setStyle(Paint.Style.FILL);

            Rect srcRect = new Rect(0, 0, 8, 8); // Спрайты 8x8

            // Отрисовка еды
            Rect dstFood = new Rect(offsetX + food.x * cellSize, boardYOffset + food.y * cellSize, offsetX + (food.x + 1) * cellSize, boardYOffset + (food.y + 1) * cellSize);
            android.graphics.Bitmap currentFoodBmp = spriteApple;
            if (currentFoodType == FoodType.CHERRY) currentFoodBmp = spriteCherry;
            else if (currentFoodType == FoodType.WATERMELON) currentFoodBmp = spriteWatermelon;
            canvas.drawBitmap(currentFoodBmp, srcRect, dstFood, paint);

            // Отрисовка бомб
            for (Bomb b : bombs) {
                Rect dstBomb = new Rect(offsetX + b.pos.x * cellSize, boardYOffset + b.pos.y * cellSize, offsetX + (b.pos.x + 1) * cellSize, boardYOffset + (b.pos.y + 1) * cellSize);
                canvas.drawBitmap(spriteBomb, srcRect, dstBomb, paint);
            }

            // Отрисовка змейки
            for (int i = 0; i < snake.size(); i++) {
                Point p = snake.get(i);
                Rect dstSnake = new Rect(offsetX + p.x * cellSize, boardYOffset + p.y * cellSize, offsetX + (p.x + 1) * cellSize, boardYOffset + (p.y + 1) * cellSize);
                
                if (i == 0) {
                    canvas.drawBitmap(spriteSnakeHead, srcRect, dstSnake, paint);
                } else {
                    canvas.drawBitmap(spriteSnakeBody, srcRect, dstSnake, paint);
                }
            }

            // Отрисовка взрыва
            if (isExploding && explosionPoint != null) {
                long elapsed = System.currentTimeMillis() - explosionStartTime;
                if ((elapsed / 100) % 2 == 0) {
                    Rect dstExplosion = new Rect(offsetX + explosionPoint.x * cellSize, boardYOffset + explosionPoint.y * cellSize, offsetX + (explosionPoint.x + 1) * cellSize, boardYOffset + (explosionPoint.y + 1) * cellSize);
                    dstExplosion.inset(-cellSize, -cellSize); // Увеличиваем размер
                    canvas.drawBitmap(spriteExplosion, srcRect, dstExplosion, paint);
                }
            }

            // Кнопка назад (контейнер + текст)
            paint.setColor(Color.parseColor("#434C5E"));
            canvas.drawRoundRect(20, 60, 220, 160, 20, 20, paint);
            paint.setColor(Color.parseColor("#ECEFF4"));
            paint.setTextSize(60);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("\u25C0", 120, 130, paint);
            paint.setTextAlign(Paint.Align.LEFT);

            // Отрисовка очков
            paint.setColor(Color.parseColor("#ECEFF4"));
            paint.setTextSize(60);
            canvas.drawText("Score: " + score, 250, 130, paint);

            // Отрисовка крестовины (D-Pad) внизу экрана
            paint.setColor(Color.parseColor("#434C5E"));
            int btnSize = screenWidth / 6;
            int cx = screenWidth / 2;
            int cy = screenHeight - btnSize * 2 - 80;

            canvas.drawRoundRect(cx - btnSize/2f + 5, cy - btnSize + 5, cx + btnSize/2f - 5, cy - 5, 20, 20, paint); // Вверх
            canvas.drawRoundRect(cx - btnSize/2f + 5, cy + btnSize + 5, cx + btnSize/2f - 5, cy + btnSize*2 - 5, 20, 20, paint); // Вниз
            canvas.drawRoundRect(cx - btnSize*1.5f + 5, cy + 5, cx - btnSize/2f - 5, cy + btnSize - 5, 20, 20, paint); // Влево
            canvas.drawRoundRect(cx + btnSize/2f + 5, cy + 5, cx + btnSize*1.5f - 5, cy + btnSize - 5, 20, 20, paint); // Вправо

            paint.setColor(Color.parseColor("#ECEFF4"));
            paint.setTextSize(btnSize / 2f);
            paint.setTextAlign(Paint.Align.CENTER);
            float textOffset = (paint.descent() + paint.ascent()) / 2;
            
            canvas.drawText("▲", cx, cy - btnSize/2f - textOffset, paint);
            canvas.drawText("▼", cx, cy + btnSize*1.5f - textOffset, paint);
            canvas.drawText("◀", cx - btnSize, cy + btnSize/2f - textOffset, paint);
            canvas.drawText("▶", cx + btnSize, cy + btnSize/2f - textOffset, paint);
            paint.setTextAlign(Paint.Align.LEFT);

            if (isGameOver) {
                paint.setColor(Color.parseColor("#BF616A"));
                paint.setTextSize(100);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("GAME OVER", screenWidth / 2f, screenHeight / 2f, paint);
                paint.setColor(Color.parseColor("#ECEFF4"));
                paint.setTextSize(50);
                canvas.drawText("Tap to restart", screenWidth / 2f, screenHeight / 2f + 100, paint);
                paint.setTextAlign(Paint.Align.LEFT);
            }

            android.graphics.Matrix matrix = new android.graphics.Matrix();
            matrix.setScale(PIXEL_SCALE, PIXEL_SCALE);
            realCanvas.drawBitmap(pixelBitmap, matrix, pixelPaint);

            surfaceHolder.unlockCanvasAndPost(realCanvas);
        }
    }

    private void sleep() {
        try {
            Thread.sleep(16);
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
            if (gameThread != null) {
                gameThread.join();
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            // Кнопка назад
            if (x < 220 && y < 160) {
                if (getContext() instanceof android.app.Activity) {
                    ((android.app.Activity) getContext()).finish();
                }
                return true;
            }

            if (isGameOver) {
                initGame();
                return true;
            }

            int btnSize = screenWidth / 6;
            int cx = screenWidth / 2;
            int cy = screenHeight - btnSize * 2 - 80;

            if (x > cx - btnSize/2f && x < cx + btnSize/2f && y > cy - btnSize && y < cy) {
                if (currentDirection != Direction.DOWN) nextDirection = Direction.UP;
            } else if (x > cx - btnSize/2f && x < cx + btnSize/2f && y > cy + btnSize && y < cy + btnSize*2) {
                if (currentDirection != Direction.UP) nextDirection = Direction.DOWN;
            } else if (x > cx - btnSize*1.5f && x < cx - btnSize/2f && y > cy && y < cy + btnSize) {
                if (currentDirection != Direction.RIGHT) nextDirection = Direction.LEFT;
            } else if (x > cx + btnSize/2f && x < cx + btnSize*1.5f && y > cy && y < cy + btnSize) {
                if (currentDirection != Direction.LEFT) nextDirection = Direction.RIGHT;
            }
        }
        return true;
    }
}