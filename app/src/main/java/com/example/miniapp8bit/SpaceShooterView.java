package com.example.miniapp8bit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class SpaceShooterView extends SurfaceView implements Runnable {

    private Thread gameThread;
    private boolean isPlaying;
    private SurfaceHolder surfaceHolder;
    private Paint paint;
    private int screenWidth, screenHeight;

    private android.graphics.Bitmap pixelBitmap;
    private Canvas pixelCanvas;
    private Paint pixelPaint;
    private static final int PIXEL_SCALE = 4;

    private float playerX, playerY;
    private int playerWidth, playerHeight;
    private int hp = 3;
    private int score = 0;
    private boolean isGameOver = false;

    private boolean isTouching = false;
    private float targetX;

    private List<Star> stars = new ArrayList<>();
    private List<Laser> lasers = new ArrayList<>();
    private List<Laser> enemyLasers = new ArrayList<>();
    private List<Enemy> enemies = new ArrayList<>();

    private int distanceSinceLastEnemy = 0;
    private int shootCooldown = 0;
    private int invulnerabilityTimer = 0;
    private int nextBossScore = 500;
    private Random random = new Random();

    private android.graphics.Bitmap spritePlayer, spriteEnemy, spriteShooter, spriteBoss;

    private void initSprites() {
        if (spritePlayer != null) return;
        java.util.Map<Character, Integer> pal = new java.util.HashMap<>();
        pal.put('R', Color.parseColor("#BF616A")); // Red
        pal.put('P', Color.parseColor("#B48EAD")); // Purple
        pal.put('C', Color.parseColor("#88C0D0")); // Cyan (Player)
        pal.put('Y', Color.parseColor("#EBCB8B")); // Yellow
        pal.put('D', Color.parseColor("#4C566A")); // Dark Gray
        pal.put('W', Color.parseColor("#ECEFF4")); // White
        pal.put('T', Color.TRANSPARENT);

        spritePlayer = createRetroSprite(new String[]{
            "TTTTTTTTTTTTTTTT",
            "TTTTTTTCCTTTTTTT",
            "TTTTTTTCCTTTTTTT",
            "TTTTTTTCCTTTTTTT",
            "TTTTTTCCCCTTTTTT",
            "TTTTTCCCCCCTTTTT",
            "TTTTTCCCCCCTTTTT",
            "TTTCCCCCCCCCCTTT",
            "TTTCCCCCCCCCCTTT",
            "TTCCCCCCCCCCCCTT",
            "TCCCCCCCCCCCCCCT",
            "TCCCDDCCCCDDCCCT",
            "TCCDDDDCCDDDDCTT",
            "TTTDDDDTTDDDDTTT",
            "TTTYYYYTTYYYYTTT",
            "TTTTYYTTTTYYTTTT"
        }, pal);

        spriteEnemy = createRetroSprite(new String[]{
            "TTTTTTTTTTTTTTTT",
            "TTTTTTPPPPTTTTTT",
            "TTTTPPPPPPPPTTTT",
            "TTTPPPPPPPPPPTTT",
            "TTPPPPPPPPPPPPTT",
            "TTPPWPPPPPPWPPTT",
            "TTPPWPPPPPPWPPTT",
            "TTPPPPPPPPPPPPTT",
            "TTPPPPPPPPPPPPTT",
            "TTTPPPPTTPPPPTTT",
            "TTTPPPPTTPPPPTTT",
            "TTTTTTPPPPTTTTTT",
            "TTTTTTPPPPTTTTTT",
            "TTTTTTTYYTTTTTTT",
            "TTTTTTTYYTTTTTTT",
            "TTTTTTTTTTTTTTTT"
        }, pal);

        spriteShooter = createRetroSprite(new String[]{
            "TTTTTTTTTTTTTTTT",
            "TTTTTTRRRRTTTTTT",
            "TTTTRRRRRRRRTTTT",
            "TTRRRRRRRRRRRRTT",
            "TTRRRRRRRRRRRRTT",
            "TTRRYYRRRRYYRRTT",
            "TTRRYYRRRRYYRRTT",
            "TTRRRRRRRRRRRRTT",
            "TTRRRRRRRRRRRRTT",
            "TTTTRRRRRRRRTTTT",
            "TTTTTTRRRRTTTTTT",
            "TTTTTTRRRRTTTTTT",
            "TTTTTTDDDDTTTTTT",
            "TTTTTTYYYYTTTTTT",
            "TTTTTTTYYTTTTTTT",
            "TTTTTTTTTTTTTTTT"
        }, pal);

        spriteBoss = createRetroSprite(new String[]{
            "TTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTT",
            "TTTTTTTTTTTDDDDDDDDDDTTTTTTTTTTT",
            "TTTTTTTTDDDDDDDDDDDDDDDDTTTTTTTT",
            "TTTTTTDDDDDDDDDDDDDDDDDDDDTTTTTT",
            "TTTTDDDDDDDDDDDDDDDDDDDDDDDDTTTT",
            "TTTTDDDDDDDDDDDDDDDDDDDDDDDDTTTT",
            "TTDDDDDDDDDDDDDDDDDDDDDDDDDDDDTT",
            "TTDDDDDDDDDDDDDDDDDDDDDDDDDDDDTT",
            "TTDDDDDDDDDDDDDDDDDDDDDDDDDDDDTT",
            "TTDDDDDDWWDDDDDDDDDDDDWWDDDDDDTT",
            "TTDDDDDDWWDDDDDDDDDDDDWWDDDDDDTT",
            "TTDDDDDDDDDDDDDDDDDDDDDDDDDDDDTT",
            "TTDDDDDDDDDDDDDDDDDDDDDDDDDDDDTT",
            "TTDDDDDDDDDDDDDDDDDDDDDDDDDDDDTT",
            "TTDDDDDDDDDDDDDDDDDDDDDDDDDDDDTT",
            "TTDDDDDDDDDDDDDDDDDDDDDDDDDDDDTT",
            "TTTTDDDDDDDDDDDDDDDDDDDDDDDDTTTT",
            "TTTTDDDDDDDDDDDDDDDDDDDDDDDDTTTT",
            "TTTTDDDDDDDDDDDDDDDDDDDDDDDDTTTT",
            "TTTTDDDDDDDDDDDDDDDDDDDDDDDDTTTT",
            "TTTTTTDDDDDDDDDDDDDDDDDDDDTTTTTT",
            "TTTTTTDDDDDDDDDDDDDDDDDDDDTTTTTT",
            "TTTTTTTTDDDDDDDDDDDDDDDDTTTTTTTT",
            "TTTTTTTTDDDDDDDDDDDDDDDDTTTTTTTT",
            "TTTTTTTTTTDDDDDDDDDDDDTTTTTTTTTT",
            "TTTTTTTTTTTDDDDDDDDDDTTTTTTTTTTT",
            "TTTTTTTTTTTTRRRRRRRRTTTTTTTTTTTT",
            "TTTTTTTTTTTTRRRRRRRRTTTTTTTTTTTT",
            "TTTTTTTTTTTTYYYYYYYYTTTTTTTTTTTT",
            "TTTTTTTTTTTTYYYYYYYYTTTTTTTTTTTT",
            "TTTTTTTTTTTTTYYYYYYTTTTTTTTTTTTT",
            "TTTTTTTTTTTTTTYYYYTTTTTTTTTTTTTT"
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

    public SpaceShooterView(Context context) {
        super(context);
        surfaceHolder = getHolder();
        paint = new Paint();
        paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD));
    }

    private static class Star {
        float x, y, speed, radius;
        Star(float x, float y, float speed, float radius) {
            this.x = x; this.y = y; this.speed = speed; this.radius = radius;
        }
    }

    private static class Laser {
        float x, y, vx, vy;
        Laser(float x, float y) { this.x = x; this.y = y; this.vx = 0; this.vy = -25; }
        Laser(float x, float y, float vx, float vy) { this.x = x; this.y = y; this.vx = vx; this.vy = vy; }
    }

    private static class BossBeam {
        float x, width;
        float speed;
        int timer;
        boolean active;
        BossBeam() { active = false; }
    }
    private BossBeam bossBeam = new BossBeam();

    private static class Enemy {
        float x, y, width, height, speed;
        int hp, type; // 0=normal, 1=shooter, 2=boss
        int shootTimer = 0;
        int attackType = 0;
        int attackTimer = 0;
        Enemy(float x, float y, float w, float h, float speed, int hp, int type) {
            this.x = x; this.y = y; this.width = w; this.height = h; this.speed = speed; this.hp = hp; this.type = type;
        }
    }

    private void initGame() {
        playerWidth = screenWidth / 8;
        playerHeight = playerWidth;
        playerX = screenWidth / 2f - playerWidth / 2f;
        playerY = screenHeight - playerHeight - 100;

        hp = 3;
        score = 0;
        isGameOver = false;
        lasers.clear();
        enemyLasers.clear();
        enemies.clear();
        nextBossScore = 500;
        invulnerabilityTimer = 0;
        stars.clear();
        bossBeam.active = false;

        // Звездный фон (параллакс эффект)
        for (int i = 0; i < 50; i++) {
            stars.add(new Star(random.nextInt(screenWidth), random.nextInt(screenHeight), 
                               2 + random.nextFloat() * 5, 1 + random.nextFloat() * 3));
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

        // Движение игрока
        if (isTouching) {
            float diff = targetX - (playerX + playerWidth / 2f);
            playerX += diff * 0.2f; // Плавное следование за пальцем
        }
        if (playerX < 0) playerX = 0;
        if (playerX > screenWidth - playerWidth) playerX = screenWidth - playerWidth;

        // Автострельба
        shootCooldown++;
        if (shootCooldown > 15) { // Выстрел каждые ~500ms
            lasers.add(new Laser(playerX + playerWidth / 2f - 5, playerY));
            shootCooldown = 0;
        }

        if (invulnerabilityTimer > 0) invulnerabilityTimer--;

        // Движение звезд
        for (Star s : stars) {
            s.y += s.speed;
            if (s.y > screenHeight) {
                s.y = 0;
                s.x = random.nextInt(screenWidth);
            }
        }

        // Движение лазеров
        Iterator<Laser> laserIt = lasers.iterator();
        while (laserIt.hasNext()) {
            Laser l = laserIt.next();
            l.x += l.vx;
            l.y += l.vy;
            if (l.y < 0) laserIt.remove();
        }

        // Движение вражеских лазеров
        Iterator<Laser> elIt = enemyLasers.iterator();
        RectF playerRect = new RectF(playerX, playerY, playerX + playerWidth, playerY + playerHeight);
        while (elIt.hasNext()) {
            Laser l = elIt.next();
            l.x += l.vx;
            l.y += l.vy;
            if (l.y > screenHeight) {
                elIt.remove();
            } else {
                RectF lRect = new RectF(l.x, l.y, l.x + 10, l.y + 10);
                if (invulnerabilityTimer <= 0 && RectF.intersects(playerRect, lRect)) {
                    elIt.remove();
                    hp--;
                    invulnerabilityTimer = 60;
                    if (hp <= 0) isGameOver = true;
                }
            }
        }

        // Обновление лазера босса
        if (bossBeam.active) {
            bossBeam.timer--;
            bossBeam.x += bossBeam.speed;
            if (bossBeam.speed > 0 && bossBeam.x > screenWidth - bossBeam.width * 3) {
                bossBeam.speed = 0; // Останавливается не доходя до края (сейв зона)
            } else if (bossBeam.speed < 0 && bossBeam.x < bossBeam.width * 2) {
                bossBeam.speed = 0; // Останавливается не доходя до края
            }
            if (bossBeam.timer <= 0) {
                bossBeam.active = false;
            } else {
                RectF beamRect = new RectF(bossBeam.x, 0, bossBeam.x + bossBeam.width, screenHeight);
                if (invulnerabilityTimer <= 0 && RectF.intersects(playerRect, beamRect)) {
                    hp--;
                    invulnerabilityTimer = 60;
                    if (hp <= 0) isGameOver = true;
                }
            }
        }

        boolean bossActive = false;
        for (Enemy e : enemies) {
            if (e.type == 2) bossActive = true;
        }

        // Спавн и движение врагов
        if (score >= nextBossScore && !bossActive) {
            float eWidth = playerWidth * 3;
            float eHeight = playerHeight * 3;
            enemies.add(new Enemy(screenWidth / 2f - eWidth / 2f, -eHeight, eWidth, eHeight, 3f, 30, 2));
            nextBossScore += 500;
        } else if (!bossActive) {
            distanceSinceLastEnemy++;
            if (distanceSinceLastEnemy > 40 - Math.min(score / 50, 20)) {
                float eWidth = playerWidth;
                float eHeight = playerHeight;
                float eSpeed = 5 + random.nextFloat() * 5 + (score / 100f);
                int type = random.nextInt(100) < 30 ? 1 : 0; // 30% стрелков
                int eHp = (type == 1) ? 2 : 1; 
                
                enemies.add(new Enemy(random.nextInt(screenWidth - (int)eWidth), -eHeight, eWidth, eHeight, eSpeed, eHp, type));
                distanceSinceLastEnemy = 0;
            }
        }

        Iterator<Enemy> enemyIt = enemies.iterator();

        float baseLaserSpeed = 12 + (score / 150f); // Пули ускоряются со временем

        while (enemyIt.hasNext()) {
            Enemy e = enemyIt.next();
            
            if (e.type == 2) {
                if (e.y < 50) {
                    e.y += e.speed;
                } else {
                    e.x += e.speed;
                    if (e.x < 0 || e.x > screenWidth - e.width) e.speed = -e.speed;
                }
                
                e.attackTimer++;
                if (e.attackTimer > 150) {
                    e.attackTimer = 0;
                    e.attackType = random.nextInt(3); // 3 вида атак
                }
                
                e.shootTimer++;
                if (e.attackType == 0) {
                    // Атака 0: Веер (Широкий)
                    if (e.shootTimer > 40) {
                        e.shootTimer = 0;
                        enemyLasers.add(new Laser(e.x + e.width / 2f, e.y + e.height, 0, baseLaserSpeed));
                        enemyLasers.add(new Laser(e.x + e.width / 2f, e.y + e.height, -baseLaserSpeed * 0.3f, baseLaserSpeed * 0.9f));
                        enemyLasers.add(new Laser(e.x + e.width / 2f, e.y + e.height, baseLaserSpeed * 0.3f, baseLaserSpeed * 0.9f));
                        enemyLasers.add(new Laser(e.x + e.width / 2f, e.y + e.height, -baseLaserSpeed * 0.6f, baseLaserSpeed * 0.8f));
                        enemyLasers.add(new Laser(e.x + e.width / 2f, e.y + e.height, baseLaserSpeed * 0.6f, baseLaserSpeed * 0.8f));
                    }
                } else if (e.attackType == 1) {
                    // Атака 1: Лазерный луч
                    if (e.shootTimer == 1) { // Запускаем луч один раз за цикл атаки
                        bossBeam.active = true;
                        bossBeam.width = e.width / 2f;
                        bossBeam.timer = 140;
                        if (playerX < screenWidth / 2f) {
                            // Игрок слева - луч идет справа налево
                            bossBeam.x = screenWidth;
                            bossBeam.speed = -8f;
                        } else {
                            // Игрок справа - луч идет слева направо
                            bossBeam.x = 0;
                            bossBeam.speed = 8f;
                        }
                    }
                } else {
                    // Атака 2: Плотный прямой огонь (очередь)
                    if (e.shootTimer % 10 == 0) {
                        enemyLasers.add(new Laser(e.x + e.width / 4f, e.y + e.height, 0, baseLaserSpeed * 1.5f));
                        enemyLasers.add(new Laser(e.x + e.width * 3f / 4f, e.y + e.height, 0, baseLaserSpeed * 1.5f));
                    }
                }

            } else {
                e.y += e.speed;
                if (e.type == 1) {
                    e.shootTimer++;
                    if (e.shootTimer > 60) {
                        e.shootTimer = 0;
                        enemyLasers.add(new Laser(e.x + e.width / 2f - 5, e.y + e.height, 0, Math.max(e.speed + 2, baseLaserSpeed)));
                    }
                }
            }
            
            RectF enemyRect = new RectF(e.x, e.y, e.x + e.width, e.y + e.height);

            // Коллизия врага с игроком
            if (invulnerabilityTimer <= 0 && RectF.intersects(playerRect, enemyRect)) {
                hp--;
                invulnerabilityTimer = 60;
                if (e.type != 2) enemyIt.remove();
                if (hp <= 0) isGameOver = true;
                continue;
            }

            // Коллизия врага с лазерами
            boolean hit = false;
            Iterator<Laser> lIt = lasers.iterator();
            while (lIt.hasNext()) {
                Laser l = lIt.next();
                RectF laserRect = new RectF(l.x, l.y, l.x + 10, l.y + 40);
                if (RectF.intersects(laserRect, enemyRect)) {
                    lIt.remove();
                    e.hp--;
                    if (e.hp <= 0) {
                        if (e.type == 2) score += 100;
                        else score += 10;
                        hit = true;
                        break;
                    }
                }
            }

            if (hit) {
                enemyIt.remove();
                continue;
            }

            // Удаление врагов, улетевших за экран
            if (e.y > screenHeight) {
                enemyIt.remove();
            }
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
                
                initSprites();
                initGame();
            }

            paint.setAntiAlias(false);
            Canvas canvas = pixelCanvas;

            // Фон (Космос)
            canvas.drawColor(Color.parseColor("#2E3440"));

            // Звезды
            paint.setColor(Color.parseColor("#ECEFF4"));
            for (Star s : stars) {
                canvas.drawCircle(s.x, s.y, s.radius, paint);
            }

            // Кнопка назад
            paint.setColor(Color.parseColor("#434C5E"));
            canvas.drawRoundRect(20, 60, 220, 160, 20, 20, paint);
            paint.setColor(Color.parseColor("#ECEFF4"));
            paint.setTextSize(60);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("\u25C0", 120, 130, paint);
            paint.setTextAlign(Paint.Align.LEFT);

            // Очки и ХП
            canvas.drawText("Score: " + score, 20, 220, paint);
            canvas.drawText("HP: " + hp, screenWidth - 250, 100, paint);

            // Лазеры игрока (желтые)
            paint.setColor(Color.parseColor("#EBCB8B"));
            for (Laser l : lasers) {
                canvas.drawRect(l.x, l.y, l.x + 10, l.y + 40, paint);
            }

            // Вражеские лазеры (красные, делаем их квадратными, так как они могут лететь веером)
            paint.setColor(Color.parseColor("#BF616A"));
            for (Laser l : enemyLasers) {
                canvas.drawRect(l.x, l.y, l.x + 10, l.y + 10, paint);
            }

            // Лазер Босса
            if (bossBeam.active) {
                // Перед атакой мигает, потом становится сплошным
                if (bossBeam.timer > 100 && (bossBeam.timer % 10 < 5)) {
                    paint.setAlpha(100);
                } else {
                    paint.setAlpha(255);
                }
                canvas.drawRect(bossBeam.x, 0, bossBeam.x + bossBeam.width, screenHeight, paint);
                paint.setAlpha(255);
            }

            // Враги
            for (Enemy e : enemies) {
                RectF dst = new RectF(e.x, e.y, e.x + e.width, e.y + e.height);
                if (e.type == 0) {
                    canvas.drawBitmap(spriteEnemy, null, dst, paint);
                } else if (e.type == 1) {
                    canvas.drawBitmap(spriteShooter, null, dst, paint);
                } else {
                    canvas.drawBitmap(spriteBoss, null, dst, paint);
                }
            }

            // Игрок 
            if (invulnerabilityTimer > 0) {
                if ((invulnerabilityTimer / 5) % 2 == 0) paint.setAlpha(150);
                else paint.setAlpha(255);
            } else {
                paint.setAlpha(255);
            }
            RectF dstPlayer = new RectF(playerX, playerY, playerX + playerWidth, playerY + playerHeight);
            canvas.drawBitmap(spritePlayer, null, dstPlayer, paint);
            paint.setAlpha(255);

            if (isGameOver) {
                paint.setColor(Color.parseColor("#BF616A"));
                paint.setTextSize(100);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("GAME OVER", screenWidth / 2f, screenHeight / 2f, paint);
                paint.setColor(Color.parseColor("#ECEFF4"));
                paint.setTextSize(50);
                canvas.drawText("Tap to restart", screenWidth / 2f, screenHeight / 2f + 100, paint);
            }

            android.graphics.Matrix matrix = new android.graphics.Matrix();
            matrix.setScale(PIXEL_SCALE, PIXEL_SCALE);
            realCanvas.drawBitmap(pixelBitmap, matrix, pixelPaint);

            surfaceHolder.unlockCanvasAndPost(realCanvas);
        }
    }

    private void sleep() {
        try {
            Thread.sleep(33); // ~30 FPS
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
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                initGame();
            }
            return true;
        }

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                isTouching = true;
                targetX = x;
                break;
            case MotionEvent.ACTION_UP:
                isTouching = false;
                break;
        }
        return true;
    }
}

