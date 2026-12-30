package com.example.towdef;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Random;

public class GameView extends View {
    Context ctx;
    Handler handler = new Handler();
    Random rnd = new Random();
    Paint paint = new Paint();
    Paint textPaint = new Paint();

    static final float WORLD_W = 100000f;
    static final float WORLD_H = 100000f;
    float zoom = 1.0f, offX = 0, offY = 0;
    float lastX = 0, lastY = 0, lastDist = 0;
    boolean isZooming = false;

    // Splash: 0-1.2 fade in, 1.2-3.0 GARUDA YUDHA v199, 3.0-3.7 fade out
    boolean splashDone = false;
    long splashStart = 0;

    boolean paused = false, gameOver = false, victory = false;
    boolean waitingForGoPlay = true;
    long gameplayStartTime = 0;
    boolean statsVisible = false;
    boolean settingVisible = false;
    boolean showResetConfirm = false;

    // === SETTING - DEFAULT PRESET (spec mbah) ===
    float setTowerHP = 1000f;
    float setBulletDamage = 500f;
    float setStandardCost = 1000f;
    float setGameSpeed = 1.0f;
    float setMissileLife = 14.3f; // detik
    float setInitialCoins = 12000f;
    float setDetectionRange = 16500f;
    float setMissileSpeed = 200f; // unit/detik
    float setDroneSpeed = 210f; // unit/detik
    float setBaseROF = 1.0f; // tembakan per detik (base)
    int lastMapIndex = -1;
    int currentMap = 1;

    // Resource game
    float gold = 12000f;
    int lives = 20;
    int wave = 1, kills = 0, escaped = 0, totalKills = 0;
    int spawnedInWave = 0;
    long lastSpawn = 0;

    // Lists
    ArrayList<Tower> towers = new ArrayList<>();
    ArrayList<Enemy> enemies = new ArrayList<>();
    ArrayList<Bullet> bullets = new ArrayList<>();
    ArrayList<Beam> beams = new ArrayList<>();
    ArrayList<Boom> booms = new ArrayList<>();
    ArrayList<Missile> missiles = new ArrayList<>();

    // Bitmaps - dari drawable mbah
    Bitmap bmpMap1, bmpMap2, bmpMap3, bmpMap4, bmpSplash;
    Bitmap[] bmpMG = new Bitmap[3];
    Bitmap[] bmpLaser = new Bitmap[3];
    Bitmap[] bmpMissile = new Bitmap[3];

    // UI rects
    RectF btnQuit = new RectF(), btnPause = new RectF(), btnSetting = new RectF();
    RectF btnRestart = new RectF(), btnStats = new RectF(), btnGoPlay = new RectF();
    RectF btnReset = new RectF(), btnCloseSetting = new RectF();
    RectF btnBuyMG = new RectF(), btnBuyLaser = new RectF(), btnBuyMissile = new RectF();
    RectF btnUpgrade = new RectF(), btnSell = new RectF(), btnCancelSel = new RectF();
    RectF btnResetYes = new RectF(), btnResetNo = new RectF();

    int selectedBuyType = 0; // 0=none, 1=MG, 2=Laser, 3=Missile
    Tower selectedTower = null;
    long lastInteract = 0;

    public GameView(Context context) {
        super(context);
        ctx = context;
        init();
    }
    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        ctx = context;
        init();
    }
    void init() {
        splashStart = System.currentTimeMillis();
        loadSettings();
        gold = setInitialCoins;
        pickNewMap();
        loadBitmaps();
        handler.postDelayed(loop, 16);
    }
    void loadBitmaps() {
        try {
            bmpMap1 = loadBmp("map1"); bmpMap2 = loadBmp("map2");
            bmpMap3 = loadBmp("map3"); bmpMap4 = loadBmp("map4");
            bmpSplash = loadBmp("splash_poster");
            for (int i = 0; i < 3; i++) {
                bmpMG[i] = loadBmp("mg_" + i);
                bmpLaser[i] = loadBmp("laser_" + i);
                bmpMissile[i] = loadBmp("missile_" + i);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
    Bitmap loadBmp(String name) {
        int id = ctx.getResources().getIdentifier(name, "drawable", ctx.getPackageName());
        if (id == 0) return null;
        return BitmapFactory.decodeResource(ctx.getResources(), id);
    }
    // --- PART 1 END, lanjut PART 2 ---
        // ===== SETTINGS SAVE / LOAD =====
    void saveSettings() {
        SharedPreferences p = ctx.getSharedPreferences("garuda_setting", Context.MODE_PRIVATE);
        p.edit()
            .putFloat("hp", setTowerHP)
            .putFloat("dmg", setBulletDamage)
            .putFloat("cost", setStandardCost)
            .putFloat("speed", setGameSpeed)
            .putFloat("mlife", setMissileLife)
            .putFloat("coins", setInitialCoins)
            .putFloat("range", setDetectionRange)
            .putFloat("mspeed", setMissileSpeed)
            .putFloat("dspeed", setDroneSpeed)
            .putInt("lastMap", lastMapIndex)
            .apply();
    }
    void loadSettings() {
        SharedPreferences p = ctx.getSharedPreferences("garuda_setting", Context.MODE_PRIVATE);
        setTowerHP = p.getFloat("hp", 1000f);
        setBulletDamage = p.getFloat("dmg", 500f);
        setStandardCost = p.getFloat("cost", 1000f);
        setGameSpeed = p.getFloat("speed", 1.0f);
        setMissileLife = p.getFloat("mlife", 14.3f);
        setInitialCoins = p.getFloat("coins", 12000f);
        setDetectionRange = p.getFloat("range", 16500f);
        setMissileSpeed = p.getFloat("mspeed", 200f);
        setDroneSpeed = p.getFloat("dspeed", 210f);
        lastMapIndex = p.getInt("lastMap", -1);
    }
    void resetAllSettings() {
        // Balekno ke default spec mbah
        setTowerHP = 1000f; setBulletDamage = 500f;
        setStandardCost = 1000f; setGameSpeed = 1.0f;
        setMissileLife = 14.3f; setInitialCoins = 12000f;
        setDetectionRange = 16500f; setMissileSpeed = 200f;
        setDroneSpeed = 210f;
        saveSettings();
        resetGameplay();
        Toast.makeText(ctx, "RESET: Setting + Game dibalekno default", Toast.LENGTH_SHORT).show();
    }
    void pickNewMap() {
        int n;
        do { n = 1 + rnd.nextInt(4); } while (n == lastMapIndex);
        lastMapIndex = n; currentMap = n;
        saveSettings();
    }
    void resetGameplay() {
        pickNewMap();
        gold = setInitialCoins; lives = 20; wave = 1;
        kills = 0; escaped = 0; totalKills = 0; spawnedInWave = 0;
        towers.clear(); enemies.clear(); bullets.clear();
        beams.clear(); booms.clear(); missiles.clear();
        waitingForGoPlay = true; paused = false; gameOver = false;
        selectedTower = null; selectedBuyType = 0;
    }
    public void saveProgressPublic() {
        saveSettings();
        SharedPreferences p = ctx.getSharedPreferences("garuda_save", Context.MODE_PRIVATE);
        p.edit().putFloat("gold", gold).putInt("wave", wave)
            .putInt("kills", totalKills).putInt("lives", lives).apply();
    }

    // ===== CLASS TOWER =====
    class Tower {
        float x, y; int type; // 1=MG, 2=Laser, 3=Missile
        int level = 0; // 0-3, max 3x upgrade
        float hp, maxHp, range, damage, rof;
        float cost; long lastShot = 0; float angle = 0;
        Tower(float x, float y, int type) {
            this.x = x; this.y = y; this.type = type;
            applyStats();
            hp = maxHp;
        }
        void applyStats() {
            float multDmg = 1f, multRange = 1f, multRof = 1f;
            if (level == 1) { multDmg = 1.27f; multRange = 1.27f; multRof = 1.27f; }
            if (level == 2) { multDmg = 1.37f; multRange = 1.37f; multRof = 1.37f; }
            if (level == 3) { multDmg = 1.45f; multRange = 1.45f; multRof = 1.45f; }
            if (type == 1) { // MG
                cost = setStandardCost * 0.25f;
                range = setDetectionRange * 0.80f * multRange;
                damage = setBulletDamage * 0.09f * multDmg;
                maxHp = setTowerHP * 1.20f;
                rof = setBaseROF * 1.27f * multRof;
            } else if (type == 2) { // Laser
                cost = setStandardCost * 0.75f;
                range = setDetectionRange * 0.95f * multRange;
                damage = setBulletDamage * 0.43f * multDmg;
                maxHp = setTowerHP * 1.00f;
                rof = setBaseROF * 0.83f * multRof;
            } else { // Missile
                cost = setStandardCost * 1.26f;
                range = setDetectionRange * 0.75f * multRange;
                damage = setBulletDamage * 0.83f * multDmg;
                maxHp = setTowerHP * 1.00f;
                rof = setBaseROF * 0.86f * multRof;
            }
        }
        float upgradeCost() {
            if (level >= 3) return 0;
            float pct = (level == 0 || level == 1) ? 0.37f : 0.35f;
            // cost upgrade = 37% / 37% / 35% dari harga saat ini
            float base = cost;
            if (level == 1) base = cost * 1.37f;
            if (level == 2) base = cost * 1.37f * 1.37f;
            return base * pct + base * 0.63f; // simplifikasi: harga naik sesuai spec
        }
        void doUpgrade() {
            if (level >= 3) return;
            level++; applyStats(); hp = maxHp;
        }
    }

    // ===== CLASS DRONE / ENEMY =====
    class Enemy {
        float x, y, vx, vy, hp, maxHp, speed;
        int type; // 1=Basic X, 2=Clever, 3=Sohid
        float range, damage; long lastShot = 0;
        float wobble = 0; int waitTicks = 0;
        Enemy(int type, float y) {
            this.type = type; this.y = y; this.x = -500;
            if (type == 1) {
                maxHp = setTowerHP * 0.32f;
                speed = setDroneSpeed * (0.76f + rnd.nextFloat() * 0.54f);
                range = setDetectionRange * 0.54f;
                damage = setBulletDamage * 0.03f;
            } else if (type == 2) {
                maxHp = setTowerHP * 0.65f;
                speed = setDroneSpeed * (0.86f + rnd.nextFloat() * 1.24f);
                range = setDetectionRange * 0.66f;
                damage = setBulletDamage * 0.50f; // rata-rata 23-77%
            } else {
                maxHp = setTowerHP * 0.52f;
                speed = setDroneSpeed * (1.45f + rnd.nextFloat() * 1.65f);
                range = 0;
                damage = 0;
            }
            hp = maxHp;
        }
    }
    class Bullet { float x, y, vx, vy, dmg, life, born; boolean fromEnemy; float size = 12; }
    class Beam { float x1, y1, x2, y2; long born; float life; }
    class Boom { float x, y; long born; }
    class Missile { float x, y, vx, vy, dmg, life, born; Enemy target; float speed; }

    // --- PART 2 END, lanjut PART 3 ---
        // ===== LOOP UTAMA =====
    Runnable loop = new Runnable() {
        @Override public void run() {
            if (!paused) { update(); }
            invalidate();
            handler.postDelayed(this, 16);
        }
    };
    void update() {
        // Splash 3.7 detik
        long sAge = System.currentTimeMillis() - splashStart;
        if (!splashDone) {
            if (sAge > 3700) { splashDone = true; waitingForGoPlay = true; }
            return;
        }
        if (waitingForGoPlay || gameOver) return;

        float sp = setGameSpeed;
        // Spawn wave: makin wave makin akeh
        long now = System.currentTimeMillis();
        int need = 3 + wave * 2;
        if (spawnedInWave < need && now - lastSpawn > (long)(1500 / sp)) {
            int t = 1;
            int r = rnd.nextInt(100);
            if (r < 50) t = 1; else if (r < 80) t = 2; else t = 3;
            float y = 5000 + rnd.nextFloat() * 80000;
            enemies.add(new Enemy(t, y));
            spawnedInWave++; lastSpawn = now;
        }
        if (spawnedInWave >= need && enemies.isEmpty()) {
            wave++; spawnedInWave = 0;
            gold += 1500; // bonus wave
            if (wave > 10) victory = true;
        }

        // --- Gerak drone ---
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy e = enemies.get(i);
            float dx = 1, dy = 0;
            if (e.type == 1) { // Basic: maju, kiri-kanan, hindari peluru
                dy = (float)Math.sin(System.currentTimeMillis() / 500.0 + e.y) * 0.6f;
                // hindari peluru terdekat
                for (Bullet b : bullets) {
                    if (!b.fromEnemy && Math.abs(b.x - e.x) < 3000 && Math.abs(b.y - e.y) < 3000) {
                        dy += (b.y > e.y) ? -1.2f : 1.2f;
                    }
                }
            } else if (e.type == 2) { // Clever: bisa mundur, nunggu, nyerang
                if (e.waitTicks > 0) { e.waitTicks--; dx = 0; dy = 0; }
                else {
                    // cari tower terdekat
                    Tower near = null; float best = 99999999;
                    for (Tower tw : towers) {
                        float d = dist(e.x, e.y, tw.x, tw.y);
                        if (d < best) { best = d; near = tw; }
                    }
                    if (near != null && best < e.range) {
                        // nembak bom, terus mundur dikit
                        if (now - e.lastShot > (long)(1000 / (setBaseROF * 0.8f))) {
                            e.lastShot = now;
                            Bullet bb = new Bullet();
                            bb.x = e.x; bb.y = e.y;
                            bb.vx = (near.x - e.x) * 0.02f; bb.vy = (near.y - e.y) * 0.02f;
                            bb.dmg = setBulletDamage * (0.23f + rnd.nextFloat() * 0.54f);
                            bb.life = setMissileLife * 0.24f; bb.born = now / 1000f; bb.fromEnemy = true;
                            bullets.add(bb);
                            if (rnd.nextInt(100) < 30) e.waitTicks = 30;
                        }
                        dx = -0.3f; // mundur dikit
                    }
                    dy = (float)Math.sin(now / 700.0 + e.x) * 0.8f;
                }
            } else { // Sohid: patah-patah, cepet, erratic
                e.wobble += 0.2f;
                dy = (float)Math.sin(e.wobble * 3) * 2.5f;
                if (rnd.nextInt(100) < 5) e.waitTicks = 10;
                if (e.waitTicks > 0) { e.waitTicks--; dx = 0.2f; }
            }
            float v = e.speed * sp * 10f;
            e.x += dx * v * 0.016f * 10f;
            e.y += dy * v * 0.016f * 5f;
            if (e.y < 0) e.y = 0; if (e.y > WORLD_H) e.y = WORLD_H;

            // Lolos ke kanan = score musuh
            if (e.x > WORLD_W) {
                enemies.remove(i); escaped++; lives--;
                if (lives <= 0) gameOver = true;
            }
            if (e.hp <= 0) {
                enemies.remove(i); kills++; totalKills++;
                gold += 250; booms.add(new Boom());
                booms.get(booms.size() - 1).x = e.x;
                booms.get(booms.size() - 1).y = e.y;
                booms.get(booms.size() - 1).born = now;
            }
        }

        // --- Tower nembak ---
        for (Tower tw : towers) {
            Enemy target = null; float best = 99999999;
            for (Enemy e : enemies) {
                float d = dist(tw.x, tw.y, e.x, e.y);
                if (d < tw.range && d < best) { best = d; target = e; }
            }
            if (target == null) continue;
            long interval = (long)(1000 / (tw.rof * sp));
            if (now - tw.lastShot < interval) continue;
            tw.lastShot = now;
            tw.angle = (float)Math.atan2(target.y - tw.y, target.x - tw.x);

            if (tw.type == 1) { // MG: 3 peluru sekaligus
                for (int k = -1; k <= 1; k++) {
                    Bullet b = new Bullet();
                    b.x = tw.x; b.y = tw.y;
                    float a = tw.angle + k * 0.12f;
                    b.vx = (float)Math.cos(a) * 1200; b.vy = (float)Math.sin(a) * 1200;
                    b.dmg = tw.damage; b.life = setMissileLife * 0.70f;
                    b.born = now / 1000f; b.fromEnemy = false; b.size = 12;
                    bullets.add(b);
                }
            } else if (tw.type == 2) { // Laser: zap lurus
                Beam bm = new Beam();
                bm.x1 = tw.x; bm.y1 = tw.y; bm.x2 = target.x; bm.y2 = target.y;
                bm.born = now; bm.life = setMissileLife * 0.09f;
                beams.add(bm);
                target.hp -= tw.damage;
            } else { // Missile: 2x whosh whosh
                for (int k = 0; k < 2; k++) {
                    Missile m = new Missile();
                    m.x = tw.x; m.y = tw.y;
                    m.target = target; m.dmg = tw.damage;
                    m.life = setMissileLife; m.born = now / 1000f;
                    m.speed = setMissileSpeed * (0.5f + rnd.nextFloat() * 0.9f) * 10f;
                    m.vx = (float)Math.cos(tw.angle) * m.speed;
                    m.vy = (float)Math.sin(tw.angle) * m.speed;
                    missiles.add(m);
                }
            }
        }

        // --- Peluru tower / drone jalan ---
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b = bullets.get(i);
            float age = now / 1000f - b.born;
            if (age > b.life) { bullets.remove(i); continue; }
            b.x += b.vx * sp; b.y += b.vy * sp;
            if (b.x < 0 || b.x > WORLD_W || b.y < 0 || b.y > WORLD_H) { bullets.remove(i); continue; }
            if (!b.fromEnemy) {
                for (Enemy e : enemies) {
                    if (Math.abs(e.x - b.x) < 2500 && Math.abs(e.y - b.y) < 2500) {
                        e.hp -= b.dmg; bullets.remove(i); break;
                    }
                }
            } else {
                for (Tower tw : towers) {
                    if (Math.abs(tw.x - b.x) < 2500 && Math.abs(tw.y - b.y) < 2500) {
                        tw.hp -= b.dmg; bullets.remove(i); break;
                    }
                }
            }
        }
        // Tower mati
        for (int i = towers.size() - 1; i >= 0; i--) {
            if (towers.get(i).hp <= 0) towers.remove(i);
        }

        // --- Missile: bisa cari target baru, balik ke tengah nek metu map ---
        for (int i = missiles.size() - 1; i >= 0; i--) {
            Missile m = missiles.get(i);
            float age = now / 1000f - m.born;
            if (age > m.life) { // puff meledak di udara
                Boom bo = new Boom(); bo.x = m.x; bo.y = m.y; bo.born = now; booms.add(bo);
                missiles.remove(i); continue;
            }
            if (m.target == null || m.target.hp <= 0 || !enemies.contains(m.target)) {
                // cari target baru
                Enemy nt = null; float best = 99999999;
                for (Enemy e : enemies) {
                    float d = dist(m.x, m.y, e.x, e.y);
                    if (d < best) { best = d; nt = e; }
                }
                m.target = nt;
            }
            float tx, ty;
            if (m.target != null) { tx = m.target.x; ty = m.target.y; }
            else { tx = WORLD_W / 2; ty = WORLD_H / 2; } // balik ke tengah
            // belok halus
            float want = (float)Math.atan2(ty - m.y, tx - m.x);
            float cur = (float)Math.atan2(m.vy, m.vx);
            float diff = want - cur;
            while (diff > Math.PI) diff -= 2 * Math.PI;
            while (diff < -Math.PI) diff += 2 * Math.PI;
            float na = cur + Math.max(-0.15f, Math.min(0.15f, diff));
            m.vx = (float)Math.cos(na) * m.speed * sp;
            m.vy = (float)Math.sin(na) * m.speed * sp;
            m.x += m.vx * 0.016f; m.y += m.vy * 0.016f;
            if (m.target != null && dist(m.x, m.y, m.target.x, m.target.y) < 3000) {
                m.target.hp -= m.dmg;
                Boom bo = new Boom(); bo.x = m.x; bo.y = m.y; bo.born = now; booms.add(bo);
                // missile habis 1, yg lain tetap cari target baru (loop di atas)
                missiles.remove(i);
            }
        }
    }
    float dist(float x1, float y1, float x2, float y2) {
        float dx = x1 - x2, dy = y1 - y2;
        return (float)Math.sqrt(dx * dx + dy * dy);
    }

    // --- PART 3 END, lanjut PART 4 (terakhir) ---
        // ===== GAMBAR =====
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (!splashDone) { drawSplash(c); return; }
        drawMap(c);
        drawTowers(c); drawEnemies(c); drawBullets(c); drawBeams(c); drawBooms(c); drawMissiles(c);
        drawHUD(c); drawButtons(c);
        if (waitingForGoPlay) drawGoPlay(c);
        if (statsVisible) drawStats(c);
        if (settingVisible) drawSetting(c);
        if (showResetConfirm) drawResetConfirm(c);
        if (paused) drawPause(c);
        if (gameOver) { textPaint.setTextSize(90); textPaint.setTextAlign(Paint.Align.CENTER); c.drawText("GAME OVER", getWidth()/2, getHeight()/2, textPaint); }
        if (victory) { textPaint.setTextSize(90); textPaint.setTextAlign(Paint.Align.CENTER); c.drawText("VICTORY!", getWidth()/2, getHeight()/2, textPaint); }
    }
    void drawSplash(Canvas c) {
        long age = System.currentTimeMillis() - splashStart;
        // 0-1.2 fade in, 1.2-3.0 nongol, 3.0-3.7 fade out
        int alpha = 255;
        if (age < 1200) alpha = (int)(age / 1200f * 255);
        else if (age > 3000) alpha = (int)((3700 - age) / 700f * 255);
        if (alpha < 0) alpha = 0; if (alpha > 255) alpha = 255;
        c.drawColor(Color.BLACK);
        if (bmpSplash != null) {
            Paint pp = new Paint(); pp.setAlpha(alpha);
            c.drawBitmap(bmpSplash, null, new android.graphics.Rect(0, 0, getWidth(), getHeight()), pp);
        }
        Paint tp = new Paint(); tp.setColor(Color.WHITE); tp.setTextAlign(Paint.Align.CENTER);
        tp.setAlpha(alpha); tp.setTextSize(110);
        c.drawText("GARUDA YUDHA", getWidth()/2, getHeight()/2 - 40, tp);
        tp.setTextSize(50);
        c.drawText("v199 - GARUDA DEFENSE", getWidth()/2, getHeight()/2 + 40, tp);
    }
    void drawMap(Canvas c) {
        Bitmap m = bmpMap1;
        if (currentMap == 2) m = bmpMap2;
        if (currentMap == 3) m = bmpMap3;
        if (currentMap == 4) m = bmpMap4;
        if (m != null) c.drawBitmap(m, null, new android.graphics.Rect(0, 0, getWidth(), getHeight()), paint);
        else c.drawColor(Color.rgb(20, 60, 20));
        // grid tipis
        paint.setColor(Color.argb(30, 255, 255, 255));
        for (int i = 0; i < 10; i++) c.drawLine(i * getWidth()/10, 0, i * getWidth()/10, getHeight(), paint);
    }
    float sx(float wx) { return wx / WORLD_W * getWidth(); }
    float sy(float wy) { return wy / WORLD_H * getHeight(); }
    void drawTowers(Canvas c) {
        for (Tower t : towers) {
            Bitmap b = null;
            if (t.type == 1) b = bmpMG[0]; else if (t.type == 2) b = bmpLaser[0]; else b = bmpMissile[0];
            float x = sx(t.x), y = sy(t.y);
            if (b != null) c.drawBitmap(b, null, new android.graphics.RectF(x-70, y-70, x+70, y+70), paint);
            else { paint.setColor(Color.YELLOW); c.drawCircle(x, y, 50, paint); }
            // ring range nek dipilih
            if (t == selectedTower) {
                paint.setColor(Color.argb(60, 0, 255, 255));
                float r = t.range / WORLD_W * getWidth();
                c.drawCircle(x, y, r, paint);
                paint.setColor(Color.CYAN); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3);
                c.drawCircle(x, y, r, paint); paint.setStyle(Paint.Style.FILL);
            }
            // HP bar
            paint.setColor(Color.RED); c.drawRect(x-60, y-90, x+60, y-78, paint);
            paint.setColor(Color.GREEN); c.drawRect(x-60, y-90, x-60 + 120 * (t.hp / t.maxHp), y-78, paint);
            textPaint.setTextSize(30); textPaint.setTextAlign(Paint.Align.CENTER); textPaint.setColor(Color.WHITE);
            c.drawText("Lv" + t.level, x, y+95, textPaint);
        }
    }
    void drawEnemies(Canvas c) {
        for (Enemy e : enemies) {
            float x = sx(e.x), y = sy(e.y);
            if (e.type == 1) { paint.setColor(Color.WHITE); // X drone
                c.drawLine(x-40, y-40, x+40, y+40, paint); c.drawLine(x-40, y+40, x+40, y-40, paint);
            } else if (e.type == 2) { paint.setColor(Color.MAGENTA); c.drawCircle(x, y, 45, paint); }
            else { paint.setColor(Color.RED); // Sohid segitiga
                android.graphics.Path p = new android.graphics.Path();
                p.moveTo(x, y-55); p.lineTo(x-45, y+40); p.lineTo(x+45, y+40); p.close();
                c.drawPath(p, paint);
            }
            paint.setColor(Color.RED); c.drawRect(x-40, y-70, x+40, y-60, paint);
            paint.setColor(Color.GREEN); c.drawRect(x-40, y-70, x-40 + 80 * (e.hp / e.maxHp), y-60, paint);
        }
    }
    void drawBullets(Canvas c) {
        for (Bullet b : bullets) {
            paint.setColor(b.fromEnemy ? Color.RED : Color.YELLOW);
            c.drawCircle(sx(b.x), sy(b.y), b.fromEnemy ? 6 : 12, paint);
        }
    }
    void drawBeams(Canvas c) {
        paint.setColor(Color.CYAN); paint.setStrokeWidth(8);
        for (Beam bm : beams) c.drawLine(sx(bm.x1), sy(bm.y1), sx(bm.x2), sy(bm.y2), paint);
        beams.clear();
    }
    void drawBooms(Canvas c) {
        long now = System.currentTimeMillis();
        for (int i = booms.size()-1; i >= 0; i--) {
            Boom b = booms.get(i); long age = now - b.born;
            if (age > 500) { booms.remove(i); continue; }
            paint.setColor(Color.argb(150, 255, 120, 0));
            c.drawCircle(sx(b.x), sy(b.y), age / 500f * 100, paint);
        }
    }
    void drawMissiles(Canvas c) {
        for (Missile m : missiles) {
            Bitmap b = bmpMissile[0];
            float x = sx(m.x), y = sy(m.y);
            if (b != null) c.drawBitmap(b, null, new android.graphics.RectF(x-25, y-25, x+25, y+25), paint);
            else { paint.setColor(Color.WHITE); c.drawCircle(x, y, 14, paint); }
        }
    }
    void drawHUD(Canvas c) {
        textPaint.setTextSize(42); textPaint.setTextAlign(Paint.Align.LEFT); textPaint.setColor(Color.WHITE);
        c.drawText("Coins: " + (int)gold, 20, 60, textPaint);
        c.drawText("Lives: " + lives, 20, 110, textPaint);
        c.drawText("Wave: " + wave + " Map: " + currentMap, 20, 160, textPaint);
        c.drawText("Kills: " + kills + " Lolos: " + escaped, 20, 210, textPaint);
        if (selectedBuyType > 0) {
            textPaint.setColor(Color.YELLOW);
            c.drawText("Pilih lokasi: Tap peta utk pasang " + (selectedBuyType==1?"MG":selectedBuyType==2?"Laser":"Missile"), 20, 260, textPaint);
            textPaint.setColor(Color.WHITE);
        }
    }
    void drawButtons(Canvas c) {
        float y = getHeight() - 260;
        float w = 200, h = 90;
        btnQuit.set(20, y, 20+w, y+h); btnPause.set(240, y, 240+w, y+h);
        btnSetting.set(460, y, 460+w, y+h); btnRestart.set(680, y, 680+w, y+h);
        btnStats.set(900, y, 900+w, y+h);
        drawBtn(c, btnQuit, "Quit"); drawBtn(c, btnPause, paused ? "Play" : "Pause");
        drawBtn(c, btnSetting, "Set"); drawBtn(c, btnRestart, "Restart"); drawBtn(c, btnStats, "Stats");
        // Buy bar
        float y2 = getHeight() - 150;
        btnBuyMG.set(20, y2, 20+300, y2+90); btnBuyLaser.set(340, y2, 340+300, y2+90); btnBuyMissile.set(660, y2, 660+340, y2+90);
        drawBtn(c, btnBuyMG, "MG " + (int)(setStandardCost*0.25f));
        drawBtn(c, btnBuyLaser, "Laser " + (int)(setStandardCost*0.75f));
        drawBtn(c, btnBuyMissile, "Missile " + (int)(setStandardCost*1.26f));
        // Upgrade / Sell nek tower dipilih
        if (selectedTower != null) {
            float y3 = getHeight() - 380;
            btnUpgrade.set(20, y3, 320, y3+90); btnSell.set(340, y3, 640, y3+90); btnCancelSel.set(660, y3, 960, y3+90);
            drawBtn(c, btnUpgrade, selectedTower.level >= 3 ? "MAX" : "Upgrade");
            drawBtn(c, btnSell, "Sell"); drawBtn(c, btnCancelSel, "Cancel");
        }
    }
    void drawBtn(Canvas c, RectF r, String label) {
        paint.setColor(Color.rgb(60,60,60)); c.drawRoundRect(r, 16, 16, paint);
        paint.setColor(Color.WHITE); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3);
        c.drawRoundRect(r, 16, 16, paint); paint.setStyle(Paint.Style.FILL);
        textPaint.setTextSize(32); textPaint.setTextAlign(Paint.Align.CENTER);
        c.drawText(label, r.centerX(), r.centerY()+12, textPaint);
    }
    void drawGoPlay(Canvas c) {
        btnGoPlay.set(getWidth()/2-200, getHeight()/2+100, getWidth()/2+200, getHeight()/2+220);
        drawBtn(c, btnGoPlay, "GO PLAY!");
        textPaint.setTextSize(60); textPaint.setTextAlign(Paint.Align.CENTER);
        c.drawText("GARUDA DEFENSE", getWidth()/2, getHeight()/2, textPaint);
    }
    void drawStats(Canvas c) {
        paint.setColor(Color.argb(200,0,0,0)); c.drawRect(100,200,getWidth()-100,600,paint);
        textPaint.setTextAlign(Paint.Align.LEFT); textPaint.setTextSize(40); textPaint.setColor(Color.WHITE);
        c.drawText("Total Kills: " + totalKills, 150, 300, textPaint);
        c.drawText("Lolos: " + escaped, 150, 360, textPaint);
        c.drawText("Wave: " + wave + " Map: " + currentMap, 150, 420, textPaint);
        c.drawText("Tap Stats lagi utk tutup", 150, 500, textPaint);
    }
    void drawSetting(Canvas c) {
        paint.setColor(Color.argb(230,0,0,0)); c.drawRect(80,150,getWidth()-80, getHeight()-300, paint);
        textPaint.setTextAlign(Paint.Align.LEFT); textPaint.setTextSize(38); textPaint.setColor(Color.WHITE);
        int y = 230;
        c.drawText("SETTING - GARUDA DEFENSE", 130, y, textPaint); y += 60;
        c.drawText("HP Tower: " + (int)setTowerHP, 130, y, textPaint); y += 55;
        c.drawText("Damage: " + (int)setBulletDamage, 130, y, textPaint); y += 55;
        c.drawText("Cost Std: " + (int)setStandardCost, 130, y, textPaint); y += 55;
        c.drawText("Game Speed: " + setGameSpeed, 130, y, textPaint); y += 55;
        c.drawText("Missile Life: " + setMissileLife + "s", 130, y, textPaint); y += 55;
        c.drawText("Coins Awal: " + (int)setInitialCoins, 130, y, textPaint); y += 55;
        c.drawText("Range: " + (int)setDetectionRange, 130, y, textPaint); y += 55;
        c.drawText("Missile Speed: " + (int)setMissileSpeed, 130, y, textPaint); y += 55;
        c.drawText("Drone Speed: " + (int)setDroneSpeed, 130, y, textPaint); y += 60;
        c.drawText("Tap Set lagi utk tutup. Edit via kode / reset.", 130, y, textPaint); y += 60;
        btnReset.set(130, y, 430, y+90); drawBtn(c, btnReset, "RESET");
        btnCloseSetting.set(460, y, 760, y+90); drawBtn(c, btnCloseSetting, "Tutup");
    }
    void drawResetConfirm(Canvas c) {
        paint.setColor(Color.argb(220,0,0,0)); c.drawRect(150,400,getWidth()-150,800,paint);
        textPaint.setTextAlign(Paint.Align.CENTER); textPaint.setTextSize(42);
        c.drawText("RESET semua setting + game?", getWidth()/2, 500, textPaint);
        c.drawText("Map baru, bukan map terakhir.", getWidth()/2, 560, textPaint);
        btnResetYes.set(200, 620, 500, 710); btnResetNo.set(getWidth()-500, 620, getWidth()-200, 710);
        drawBtn(c, btnResetYes, "YA RESET"); drawBtn(c, btnResetNo, "BATAL");
    }
    void drawPause(Canvas c) {
        textPaint.setTextSize(90); textPaint.setTextAlign(Paint.Align.CENTER);
        c.drawText("PAUSED", getWidth()/2, getHeight()/2, textPaint);
    }

    // ===== TOUCH =====
    @Override public boolean onTouchEvent(MotionEvent ev) {
        if (ev.getAction() != MotionEvent.ACTION_DOWN) return true;
        float tx = ev.getX(), ty = ev.getY();
        if (!splashDone) return true;
        if (showResetConfirm) {
            if (btnResetYes.contains(tx, ty)) { showResetConfirm = false; settingVisible = false; resetAllSettings(); }
            else if (btnResetNo.contains(tx, ty)) showResetConfirm = false;
            return true;
        }
        if (settingVisible) {
            if (btnReset.contains(tx, ty)) { showResetConfirm = true; return true; }
            if (btnCloseSetting.contains(tx, ty) || btnSetting.contains(tx, ty)) { settingVisible = false; saveSettings(); return true; }
            return true;
        }
        if (btnGoPlay.contains(tx, ty) && waitingForGoPlay) { waitingForGoPlay = false; gameplayStartTime = System.currentTimeMillis(); return true; }
        if (btnQuit.contains(tx, ty)) { saveProgressPublic(); Toast.makeText(ctx, "Quit - progress disimpan", Toast.LENGTH_SHORT).show(); return true; }
        if (btnPause.contains(tx, ty)) { paused = !paused; return true; }
        if (btnSetting.contains(tx, ty)) { settingVisible = true; return true; }
        if (btnRestart.contains(tx, ty)) { resetGameplay(); return true; }
        if (btnStats.contains(tx, ty)) { statsVisible = !statsVisible; return true; }
        if (btnBuyMG.contains(tx, ty)) { selectedBuyType = 1; selectedTower = null; return true; }
        if (btnBuyLaser.contains(tx, ty)) { selectedBuyType = 2; selectedTower = null; return true; }
        if (btnBuyMissile.contains(tx, ty)) { selectedBuyType = 3; selectedTower = null; return true; }
        if (selectedTower != null) {
            if (btnUpgrade.contains(tx, ty)) {
                if (selectedTower.level >= 3) Toast.makeText(ctx, "Sudah MAX Lv3", Toast.LENGTH_SHORT).show();
                else {
                    float uc = selectedTower.cost * 0.37f;
                    if (gold >= uc) { gold -= uc; selectedTower.doUpgrade(); Toast.makeText(ctx, "Upgrade Lv" + selectedTower.level, Toast.LENGTH_SHORT).show(); }
                    else Toast.makeText(ctx, "Coins kurang", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
            if (btnSell.contains(tx, ty)) { gold += selectedTower.cost * 0.5f; towers.remove(selectedTower); selectedTower = null; return true; }
            if (btnCancelSel.contains(tx, ty)) { selectedTower = null; return true; }
        }
        // Tap peta: pilih tower yg ada, atau pasang baru
        if (!waitingForGoPlay && !paused) {
            float wx = tx / getWidth() * WORLD_W;
            float wy = ty / getHeight() * WORLD_H;
            // cek tower terdekat
            Tower near = null; float best = 99999999;
            for (Tower t : towers) { float d = dist(wx, wy, t.x, t.y); if (d < 6000 && d < best) { best = d; near = t; } }
            if (near != null && selectedBuyType == 0) { selectedTower = near; return true; }
            if (selectedBuyType > 0) {
                Tower tmp = new Tower(wx, wy, selectedBuyType);
                if (gold >= tmp.cost) { gold -= tmp.cost; towers.add(tmp); selectedBuyType = 0; }
                else Toast.makeText(ctx, "Coins kurang! Butuh " + (int)tmp.cost, Toast.LENGTH_SHORT).show();
                return true;
            }
        }
        return true;
    }
    public void resume() { paused = false; }
    public void pause() { paused = true; saveProgressPublic(); }
}
