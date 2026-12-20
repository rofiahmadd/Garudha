package com.example.towdef;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;
public class GameView extends View {
    Paint p = new Paint();
    float WORLD_W = 70000, WORLD_H = 43000;
    float ex = -2000;
    Bitmap[] maps = new Bitmap[4];
    int mapId = 0;
    Random rnd = new Random();

    float[][] slots = {
        {5500,8500},{15500,6500},{25500,8500},{35500,6500},{45500,8500},{55500,6500},{65000,8500},
        {8000,21500},{20000,21500},{32000,21500},{44000,21500},{56000,21500},{65000,21500},
        {5500,34500},{15500,36500},{25500,34500},{35500,36500},{45500,34500},{55500,36500},{65000,34500}
    };
    boolean[] slotIsi = new boolean[20];

    public GameView(Context c){
        super(c);
        // Load 4 artwork map
        maps[0] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map1);
        maps[1] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map2);
        maps[2] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map3);
        maps[3] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map4);
        pickNewMap();
    }

    // GONTA-GANTI TIAP RESTART - iki sing mbah pesen, ojo lali!
    public void pickNewMap(){
        mapId = rnd.nextInt(4); // 0-3 acak
        ex = -2000;
        for(int i=0;i<20;i++) slotIsi[i]=false;
    }
    public void restartWave(){ pickNewMap(); invalidate(); }

    float sx(float wx){ return wx / WORLD_W * getWidth(); }
    float sy(float wy){ return wy / WORLD_H * getHeight(); }

    // Jalur musuh bedo tiap map - ngetutno artwork e
    float pathY(float wx){
        float t = wx / WORLD_W;
        if(mapId==0){ // 1. Double Loop - muter 2x
            return 21500 + (float)Math.sin(t*Math.PI*3)*6500 + (float)Math.sin(t*Math.PI*9)*1800;
        } else if(mapId==1){ // 2. S-Curve - 1 loop gede
            return 21500 + (float)Math.sin(t*Math.PI*2)*8500;
        } else if(mapId==2){ // 3. Zigzag - belokan tajem
            float tri = 1 - Math.abs(1 - (t*6 % 2)); // segitiga naik turun
            return 8000 + tri * 27000;
        } else { // 4. Spiral - muter keong
            return 21500 + (float)Math.sin(t*Math.PI*5)*9000 + (float)Math.cos(t*Math.PI*3)*3000;
        }
    }

    String mapName(){
        if(mapId==0) return "MAP 1 - DOUBLE LOOP";
        if(mapId==1) return "MAP 2 - S-CURVE";
        if(mapId==2) return "MAP 3 - ZIGZAG 2 KRETEK";
        return "MAP 4 - SPIRAL";
    }

    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getAction()==MotionEvent.ACTION_DOWN){
            float wx=e.getX()/getWidth()*WORLD_W;
            float wy=e.getY()/getHeight()*WORLD_H;
            for(int i=0;i<20;i++){
                float dx=wx-slots[i][0], dy=wy-slots[i][1];
                if(Math.sqrt(dx*dx+dy*dy)<3500){ slotIsi[i]=!slotIsi[i]; break; }
            }
        }
        return true;
    }

    @Override protected void onDraw(Canvas cv){
        super.onDraw(cv);
        int W=getWidth(), H=getHeight();
        // 1. BACKGROUND - gambar artwork asli, dudu kotak-kotak maneh!
        if(maps[mapId]!=null){
            cv.drawBitmap(maps[mapId], null, new Rect(0,0,W,H), p);
        } else {
            p.setColor(Color.rgb(95,180,70)); cv.drawRect(0,0,W,H,p);
        }
        // 2. 20 SLOT - tetep neng nduwur gambar, ben iso di-tap
        for(int i=0;i<20;i++){
            float cx=sx(slots[i][0]), cy=sy(slots[i][1]);
            float rad=W*0.042f;
            p.setColor(Color.argb(60,0,0,0)); cv.drawOval(cx-rad,cy+rad*0.5f,cx+rad,cy+rad*0.9f,p);
            p.setColor(Color.rgb(170,170,175)); cv.drawCircle(cx,cy,rad,p);
            p.setColor(Color.rgb(195,195,200)); cv.drawCircle(cx,cy,rad*0.68f,p);
            p.setColor(Color.rgb(120,120,125)); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3);
            cv.drawCircle(cx,cy,rad*0.5f,p); p.setStyle(Paint.Style.FILL);
            if(slotIsi[i]){
                p.setColor(Color.rgb(40,100,220)); cv.drawRect(cx-rad*0.4f,cy-rad*0.6f,cx+rad*0.4f,cy+rad*0.3f,p);
                p.setColor(Color.rgb(180,30,30));
                Path a=new Path(); a.moveTo(cx-rad*0.55f,cy-rad*0.6f); a.lineTo(cx,cy-rad*1.15f); a.lineTo(cx+rad*0.55f,cy-rad*0.6f); a.close(); cv.drawPath(a,p);
            }
        }
        // 3. MUSUH mlaku ngetutno jalur map sing kepilih
        ex+=500; if(ex>WORLD_W+3000){ pickNewMap(); } // nek musuh tekan finish, ganti map anyar!
        float mx=sx(ex), my=sy(pathY(Math.max(0,ex)));
        p.setColor(Color.argb(60,0,0,0)); cv.drawOval(mx-35,my+30,mx+35,my+45,p);
        p.setColor(Color.rgb(200,60,60)); cv.drawCircle(mx,my,32,p);
        p.setColor(Color.WHITE); cv.drawCircle(mx-10,my-5,8,p); cv.drawCircle(mx+10,my-5,8,p);
        p.setColor(Color.BLACK); cv.drawCircle(mx-10,my-5,3,p); cv.drawCircle(mx+10,my-5,3,p);
        // HUD
        p.setColor(Color.argb(170,0,0,0)); cv.drawRoundRect(new RectF(15,15,680,85),20,20,p);
        p.setColor(Color.WHITE); p.setTextSize(36); p.setFakeBoldText(true);
        cv.drawText(mapName()+" - Tap bunderan = tower", 30, 62, p);
        postInvalidateDelayed(16);
    }
}
