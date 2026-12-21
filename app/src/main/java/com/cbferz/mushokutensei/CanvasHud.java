package com.cbferz.mushokutensei;

import android.graphics.*;

final class CanvasHud extends Hud {
    Canvas canvas;
    final Rect tile=new Rect();
    final RectF target=new RectF();
    final Path mask=new Path();
    @Override void element(int school,float x,float y,float r){
        Bitmap b=covers[3];
        if(b==null){super.element(school,x,y,r);return;}
        int u=school%4*b.getWidth()/4,v=school/4*b.getHeight()/3;
        tile.set(u,v,u+b.getWidth()/4,v+b.getHeight()/3);
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xffffffff);paint.setFilterBitmap(true);
        mask.rewind();mask.addCircle(x,y,r,Path.Direction.CW);
        target.set(x-r,y-r,x+r,y+r);
        canvas.save();canvas.clipPath(mask);canvas.drawBitmap(b,tile,target,paint);canvas.restore();
    }
    @Override void arc(float x,float y,float r,float progress,float width,int color){
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(width);paint.setColor(color);
        canvas.drawArc(x-r,y-r,x+r,y+r,-90,360*progress,false,paint);
    }
    final Bitmap[] covers=new Bitmap[5];
    void art(int i,float x,float y,float w,float h){
        Bitmap b=covers[Math.min(i,4)];if(b==null)return;
        if(i>=4){
            int u=(i-4)%2*b.getWidth()/2,v=(i-4)/2*b.getHeight()/2;
            tile.set(u+2,v+2,u+b.getWidth()/2-2,v+b.getHeight()/2-2);
            target.set(x,y,x+w,y+h);
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xffffffff);paint.setFilterBitmap(true);
            canvas.drawBitmap(b,tile,target,paint);return;
        }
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
