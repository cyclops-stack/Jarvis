package dev.local.jarvis;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Voice monitor and navigation icons, drawn at the device's pixel density. */
final class Artwork extends View {
    static final int ORB = 0, MIC = 1, LIST = 2, SETTINGS = 3;
    private static final float[] WAVE = {7,13,21,10,17,24,13,8,5};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int icon, color;
    private float energy;
    private boolean active;
    Artwork(Context context, int icon, int color) {
        super(context);
        this.icon = icon;
        this.color = color;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void level(boolean listening, float value) {
        if (active == listening && (!listening || Math.abs(energy - value) < 0.01f)) return;
        active = listening;
        energy = 0.6f * energy + 0.4f * value;
        invalidate();
    }
    private void stroke(float width, int tint) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(tint);
    }
    private void fill(int tint) { p.setStyle(Paint.Style.FILL); p.setColor(tint); }
    @Override protected void onDraw(Canvas c) {
        c.translate(getWidth()/2f, getHeight()/2f);
        if (icon == ORB) {
            float sc = Math.min(getHeight()/194f, getWidth()/310f);
            c.scale(sc, sc);
            float r = 66 + energy * 7;
            fill(0xffffffff);
            p.setShader(new RadialGradient(0,0, 102, active ? 0xaa0d9c87 : 0x77116e70, 0x000d9a92, Shader.TileMode.CLAMP));
            c.drawCircle(0,0,102,p);
            p.setShader(null);
            for (int i = 0; i < 100; i++) {
                stroke(1.3f, i % 5 == 0 ? 0xff4fa89e : 0xff285052);
                c.drawLine(0, -r-11, 0, -r-(i % 5 == 0 ? 16 : 13), p);
                c.rotate(3.6f);
            }
            stroke(1.4f, 0xff235557);
            c.drawCircle(0,0,r,p);
            stroke(2.6f, 0xff70e7cc);
            for (int i = 0; i < 2; i++) c.drawArc(-r,-r,r,r, i*180+16,60,false,p);
            fill(0xff102d34);
            p.setShader(new LinearGradient(0,-55,0,55,0xff1a4143,0xff0c1d26,Shader.TileMode.CLAMP));
            c.drawCircle(0,0,55,p);
            p.setShader(null);
            stroke(1,0xff306460);
            c.drawCircle(0,0,55,p);
            for (int i = -4; i <= 4; i++) {
                float h = WAVE[i+4];
                h *= 0.85f + energy * (i % 2 == 0 ? .55f : .95f);
                stroke(4.1f, active ? 0xff8affdf : 0xff6fe6cc);
                c.drawLine(i * 6.8f,-h,i * 6.8f,h,p);
            }
            for (int i = 0; i < 2; i++) {
                for (int j = 0; j < 12; j++) {
                    float h = (float)(1 + (12-j)*(.13 + energy * Math.abs(Math.sin(j*1.7))));
                    stroke(1.9f, j < 6 ? 0xff326e6b : 0xff1e3e44);
                    c.drawLine(95+j*5, -h, 95+j*5, h, p);
                }
                c.scale(-1,1);
            }
        } else {
            float scale = Math.min(getHeight(),getWidth())/24f;
            c.scale(scale,scale);
            stroke(1.9f,color);
            if (icon == MIC) {
                c.drawRoundRect(-3.5f,-10,3.5f,2,3.5f,3.5f,p);
                c.drawArc(-7,-8,7,6,0,180,false,p);
                c.drawLine(0,6,0,10,p);
            } else if (icon == LIST) {
                for (int i = -6; i <= 6; i += 6) {
                    c.drawPoint(-9,i,p);
                    c.drawLine(-4,i,9,i,p);
                }
            } else {
                for (int i = -6; i <= 6; i += 6) {
                    int knob = i == 0 ? 4 : -4;
                    c.drawLine(-9,i,knob-2,i,p);
                    c.drawLine(knob+2,i,9,i,p);
                    c.drawCircle(knob,i,2,p);
                }
            }
        }
    }
}
