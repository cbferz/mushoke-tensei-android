package com.cbferz.mushokutensei;

import android.graphics.*;

final class CanvasHud extends Hud {
    Canvas canvas;
    final Bitmap[] covers=new Bitmap[3];
    void art(int i,float x,float y,float w,float h){
        Bitmap b=covers[i];if(b==null)return;
        float scale=Math.max(w/b.getWidth(),h/b.getHeight());
        float dx=(b.getWidth()*scale-w)*.5f,dy=(b.getHeight()*scale-h)*.5f;
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xffffffff);paint.setFilterBitmap(true);
        canvas.save();canvas.clipRect(x,y,x+w,y+h);
        canvas.drawBitmap(b,null,new RectF(x-dx,y-dy,x+w+dx,y+h+dy),paint);canvas.restore();
    }
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Typeface face=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    final Typeface titleFace=Typeface.create("serif",Typeface.NORMAL);
    void rect(float x,float y,float a,float b,float r,int c){
        paint.setStyle(Paint.Style.FILL);paint.setColor(c);canvas.drawRoundRect(x,y,x+a,y+b,r,r,paint);
    }
    void line(float x,float y,float a,float b,float stroke,int c){
        paint.setStrokeWidth(stroke);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(c);canvas.drawLine(x,y,a,b,paint);
    }
    void circle(float x,float y,float r,float stroke,int c){
        paint.setStyle(stroke==0?Paint.Style.FILL:Paint.Style.STROKE);paint.setStrokeWidth(stroke);
        paint.setColor(c);canvas.drawCircle(x,y,r,paint);
    }
    void label(String s,float x,float y,float size,int c,int align,boolean serif){
        paint.setStyle(Paint.Style.FILL);paint.setColor(c);paint.setTypeface(serif?titleFace:face);
        paint.setTextSize(size);paint.setTextAlign(align==1?Paint.Align.CENTER:Paint.Align.LEFT);
        canvas.drawText(s,x,y-(paint.ascent()+paint.descent())*.5f,paint);
    }
    float measure(String text,float size){paint.setTypeface(face);paint.setTextSize(size);return paint.measureText(text);}
    void fade(float to,int left,int right){
        paint.setShader(new LinearGradient(0,0,to,0,left,right,Shader.TileMode.CLAMP));
        rect(-200,-350,to+200,1420,0,0xffffffff);paint.setShader(null);
    }
}
