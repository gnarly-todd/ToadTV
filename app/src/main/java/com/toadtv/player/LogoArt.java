package com.toadtv.player;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.io.*;
import java.util.Locale;
import com.caverock.androidsvg.SVG;

/** Local vector artwork, independent of fonts provided by a Fire TV firmware or a remote image server. */
final class LogoArt extends Drawable {
 private static final Bitmap[] BRAND=new Bitmap[17];
 static void initialize(android.content.Context context){
  for(int i:new int[]{0,1,2,3,4,6,7,8,9}){
   if(BRAND[i]!=null)continue;
   try{
    String asset="category/"+i+".png";BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
    try(InputStream in=context.getAssets().open(asset)){BitmapFactory.decodeStream(in,null,opt);}
    opt.inSampleSize=1;while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>256)opt.inSampleSize*=2;
    opt.inJustDecodeBounds=false;opt.inPreferredConfig=Bitmap.Config.ARGB_8888;
    Bitmap decoded;try(InputStream in=context.getAssets().open(asset)){decoded=BitmapFactory.decodeStream(in,null,opt);}
    Bitmap bitmap=trim(decoded);if(decoded!=null&&decoded!=bitmap)decoded.recycle();if(bitmap!=null)BRAND[i]=bitmap;
   }catch(Exception e){android.util.Log.w("ToadTVStartup","Using vector fallback for category "+i,e);}catch(OutOfMemoryError e){android.util.Log.w("ToadTVStartup","Artwork memory limit; using vector fallback");break;}
  }
 }
 private final int category, tone;
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 LogoArt(int category,int tone){this.category=category;this.tone=tone;}
 private void fill(int color){p.setColor(color);p.setStyle(Paint.Style.FILL);}
 private void stroke(int color,float width){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 private void label(Canvas c,String s,float size,float y,int color){fill(color);p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,32,y-(p.ascent()+p.descent())/2,p);}
 private void path(Canvas c,float... xy){Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);a.close();c.drawPath(a,p);}
 private void tv(Canvas c){stroke(tone,3.4f);c.drawRoundRect(8,13,56,48,6,6,p);c.drawLine(24,55,40,55,p);c.drawLine(32,48,32,55,p);}
 @Override public void draw(Canvas c){Rect b=getBounds();Bitmap art=category>=0&&category<BRAND.length?BRAND[category]:null;if(art!=null){float z=Math.min(b.width()/(float)art.getWidth(),b.height()/(float)art.getHeight())*.94f;float w=art.getWidth()*z,h=art.getHeight()*z;Paint artPaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);if(category==2)artPaint.setColorFilter(new PorterDuffColorFilter(Color.WHITE,PorterDuff.Mode.SRC_IN));c.drawBitmap(art,null,new RectF(b.exactCenterX()-w/2,b.exactCenterY()-h/2,b.exactCenterX()+w/2,b.exactCenterY()+h/2),artPaint);return;}float scale=Math.min(b.width(),b.height())/64f;if(scale<=0)return;c.save();c.translate(b.centerX()-32*scale,b.centerY()-32*scale);c.scale(scale,scale);
  fill(tone);
  switch(category){
   case 0:c.drawCircle(32,32,26,p);label(c,"abc",25,33,0xff0b1521);break;
   case 1:label(c,"CBS",25,32,tone);break;
   case 2:label(c,"FOX",25,32,0xff00a9e8);break;
   case 3:for(int i=0;i<6;i++){c.save();c.rotate(-75+i*30,32,43);fill(new int[]{0xfff5c74b,0xfff39135,0xffed5260,0xffa76bd7,0xff5599f6,0xff4dcc80}[i]);c.drawRoundRect(25,8,39,39,7,7,p);c.restore();}break;
   case 4:label(c,"USA",25,32,tone);break;
   case 5:fill(0xffe34c38);path(c,12,24,52,24,46,57,18,57);fill(0xfff5f5f5);path(c,19,24,25,24,28,57,23,57);path(c,31,24,37,24,35,57,29,57);path(c,43,24,49,24,41,57,36,57);fill(0xffffe2a5);for(int i=0;i<5;i++)c.drawCircle(14+i*9,19-(i%2)*6,7,p);break;
   case 6:fill(0xff123a70);c.drawRoundRect(3,15,61,49,4,4,p);fill(0xffc52039);c.drawRoundRect(35,15,61,49,4,4,p);fill(0xfff5f5f5);c.drawCircle(12,26,3,p);c.drawCircle(34,23,6,p);path(c,29,29,39,29,47,43,39,43,35,36,27,46,17,46,26,34,16,29,19,25);stroke(0xfff5f5f5,2);c.drawRoundRect(3,15,61,49,4,4,p);break;
   case 7:fill(0xff17488a);c.drawRoundRect(18,3,46,61,4,4,p);fill(0xffc92a42);c.drawRoundRect(32,3,46,61,4,4,p);fill(0xfff5f5f5);c.drawCircle(31,14,5,p);path(c,27,20,34,20,38,34,34,40,38,54,33,54,28,41,24,54,20,54,25,33,20,27,23,23);c.drawCircle(39,33,4,p);stroke(0xfff5f5f5,2);c.drawRoundRect(18,3,46,61,4,4,p);break;
   case 8:fill(0xfff5f5f5);path(c,9,8,22,11,32,5,42,11,55,8,55,35,49,47,32,60,15,47,9,35);fill(0xff18375d);path(c,13,13,23,16,32,10,41,16,51,13,51,29,13,29);label(c,"★",17,20,0xfff5f5f5);label(c,"NFL",20,38,0xffb71d35);break;
   case 9:fill(0xffe4e9ef);path(c,7,7,20,12,32,5,44,12,57,7,54,37,47,49,32,60,17,49,10,37);fill(0xff101820);path(c,12,13,21,17,32,11,43,17,52,13,49,35,43,46,32,54,21,46,15,35);c.save();c.rotate(-18,32,32);label(c,"NHL",19,32,0xfff5f5f5);c.restore();break;
   case 10:stroke(tone,3);c.drawCircle(32,32,25,p);fill(tone);path(c,32,21,43,29,39,42,25,42,21,29);stroke(tone,2.5f);c.drawLine(32,21,32,7,p);c.drawLine(43,29,56,25,p);c.drawLine(39,42,47,52,p);c.drawLine(25,42,17,52,p);c.drawLine(21,29,8,25,p);break;
   case 11:stroke(tone,3);c.drawArc(8,8,56,56,210,120,false,p);c.drawArc(17,17,47,47,210,120,false,p);c.drawArc(8,8,56,56,30,120,false,p);c.drawArc(17,17,47,47,30,120,false,p);fill(tone);c.drawCircle(32,32,6,p);break;
   case 12:stroke(tone,3);c.drawRoundRect(5,12,59,52,7,7,p);fill(tone);c.drawCircle(32,32,9,p);break;
   case 13:stroke(tone,3);c.drawRoundRect(9,27,55,53,4,4,p);c.drawLine(9,37,55,37,p);c.save();c.rotate(-12,10,26);c.drawRoundRect(9,15,55,26,2,2,p);for(int i=15;i<53;i+=12)c.drawLine(i,15,i+6,26,p);c.restore();break;
   case 14:tv(c);stroke(tone,3);c.drawLine(32,13,20,3,p);c.drawLine(32,13,44,3,p);break;
   case 15:stroke(tone,3);c.drawCircle(32,32,25,p);c.drawOval(20,7,44,57,p);c.drawLine(7,32,57,32,p);c.drawArc(8,12,56,34,0,180,false,p);c.drawArc(8,30,56,52,180,180,false,p);break;
   case 16:stroke(tone,5);c.drawArc(19,6,45,43,180,180,false,p);fill(tone);c.drawRoundRect(10,27,54,58,6,6,p);fill(0xff542b36);c.drawCircle(32,39,4,p);c.drawRect(30,39,34,49,p);break;
   case 18:tv(c);label(c,"4K",22,30,tone);break;
   case 19:stroke(tone,3);c.drawRoundRect(5,12,59,53,5,5,p);for(int y=22;y<=43;y+=10){c.drawLine(15,y,21,y,p);c.drawLine(28,y,49,y,p);}break;
   default:tv(c);fill(tone);path(c,26,20,43,31,26,42);
  }c.restore();}
 @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();}
 @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 @Override public int getIntrinsicWidth(){return 64;}
 @Override public int getIntrinsicHeight(){return 64;}
 static int index(String name){for(int i=0;i<Playlist.CATEGORIES.length;i++)if(Playlist.CATEGORIES[i].equals(name))return i;return -1;}
 static int tone(int i){return i==16?0xffffa3a3:0xfff5f7fa;}
 static Bitmap decode(byte[] data)throws Exception {
  BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,opt);
  Bitmap bitmap=null;
  if(opt.outWidth>0&&opt.outHeight>0){if(opt.outWidth>16384||opt.outHeight>16384)return null;opt.inSampleSize=1;while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>256)opt.inSampleSize*=2;opt.inJustDecodeBounds=false;opt.inPreferredConfig=Bitmap.Config.ARGB_8888;bitmap=BitmapFactory.decodeByteArray(data,0,data.length,opt);}
  else {String start=new String(data,0,Math.min(data.length,4096),java.nio.charset.StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);if(start.contains("<svg")&&!start.contains("<!doctype")&&!start.contains("<!entity")){SVG svg=SVG.getFromInputStream(new ByteArrayInputStream(data));float ratio=svg.getDocumentAspectRatio();if(!(ratio>0)||Float.isInfinite(ratio)||Float.isNaN(ratio))ratio=1;int w=ratio>=1?256:Math.max(1,(int)(256*ratio)),h=ratio>=1?Math.max(1,(int)(256/ratio)):256;bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);svg.setDocumentWidth(w);svg.setDocumentHeight(h);svg.renderToCanvas(new Canvas(bitmap));}}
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