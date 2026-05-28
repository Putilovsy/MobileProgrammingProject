package com.example.miniapp8bit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import android.graphics.Rect;

public class GameView extends SurfaceView implements Runnable {

    private Thread gameThread;
    private boolean isPlaying;
    private SurfaceHolder surfaceHolder;
    private Paint paint;
    private int screenWidth, screenHeight;
    
    private android.graphics.Bitmap pixelBitmap;
    private Canvas pixelCanvas;
    private Paint pixelPaint;
    private static final int PIXEL_SCALE = 4;

    private int laneWidth;
    private int currentLane = 1; // 0 - левая полоса, 1 - центр, 2 - правая
    // Для препятствий
    private List<Enemy> enemies = new ArrayList<>();
    private int enemySpeed = 25; // Скорость падения препятствий
    private int distanceSinceLastSpawn = 0; // Счетчик расстояния между волнами

    // Новые переменные для визуальных улучшений и прогрессии
    private float lineOffsetY = 0; // Для эффекта скорости (дорожная разметка)
    private int invulnerabilityTimer = 0; // Таймер неуязвимости
    private final int I_FRAMES_DURATION = 60; // 60 кадров (~2 секунды при 30 FPS)

    // PRD счетчики для 3-х полос (то самое N)
    private int[] prdCounters = {1, 1, 1};
    private final float PRD_CONSTANT = 0.15f; // Базовый шанс 15%
    private Random random = new Random();
    // Свободное управление
    private boolean isTouching = false;
    private float touchX = 0;
    private float carSpeed = 25f; // Скорость движения по горизонтали

    // Для бонусов "Опасная езда"
    private List<BonusMessage> bonusMessages = new ArrayList<>();
    private int frameCount = 0;

    // Размеры и позиция (теперь вычисляем один раз в draw или инициализации)
    private float currentCarX = -1;
    private int carWidth, carHeight;

    // Игровая логика
    private int hp = 3;
    private int score = 0;
    private boolean isGameOver = false;

    public GameView(Context context) {
        super(context);
        surfaceHolder = getHolder();
        paint = new Paint();
        paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD));
        initSprites();
    }

    // Внутренний класс для препятствия
    private android.graphics.Bitmap spritePlayer, spriteEnemyCar, spriteMoto, spritePothole;

    private void initSprites() {
        if (spritePlayer != null) return;
        
        android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
        opts.inScaled = false;

        spritePlayer = android.graphics.BitmapFactory.decodeResource(getContext().getResources(), R.drawable.player_car, opts);
        spriteEnemyCar = android.graphics.BitmapFactory.decodeResource(getContext().getResources(), R.drawable.enemy_car, opts);
        spriteMoto = android.graphics.BitmapFactory.decodeResource(getContext().getResources(), R.drawable.enemy_moto, opts);
        spritePothole = android.graphics.BitmapFactory.decodeResource(getContext().getResources(), R.drawable.pothole, opts);
    }

    private static class Enemy {
        float x, y;
        int width, height;
        int type;
        boolean scoredBonus = false;

        public Enemy(float x, float y, int width, int height, int type) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.type = type;
        }
    }

    private static class BonusMessage {
        String text;
        float x, y;
        int lifeTime;

        public BonusMessage(String text, float x, float y, int lifeTime) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.lifeTime = lifeTime;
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

        // Обновляем таймер неуязвимости
        if (invulnerabilityTimer > 0) {
            invulnerabilityTimer--;
        }

        // Прогрессия сложности: постепенно увеличиваем скорость (макс до 45)
        if (score > 0 && score % 300 == 0 && enemySpeed < 45) {
            enemySpeed += 1;
            carSpeed += 0.5f; // машинка тоже должна становиться чуть быстрее
        }

        // Эффект скорости (смещение дорожной разметки)
        lineOffsetY += enemySpeed;
        if (lineOffsetY > 200) { // Длина штриха (100) + пробел (100)
            lineOffsetY -= 200;
        }

        // Инициализация размеров при первом запуске
        if (currentCarX == -1) {
            carWidth = screenWidth / 6; // Машинка стала меньше!
            carHeight = carWidth * 2;
            currentCarX = (screenWidth / 2f) - (carWidth / 2f);
        }

        // 1. СВОБОДНОЕ ПЕРЕМЕЩЕНИЕ
        if (isTouching) {
            if (touchX < screenWidth / 2) {
                currentCarX -= carSpeed; // Едем влево
            } else {
                currentCarX += carSpeed; // Едем вправо
            }
            // Ограничиваем выезд за пределы экрана
            if (currentCarX < 0) currentCarX = 0;
            if (currentCarX > screenWidth - carWidth) currentCarX = screenWidth - carWidth;
        }

        // 2. ДВИЖЕНИЕ ПРЕПЯТСТВИЙ И ОЧКИ
        frameCount++;
        if (frameCount % 5 == 0) {
            score++; // Очки капают медленнее (каждый 5-й кадр выживания)
        }

        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy enemy = enemies.get(i);
            enemy.y += enemySpeed;

            // Удаляем препятствия за экраном
            if (enemy.y > screenHeight) {
                enemies.remove(i);
            }
        }

        // 3. ПРОВЕРКА СТОЛКНОВЕНИЙ И БЛИЗКОЙ ЕЗДЫ
        int carY = screenHeight - carHeight - 50;
        Rect carRect = new Rect((int)currentCarX, carY, (int)currentCarX + carWidth, carY + carHeight);
        
        // Зона опасной езды (чуть шире машинки)
        int nearMissThreshold = carWidth / 2;
        Rect nearMissRect = new Rect(carRect.left - nearMissThreshold, carRect.top, carRect.right + nearMissThreshold, carRect.bottom);

        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy enemy = enemies.get(i);
            Rect enemyRect = new Rect((int)enemy.x, (int)enemy.y, (int)(enemy.x + enemy.width), (int)(enemy.y + enemy.height));

            if (invulnerabilityTimer <= 0 && Rect.intersects(carRect, enemyRect)) {
                // Столкновение!
                hp--;
                invulnerabilityTimer = I_FRAMES_DURATION; // Даем кадры неуязвимости
                enemies.remove(i); // Удаляем врага, чтобы не получить урон дважды от одного объекта

                if (hp <= 0) {
                    isGameOver = true;
                }
                break; // Выходим из цикла, чтобы не получить двойной урон за один кадр
            } else if (enemy.type != 2 && !enemy.scoredBonus && Rect.intersects(nearMissRect, enemyRect) && enemyRect.bottom > carRect.top) {
                // Проехали очень близко с машиной/мотоциклом!
                enemy.scoredBonus = true;
                score += 50; // Бонусные очки
                bonusMessages.add(new BonusMessage("+50", enemy.x + enemy.width / 2f, enemy.y, 30));
            }
        }

        // Обновляем сообщения о бонусах
        for (int i = bonusMessages.size() - 1; i >= 0; i--) {
            BonusMessage msg = bonusMessages.get(i);
            msg.y -= 3; // Сообщение улетает вверх
            msg.lifeTime--;
            if (msg.lifeTime <= 0) {
                bonusMessages.remove(i);
            }
        }

        // 4. СПАВН ПРЕПЯТСТВИЙ (Оставляем твой дотерский PRD, но адаптируем)
        distanceSinceLastSpawn += enemySpeed;
        if (distanceSinceLastSpawn > carHeight * 4) {
            distanceSinceLastSpawn = 0;
            spawnWave();
        }
    }

    private void spawnWave() {
        boolean[] spawnInLane = new boolean[3];
        int spawnedCount = 0;

        for (int i = 0; i < 3; i++) {
            float chance = prdCounters[i] * PRD_CONSTANT;
            if (random.nextFloat() < chance) {
                spawnInLane[i] = true;
                spawnedCount++;
                prdCounters[i] = 1;
            } else {
                prdCounters[i]++;
            }
        }

        if (spawnedCount == 3) {
            int laneToClear = random.nextInt(3);
            spawnInLane[laneToClear] = false;
            prdCounters[laneToClear] = 2;
        }

        for (int i = 0; i < 3; i++) {
            if (spawnInLane[i]) {
                // 3 вида препятствий с равной вероятностью
                int type = random.nextInt(3);
                int eWidth, eHeight;

                if (type == 0) {
                    // Маленькое (Мото)
                    eWidth = carWidth / 2;
                    eHeight = carWidth;
                } else if (type == 1) {
                    // Обычное (Машина)
                    eWidth = carWidth;
                    eHeight = carHeight;
                } else {
                    // Большое (Яма)
                    eWidth = (int)(laneWidth * 0.9f);
                    eHeight = carWidth; // Делаем яму короче, чем машину
                }

                // Высчитываем центр зоны и ставим туда препятствие
                float zoneCenterX = (i * laneWidth) + (laneWidth / 2f);
                float startX = zoneCenterX - (eWidth / 2f);

                enemies.add(new Enemy(startX, -eHeight, eWidth, eHeight, type));
            }
        }
    }

    private void draw() {
        if (surfaceHolder.getSurface().isValid()) {
            Canvas realCanvas = surfaceHolder.lockCanvas();

            // Получаем размеры экрана прямо из Canvas
            screenWidth = realCanvas.getWidth();
            screenHeight = realCanvas.getHeight();
            laneWidth = screenWidth / 3; // Делим экран на 3 равные полосы

            if (pixelBitmap == null) {
                int pWidth = screenWidth / PIXEL_SCALE;
                int pHeight = screenHeight / PIXEL_SCALE;
                pixelBitmap = android.graphics.Bitmap.createBitmap(pWidth, pHeight, android.graphics.Bitmap.Config.ARGB_8888);
                pixelCanvas = new Canvas(pixelBitmap);
                pixelCanvas.scale(1f / PIXEL_SCALE, 1f / PIXEL_SCALE);
                
                pixelPaint = new Paint();
                pixelPaint.setFilterBitmap(false);
                pixelPaint.setAntiAlias(false);
            }

            paint.setAntiAlias(false);
            Canvas canvas = pixelCanvas;

            // 1. Фон (темно-серый асфальт)
            canvas.drawColor(Color.parseColor("#2E3440"));

            // 2. Разметка трассы (движущиеся прерывистые линии)
            paint.setColor(Color.parseColor("#ECEFF4"));
            paint.setStrokeWidth(10); // Немного толще для стиля
            for (int y = -200 + (int)lineOffsetY; y < screenHeight; y += 200) {
                canvas.drawLine(laneWidth, y, laneWidth, y + 100, paint);
                canvas.drawLine(laneWidth * 2, y, laneWidth * 2, y + 100, paint);
            }

            // 3. Машинка игрока (с эффектом получения урона)
            if (invulnerabilityTimer > 0) {
                // Моргание каждые 5 кадров
                if ((invulnerabilityTimer / 5) % 2 == 0) {
                    paint.setAlpha(150); // Полупрозрачность
                } else {
                    paint.setAlpha(255);
                }
            } else {
                paint.setAlpha(255);
            }

            int carY = screenHeight - carHeight - 50;
            Rect dstPlayer = new Rect((int)currentCarX, carY, (int)currentCarX + carWidth, carY + carHeight);
            Rect srcPlayerRect = new Rect(0, 0, spritePlayer.getWidth(), spritePlayer.getHeight());
            canvas.drawBitmap(spritePlayer, srcPlayerRect, dstPlayer, paint);
            
            // Сбрасываем альфа-канал для остальных элементов
            paint.setAlpha(255);

            // Рисуем препятствия
            for (Enemy enemy : enemies) {
                Rect dstEnemy = new Rect((int)enemy.x, (int)enemy.y, (int)(enemy.x + enemy.width), (int)(enemy.y + enemy.height));
                if (enemy.type == 0) {
                    canvas.drawBitmap(spriteMoto, new Rect(0, 0, spriteMoto.getWidth(), spriteMoto.getHeight()), dstEnemy, paint);
                } else if (enemy.type == 1) {
                    canvas.drawBitmap(spriteEnemyCar, new Rect(0, 0, spriteEnemyCar.getWidth(), spriteEnemyCar.getHeight()), dstEnemy, paint);
                } else {
                    canvas.drawBitmap(spritePothole, new Rect(0, 0, spritePothole.getWidth(), spritePothole.getHeight()), dstEnemy, paint);
                }
            }

            // Рисуем сообщения о бонусных очках
            paint.setTextSize(40);
            for (BonusMessage msg : bonusMessages) {
                paint.setColor(Color.parseColor("#EBCB8B")); // Желтый цвет
                int alpha = (int)(255 * (msg.lifeTime / 30f)); // Постепенное затухание
                if (alpha > 255) alpha = 255;
                if (alpha < 0) alpha = 0;
                paint.setAlpha(alpha);
                canvas.drawText(msg.text, msg.x, msg.y, paint);
            }
            paint.setAlpha(255);
            
            // Кнопка назад (контейнер + текст)
            paint.setColor(Color.parseColor("#434C5E"));
            canvas.drawRoundRect(20, 60, 220, 160, 20, 20, paint);
            paint.setColor(Color.parseColor("#ECEFF4"));
            paint.setTextSize(60);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("\u25C0", 120, 130, paint);
            paint.setTextAlign(Paint.Align.LEFT);

            // Рисуем очки в левом верхнем углу (чуть правее)
            canvas.drawText("Score: " + score, 250, 130, paint);

            // Рисуем ХП в правом верхнем углу
            canvas.drawText("HP: " + hp, screenWidth - 250, 130, paint);

            if (isGameOver) {
                paint.setColor(Color.parseColor("#BF616A"));
                paint.setTextSize(100);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("GAME OVER", screenWidth / 2f, screenHeight / 2f, paint);
                paint.setColor(Color.parseColor("#ECEFF4"));
                paint.setTextSize(50);
                canvas.drawText("Tap to restart", screenWidth / 2f, screenHeight / 2f + 100, paint);
                paint.setTextAlign(Paint.Align.LEFT); // Возвращаем выравнивание обратно
            }

            android.graphics.Matrix matrix = new android.graphics.Matrix();
            matrix.setScale(PIXEL_SCALE, PIXEL_SCALE);
            realCanvas.drawBitmap(pixelBitmap, matrix, pixelPaint);

            surfaceHolder.unlockCanvasAndPost(realCanvas);
        }
    }

    private void sleep() {
        try {
            Thread.sleep(33); // Примерно 30 FPS (1000 мс / 30)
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

    private void restartGame() {
        hp = 3;
        score = 0;
        enemySpeed = 25;
        carSpeed = 25f;
        enemies.clear();
        bonusMessages.clear();
        frameCount = 0;
        isGameOver = false;
        distanceSinceLastSpawn = 0;
        currentCarX = (screenWidth / 2f) - (carWidth / 2f);
        invulnerabilityTimer = 0;
        for (int i = 0; i < 3; i++) {
            prdCounters[i] = 1;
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
        }

        if (isGameOver) {
            // Если проиграли, тап по экрану начинает игру заново
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                restartGame();
            }
            return true;
        }

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                isTouching = true;
                touchX = event.getX();
                break;
            case MotionEvent.ACTION_UP:
                isTouching = false; // Отпустили палец — машинка едет прямо
                break;
        }
        return true;
    }
}