package com.example.towdef;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.util.Random;

public class GameView extends View {

    float WORLD_W = 70000;
    float WORLD_H = 43000;

    Bitmap[] maps = new Bitmap[4];
    int mapId = 0;
    Random rnd = new Random();

    // ===== ZOOMABLE =====
    float zoom = 1.0f;
    float offX = 0, offY = 0;
    float lastDist = 0;
    float lastX = 0, lastY = 0;
    boolean isZooming = false;
    long lastTapTime = 0;

    // ===== MUSUH - WIS DICILIKNO 35% + DIALONNO 40% =====
    float enemyDist = 0;
    float enemySpeed = 72; // mau 180, saiki 72 = 40% sing saiki, luwih alon
    float enemyR = 11.2f; // mau 32, saiki 11.2 = 35% sing saiki, luwih cilik

    float[][] slots = {
        {5500,8500},{15500,6500},{25500,8500},{35500,6500},{45500,8500},{55500,6500},{65000,8500},
        {8000,21500},{20000,21500},{32000,21500},{44000,21500},{56000,21500},{65000,21500},
        {5500,34500},{15500,36500},{25500,34500},{35500,36500},{45500,34500},{55500,36500},{65000,34500}
    };
    boolean[] slotIsi = new boolean[20];

    Paint p = new Paint();

    float[][][] paths = {
        { // MAP 1 - DOUBLE LOOP
            {-2000,21500},{8000,21500},{12000,15000},{16000,12000},{20000,15000},{16000,22000},{12000,26000},{18000,29000},{28000,26000},{34000,21500},{38000,15000},{43000,12000},{47000,15000},{43000,22000},{39000,26000},{45000,29000},{56000,26000},{65000,21500},{72000,21500}
        },
        { // MAP 2 - S-CURVE
            {-2000,28000},{8000,28000},{15000,22000},{22000,15000},{30000,15000},{35000,21000},{30000,28000},{35000,33000},{45000,33000},{55000,26000},{62000,18000},{72000,18000}
        },
        { // MAP 3 - ZIGZAG 2 KRETEK
            {-2000,10000},{10000,10000},{15000,20000},{8000,26000},{16000,33000},{28000,33000},{35000,24000},{28000,15000},{40000,12000},{48000,20000},{42000,30000},{52000,34000},{65000,34000},{72000,34000}
        },
        { // MAP 4 - SPIRAL
            {-2000,21500},{10000,21500},{18000,13000},{30000,10000},{42000,13000},{47000,21500},{42000,30000},{30000,33000},{22000,28000},{28000,21000},{36000,20000},{40000,23000},{36000,27000},{30000,26000},{35000,21500},{55000,21500},{72000,21500}
        }
    };

    public GameView(Context c) {
        super(c);
        p.setAntiAlias(true);
        try {
            maps[0] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map1);
            maps[1] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map2);
            maps[2] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map3);
            maps[3] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map4);
        } catch (Exception e) { }
        pickNewMap();
    }

    public void pickNewMap() {
        mapId = rnd.nextInt(4);
        enemyDist = 0;
        zoom = 1.0f; offX = 0; offY = 0;
        for (int i = 0; i < 20; i++) slotIsi[i] = false;
    }
    public void restartWave() { pickNewMap(); invalidate(); }

    float sx(float wx) { return wx / WORLD_W * getWidth(); }
    float sy(float wy) { return wy / WORLD_H * getHeight(); }

    String mapName() {
        if (mapId == 0) return "MAP 1 - DOUBLE LOOP";
        if (mapId == 1) return "MAP 2 - S-CURVE";
        if (mapId == 2) return "MAP 3 - ZIGZAG 2 KRETEK";
        return "MAP 4 - SPIRAL";
    }

    float[] posOnPath(float dist) {
        float[][] path = paths[mapId];
        float remain = dist;
        for (int i = 0; i < path.length - 1; i++) {
            float x1 = path[i][0], y1 = path[i][1];
            float x2 = path[i+1][0], y2 = path[i+1][1];
            float seg = (float) Math.sqrt((x2-x1)*(x2-x1)+(y2-y1)*(y2-y1));
            if (remain <= seg) {
                float t = seg == 0 ? 0 : remain / seg;
                return new float[]{ x1 + (x2-x1)*t, y1 + (y2-y1)*t };
            }
            remain -= seg;
        }
        float[] last = path[path.length-1];
        return new float[]{ last[0], last[1] };
    }
    float pathTotalLength() {
        float[][] path = paths[mapId];
        float total = 0;
        for (int i = 0; i < path.length-1; i++) {
            float dx = path[i+1][0]-path[i][0];
            float dy = path[i+1][1]-path[i][1];
            total += Math.sqrt(dx*dx+dy*dy);
        }
        return total;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getPointerCount() == 2) {
            float dx = e.getX(0)-e.getX(1);
            float dy = e.getY(0)-e.getY(1);
            float dist = (float) Math.sqrt(dx*dx+dy*dy);
            if (e.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN) { lastDist = dist; isZooming = true; }
            else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && lastDist > 0) {
                zoom *= dist / lastDist;
                if (zoom < 1.0f) zoom = 1.0f;
                if (zoom > 4.0f) zoom = 4.0f;
                lastDist = dist;
                if (zoom == 1.0f) { offX = 0; offY = 0; }
                invalidate();
            }
            return true;
        }
        if (e.getAction() == MotionEvent.ACTION_DOWN) { lastX = e.getX(); lastY = e.getY(); isZooming = false; }
        if (e.getAction() == MotionEvent.ACTION_MOVE && !isZooming && zoom > 1.0f) {
            offX += e.getX()-lastX; offY += e.getY()-lastY;
            lastX = e.getX(); lastY = e.getY();
            float maxX = getWidth()*(zoom-1)/2, maxY = getHeight()*(zoom-1)/2;
            if (offX>maxX) offX=maxX; if (offX<-maxX) offX=-maxX;
            if (offY>maxY) offY=maxY; if (offY<-maxY) offY=-maxY;
            return true;
        }
        if (e.getAction() == MotionEvent.ACTION_UP && !isZooming) {
            long now = System.currentTimeMillis();
            if (now - lastTapTime < 300) { zoom=1.0f; offX=0; offY=0; lastTapTime=0; invalidate(); return true; }
            lastTapTime = now;
            float scX = (e.getX()-getWidth()/2-offX)/zoom + getWidth()/2;
            float scY = (e.getY()-getHeight()/2-offY)/zoom + getHeight()/2;
            float wx = scX/getWidth()*WORLD_W;
            float wy = scY/getHeight()*WORLD_H;
            for (int i=0;i<20;i++) {
                float ddx=wx-slots[i][0], ddy=wy-slots[i][1];
                if (Math.sqrt(ddx*ddx+ddy*ddy)<4000) { slotIsi[i]=!slotIsi[i]; break; }
            }
            invalidate();
        }
        return true;
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        int W = getWidth(), H = getHeight();
        if (W==0||H==0) return;

        cv.save();
        cv.translate(W/2f+offX, H/2f+offY);
        cv.scale(zoom, zoom);
        cv.translate(-W/2f, -H/2f);

        if (maps[mapId]!=null) {
            cv.drawBitmap(maps[mapId], null, new Rect(0,0,W,H), p);
        } else {
            p.setColor(Color.rgb(95,180,70)); cv.drawRect(0,0,W,H,p);
        }

        // SLOT - ora ono bunderan grey maneh
        for (int i=0;i<20;i++) {
            float cx=sx(slots[i][0]), cy=sy(slots[i][1]);
            float rad=W*0.042f;
            if (!slotIsi[i]) {
                p.setColor(Color.argb(45,255,255,255));
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
                cv.drawCircle(cx,cy,rad*0.55f,p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.argb(60,255,255,255));
                cv.drawCircle(cx,cy,4,p);
            } else {
                p.setColor(Color.argb(90,0,0,0));
                cv.drawOval(cx-rad*0.6f,cy+rad*0.4f,cx+rad*0.6f,cy+rad*0.7f,p);
                p.setColor(Color.rgb(60,90,160));
                cv.drawRect(cx-rad*0.38f,cy-rad*0.45f,cx+rad*0.38f,cy+rad*0.35f,p);
                p.setColor(Color.rgb(200,50,50));
                Path a=new Path();
                a.moveTo(cx-rad*0.55f,cy-rad*0.45f); a.lineTo(cx,cy-rad*1.05f); a.lineTo(cx+rad*0.55f,cy-rad*0.45f); a.close();
                cv.drawPath(a,p);
                p.setColor(Color.rgb(255,220,80));
                cv.drawCircle(cx,cy-rad*0.05f,rad*0.12f,p);
            }
        }

        // MUSUH - CILIK 35% + ALON 40%
        enemyDist += enemySpeed;
        if (enemyDist > pathTotalLength()) { pickNewMap(); }
        float[] pos = posOnPath(enemyDist);
        float mx = sx(pos[0]), my = sy(pos[1]);
        float r = enemyR;
        p.setColor(Color.argb(60,0,0,0));
        cv.drawOval(mx-r*1.1f,my+r*0.9f,mx+r*1.1f,my+r*1.4f,p);
        p.setColor(Color.rgb(200,60,60));
        cv.drawCircle(mx,my,r,p);
        p.setColor(Color.WHITE);
        cv.drawCircle(mx-r*0.32f,my-r*0.15f,r*0.25f,p);
        cv.drawCircle(mx+r*0.32f,my-r*0.15f,r*0.25f,p);
        p.setColor(Color.BLACK);
        cv.drawCircle(mx-r*0.32f,my-r*0.15f,r*0.10f,p);
        cv.drawCircle(mx+r*0.32f,my-r*0.15f,r*0.10f,p);

        cv.restore();

        p.setColor(Color.argb(170,0,0,0));
        cv.drawRoundRect(new RectF(15,15,720,85),20,20,p);
        p.setColor(Color.WHITE); p.setTextSize(34); p.setFakeBoldText(true);
        cv.drawText(mapName()+" - Cubit=Zoom | Geser=Pan | Tap2x=Reset",30,62,p);

        postInvalidateDelayed(16);
    }
}
