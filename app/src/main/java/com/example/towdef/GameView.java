package com.example.towdef;
import android.content.Context;
import android.graphics.*;
import android.view.*;
public class GameView extends View {
    Paint p = new Paint();
    float WORLD_W = 70000, WORLD_H = 43000;
    float ex = -2000;
    float[][] slots = {
        {5500,8500},{15500,6500},{25500,8500},{35500,6500},{45500,8500},{55500,6500},{65000,8500},
        {8000,21500},{20000,21500},{32000,21500},{44000,21500},{56000,21500},{65000,21500},
        {5500,34500},{15500,36500},{25500,34500},{35500,36500},{45500,34500},{55500,36500},{65000,34500}
    };
    boolean[] slotIsi = new boolean[20];
    public GameView(Context c){ super(c); }
    float sx(float wx){ return wx / WORLD_W * getWidth(); }
    float sy(float wy){ return wy / WORLD_H * getHeight(); }
    float pathY(float wx){ return 21500 + (float)Math.sin(wx / 70000 * Math.PI * 3) * 6500; }
    int hash(int x,int y){ int h=x*31+y*17; h=(h^ (h>>16))*12345; if(h<0) h=-h; return h%100; }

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

    void drawOmah(Canvas cv,float wx,float wy){
        float cx=sx(wx), cy=sy(wy);
        p.setColor(Color.argb(50,0,0,0)); cv.drawOval(cx-90,cy+50,cx+90,cy+80,p);
        p.setColor(Color.rgb(180,130,70)); cv.drawRect(cx-80,cy-20,cx+80,cy+60,p);
        p.setColor(Color.rgb(160,70,35));
        Path a=new Path(); a.moveTo(cx-100,cy-20); a.lineTo(cx,cy-90); a.lineTo(cx+100,cy-20); a.close(); cv.drawPath(a,p);
        p.setColor(Color.rgb(90,50,20)); cv.drawRect(cx-20,cy+5,cx+20,cy+60,p);
        p.setColor(Color.YELLOW); cv.drawRect(cx-65,cy+0,cx-35,cy+30,p); cv.drawRect(cx+35,cy+0,cx+65,cy+30,p);
    }

    @Override protected void onDraw(Canvas cv){
        super.onDraw(cv);
        int W=getWidth(), H=getHeight();
        // 1. RUMPUT belang - stabil, ora kedip
        for(int y=0;y<8;y++) for(int x=0;x<14;x++){
            int h=hash(x,y);
            if(h<33) p.setColor(Color.rgb(95,180,70));
            else if(h<66) p.setColor(Color.rgb(75,160,55));
            else p.setColor(Color.rgb(115,200,85));
            cv.drawRect(x*W/14,y*H/8,(x+1)*W/14,(y+1)*H/8,p);
        }
        // 2. JALAN MELOK-MELOK
        Path jalan=new Path();
        for(float wx=0;wx<=WORLD_W;wx+=1000){
            float x=sx(wx), y=sy(pathY(wx));
            if(wx==0) jalan.moveTo(x,y-90); else jalan.lineTo(x,y-90);
        }
        for(float wx=WORLD_W;wx>=0;wx-=1000){
            float x=sx(wx), y=sy(pathY(wx)); jalan.lineTo(x,y+90);
        }
        jalan.close();
        p.setColor(Color.rgb(195,155,90)); cv.drawPath(jalan,p);
        // 3. BUKIT + WATU
        float[][] bukit={{12000,5000},{58000,4500},{18000,39000},{52000,39000}};
        for(float[] b:bukit){
            float cx=sx(b[0]), cy=sy(b[1]);
            p.setColor(Color.rgb(70,150,55)); cv.drawOval(cx-180,cy-60,cx+180,cy+60,p);
            p.setColor(Color.rgb(110,200,80)); cv.drawOval(cx-120,cy-70,cx+60,cy+10,p);
        }
        p.setColor(Color.rgb(150,150,155));
        float[][] watu={{9000,12000},{48000,12000},{12000,30000},{60000,32000}};
        for(float[] w:watu){ float cx=sx(w[0]), cy=sy(w[1]); cv.drawOval(cx-35,cy-20,cx+35,cy+20,p); }
        // 4. OMAH 4 pojok
        drawOmah(cv,3500,4500); drawOmah(cv,66500,4200); drawOmah(cv,3500,38500); drawOmah(cv,66500,38800);
        // 5. 20 SLOT BUNDERAN WATU
        for(int i=0;i<20;i++){
            float cx=sx(slots[i][0]), cy=sy(slots[i][1]);
            float rad=W*0.045f;
            p.setColor(Color.argb(60,0,0,0)); cv.drawOval(cx-rad,cy+rad*0.5f,cx+rad,cy+rad*0.9f,p);
            p.setColor(Color.rgb(170,170,175)); cv.drawCircle(cx,cy,rad,p);
            p.setColor(Color.rgb(195,195,200)); cv.drawCircle(cx,cy,rad*0.68f,p);
            if(slotIsi[i]){
                p.setColor(Color.rgb(40,100,220)); cv.drawRect(cx-rad*0.4f,cy-rad*0.6f,cx+rad*0.4f,cy+rad*0.3f,p);
                p.setColor(Color.rgb(180,30,30));
                Path a=new Path(); a.moveTo(cx-rad*0.55f,cy-rad*0.6f); a.lineTo(cx,cy-rad*1.15f); a.lineTo(cx+rad*0.55f,cy-rad*0.6f); a.close(); cv.drawPath(a,p);
                p.setColor(Color.rgb(30,30,30)); cv.drawRect(cx,cy-rad*0.3f,cx+rad*0.7f,cy-rad*0.05f,p);
            }
        }
        // 6. MUSUH mlaku ngetutno jalan
        ex+=500; if(ex>WORLD_W+3000) ex=-3000;
        float mx=sx(ex), my=sy(pathY(Math.max(0,ex)));
        p.setColor(Color.rgb(200,60,60)); cv.drawCircle(mx,my,32,p);
        p.setColor(Color.WHITE); cv.drawCircle(mx-10,my-5,8,p); cv.drawCircle(mx+10,my-5,8,p);
        p.setColor(Color.BLACK); cv.drawCircle(mx-10,my-5,3,p); cv.drawCircle(mx+10,my-5,3,p);
        // HUD
        p.setColor(Color.argb(170,0,0,0)); cv.drawRoundRect(new RectF(15,15,620,85),20,20,p);
        p.setColor(Color.WHITE); p.setTextSize(38); p.setFakeBoldText(true);
        cv.drawText("ARENA 70000 x 43000 - Tap bunderan = tower", 30, 62, p);
        postInvalidateDelayed(16);
    }
}
