package com.toadtv.player;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.io.*;
import java.util.Locale;
import com.caverock.androidsvg.SVG;

/** Local vector artwork, independent of fonts provided by a Fire TV firmware or a remote image server. */
final class LogoArt extends Drawable {
 private final int category, tone;
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 LogoArt(int category,int tone){this.category=category;this.tone=tone;}
 private void fill(int color){p.setColor(color);p.setStyle(Paint.Style.FILL);}
 private void stroke(int color,float width){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 private void label(Canvas c,String s,float size,float y,int color){fill(color);p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,32,y-(p.ascent()+p.descent())/2,p);}
 private void path(Canvas c,float... xy){Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);a.close();c.drawPath(a,p);}
 private void tv(Canvas c){stroke(tone,3.4f);c.drawRoundRect(8,13,56,48,6,6,p);c.drawLine(24,55,40,55,p);c.drawLine(32,48,32,55,p);}
 @Override public void draw(Canvas c){Rect b=getBounds();float scale=Math.min(b.width(),b.height())/64f;if(scale<=0)return;c.save();c.translate(b.centerX()-32*scale,b.centerY()-32*scale);c.scale(scale,scale);
  fill(tone);
  switch(category){
   case 0:c.drawCircle(32,32,26,p);label(c,"abc",25,33,0xff0b1521);break;
   case 1:Path eye=new Path();eye.moveTo(3,32);eye.quadTo(32,-1,61,32);eye.quadTo(32,65,3,32);c.drawPath(eye,p);fill(0xff0b1521);c.drawCircle(32,32,16,p);fill(tone);c.drawCircle(32,32,10,p);break;
   case 2:label(c,"FOX",25,31,tone);stroke(tone,3);c.drawLine(9,47,55,47,p);break;
   case 3:for(int i=0;i<6;i++){c.save();c.rotate(-75+i*30,32,44);fill(new int[]{0xfff5c74b,0xfff39135,0xffed5260,0xffa76bd7,0xff5599f6,0xff4dcc80}[i]);c.drawOval(26,9,38,36,p);c.restore();}fill(tone);c.drawCircle(32,46,4,p);break;
   case 4:tv(c);label(c,"USA",16,30,tone);break;
   case 5:tv(c);fill(tone);path(c,26,20,43,31,26,42);break;
   case 6:stroke(tone,3);c.drawCircle(32,32,25,p);c.drawArc(2,10,32,54,-70,140,false,p);c.drawArc(32,10,62,54,110,140,false,p);break;
   case 7:stroke(tone,3);c.drawCircle(32,32,25,p);c.drawLine(7,32,57,32,p);c.drawLine(32,7,32,57,p);c.drawArc(3,6,39,58,-90,180,false,p);c.drawArc(25,6,61,58,90,180,false,p);break;
   case 8:c.save();c.rotate(-35,32,32);stroke(tone,3);c.drawOval(7,17,57,47,p);c.drawLine(18,32,46,32,p);for(int i=22;i<=42;i+=5)c.drawLine(i,27,i,37,p);c.restore();break;
   case 9:stroke(tone,4);c.drawLine(47,7,24,45,p);c.drawLine(24,45,9,45,p);fill(tone);c.drawOval(35,43,59,53,p);break;
   case 10:stroke(tone,3);c.drawCircle(32,32,25,p);fill(tone);path(c,32,21,43,29,39,42,25,42,21,29);stroke(tone,2.5f);c.drawLine(32,21,32,7,p);c.drawLine(43,29,56,25,p);c.drawLine(39,42,47,52,p);c.drawLine(25,42,17,52,p);c.drawLine(21,29,8,25,p);break;
   case 11:stroke(tone,3);c.drawArc(8,8,56,56,210,120,false,p);c.drawArc(17,17,47,47,210,120,false,p);c.drawArc(8,8,56,56,30,120,false,p);c.drawArc(17,17,47,47,30,120,false,p);fill(tone);c.drawCircle(32,32,6,p);break;
   case 12:stroke(tone,3);c.drawRoundRect(5,12,59,52,7,7,p);fill(tone);c.drawCircle(32,32,9,p);break;
   case 13:stroke(tone,3);c.drawRoundRect(9,27,55,53,4,4,p);c.drawLine(9,37,55,37,p);c.save();c.rotate(-12,10,26);c.drawRoundRect(9,15,55,26,2,2,p);for(int i=15;i<53;i+=12)c.drawLine(i,15,i+6,26,p);c.restore();break;
   case 14:tv(c);label(c,"24/7",16,31,tone);break;
   case 15:stroke(tone,3);c.drawCircle(32,32,25,p);c.drawOval(20,7,44,57,p);c.drawLine(7,32,57,32,p);c.drawArc(8,12,56,34,0,180,false,p);c.drawArc(8,30,56,52,180,180,false,p);break;
   case 16:stroke(tone,4);c.drawRoundRect(12,28,52,57,6,6,p);c.drawArc(20,7,44,44,180,180,false,p);fill(tone);c.drawCircle(32,40,4,p);c.drawRect(30,40,34,49,p);break;
   default:tv(c);fill(tone);path(c,26,20,43,31,26,42);
  }c.restore();}
 @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();}
 @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 @Override public int getIntrinsicWidth(){return 64;}
 @Override public int getIntrinsicHeight(){return 64;}
 static int index(String name){for(int i=0;i<Playlist.CATEGORIES.length;i++)if(Playlist.CATEGORIES[i].equals(name))return i;return -1;}
 static int tone(int i){return i<0?0xffa6bacb:i<6?0xff14b8a6:i<13?0xff8df950:i<15?0xff82aaff:i==15?0xffbdabff:0xffffa3a3;}
 static Bitmap decode(byte[] data)throws Exception {
  BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,opt);
  Bitmap bitmap=null;
  if(opt.outWidth>0&&opt.outHeight>0){opt.inSampleSize=1;while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>512)opt.inSampleSize*=2;opt.inJustDecodeBounds=false;opt.inPreferredConfig=Bitmap.Config.ARGB_8888;bitmap=BitmapFactory.decodeByteArray(data,0,data.length,opt);}
  else {String start=new String(data,0,Math.min(data.length,4096),java.nio.charset.StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);if(start.contains("<svg")&&!start.contains("<!doctype")&&!start.contains("<!entity")){SVG svg=SVG.getFromInputStream(new ByteArrayInputStream(data));float ratio=svg.getDocumentAspectRatio();if(!(ratio>0)||Float.isInfinite(ratio)||Float.isNaN(ratio))ratio=1;int w=ratio>=1?384:Math.max(1,(int)(384*ratio)),h=ratio>=1?Math.max(1,(int)(384/ratio)):384;bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);svg.setDocumentWidth(w);svg.setDocumentHeight(h);svg.renderToCanvas(new Canvas(bitmap));}}
  return trim(bitmap);
 }
 static boolean needsDarkBackground(Bitmap b){
  int w=b.getWidth(),h=b.getHeight(),step=Math.max(1,Math.min(w,h)/64),bright=0,dark=0,transparent=0,total=0;
  for(int y=0;y<h;y+=step)for(int x=0;x<w;x+=step){int c=b.getPixel(x,y);total++;if(Color.alpha(c)<80){transparent++;continue;}int lum=(Color.red(c)*299+Color.green(c)*587+Color.blue(c)*114)/1000;if(lum>205)bright++;else if(lum<100)dark++;}
  return transparent>total/20&&bright>dark*2;
 }
 static Bitmap trim(Bitmap b){if(b==null)return null;int w=b.getWidth(),h=b.getHeight();if(w<1||h<1)return null;
  int[] pixels=new int[w*h];b.getPixels(pixels,0,w,0,0,w,h);
  int l=w,t=h,r=-1,d=-1;for(int y=0;y<h;y++)for(int x=0;x<w;x++){if(Color.alpha(pixels[y*w+x])>20){l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);d=Math.max(d,y);}}
  if(r<l||d<t)return null;
  // Trim only genuinely transparent outer padding, never crop visible artwork.
  if(l==0&&t==0&&r==w-1&&d==h-1)return b;
  return Bitmap.createBitmap(b,l,t,r-l+1,d-t+1);
 }
}