
package hr.pmm.game;

import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.media.*;
import java.util.*;

public class MainActivity extends Activity {
    Board board;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(5,23,40));
        getWindow().setNavigationBarColor(Color.rgb(5,23,40));
        board = new Board(this);
        setContentView(board);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (board != null) {
            board.paused = true;
            board.music.stop();
            board.pauseBackground();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (board != null) {
            board.music.start();
            board.resumeBackground();
        }
    }

    @Override
    protected void onDestroy() {
        if (board != null) {
            board.releaseBackground();
            board.music.stop();
        }
        super.onDestroy();
    }

    static class Board extends View {
        final int COLS=18, ROWS=28;
        final int navy=0xff061c31, blue=0xff0879b5;
        final int ice=0xffe7f8ff, white=Color.WHITE;

        Paint p=new Paint(3);
        Random rng=new Random();
        ArrayList<Point> body=new ArrayList<>();

        Music music=new Music();
        MediaPlayer backgroundMusic;
        SharedPreferences pref;

        int vx=1,vy=0,nx=1,ny=0;
        int fx=10,fy=10,score=0,best;

        boolean paused=true,ended=false;
        boolean muted=false,started=false;

        float downX,downY,scale,ox,oy,cell;
        long tick=0,kmeUntil=0;

        Board(Context ctx) {
            super(ctx);

            pref=ctx.getSharedPreferences("pmm",0);
            best=pref.getInt("best",0);

            try {
                backgroundMusic=MediaPlayer.create(ctx,R.raw.muzika);

                if(backgroundMusic!=null) {
                    backgroundMusic.setLooping(true);
                    backgroundMusic.setVolume(0.55f,0.55f);
                }
            } catch(Exception e) {
                backgroundMusic=null;
            }

            restart();
        }

        void resumeBackground() {
            if(!muted && !paused && backgroundMusic!=null) {
                try {
                    if(!backgroundMusic.isPlaying())
                        backgroundMusic.start();
                } catch(Exception ignored) {}
            }
        }

        void pauseBackground() {
            if(backgroundMusic!=null) {
                try {
                    if(backgroundMusic.isPlaying())
                        backgroundMusic.pause();
                } catch(Exception ignored) {}
            }
        }

        void releaseBackground() {
            if(backgroundMusic!=null) {
                try {
                    backgroundMusic.stop();
                    backgroundMusic.release();
                } catch(Exception ignored) {}
                backgroundMusic=null;
            }
        }

        void restart() {
            body.clear();

            for(int i=0;i<4;i++)
                body.add(new Point(6-i,13));

            vx=nx=1;
            vy=ny=0;
            score=0;
            ended=false;
            paused=true;
            started=false;

            pauseBackground();
            spawn();
            invalidate();
        }

        void spawn() {
            for(int i=0;i<500;i++) {
                int x=rng.nextInt(COLS);
                int y=rng.nextInt(ROWS);

                boolean taken=false;

                for(Point q:body)
                    if(q.x==x && q.y==y)
                        taken=true;

                if(!taken) {
                    fx=x;
                    fy=y;
                    return;
                }
            }
        }

        void advance() {
            vx=nx;
            vy=ny;

            Point head=body.get(0);
            int x=head.x+vx;
            int y=head.y+vy;

            if(x<0 || x>=COLS || y<0 || y>=ROWS) {
                end();
                return;
            }

            boolean eat=x==fx && y==fy;

            for(int i=0;i<body.size()-(eat?0:1);i++) {
                if(body.get(i).x==x && body.get(i).y==y) {
                    end();
                    return;
                }
            }

            body.add(0,new Point(x,y));

            if(eat) {
                score++;
                kmeUntil=System.currentTimeMillis()+900;

                music.beep();

                if(score>best) {
                    best=score;
                    pref.edit().putInt("best",best).apply();
                }

                spawn();
            } else {
                body.remove(body.size()-1);
            }
        }

        void end() {
            ended=true;
            paused=true;
            pauseBackground();
            music.beep();
        }

        void fill(int c) {
            p.setColor(c);
            p.setStyle(Paint.Style.FILL);
            p.setStrokeWidth(1);
            p.clearShadowLayer();
        }

        void rect(Canvas c,float x,float y,float w,float h,float r,int color) {
            fill(color);
            c.drawRoundRect(x,y,x+w,y+h,r,r,p);
        }

        void label(Canvas c,String s,float x,float y,float size,int color,boolean bold) {
            fill(color);
            p.setTextSize(size);
            p.setTypeface(Typeface.create("sans-serif",
                bold?Typeface.BOLD:Typeface.NORMAL));
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(s,x,y,p);
        }

        @Override
        protected void onDraw(Canvas actual) {
            super.onDraw(actual);

            float w=getWidth(),h=getHeight();
            actual.drawColor(navy);

            scale=Math.min(w/390f,h/790f);
            ox=(w-390*scale)/2;
            oy=(h-790*scale)/2;

            actual.save();
            actual.translate(ox,oy);
            actual.scale(scale,scale);

            Canvas c=actual;

            fill(0xff0b2c48);
            c.drawRect(0,0,390,790,p);

            label(c,"✦",32,51,31,0xff7bd6fa,true);
            label(c,"BOROSOFT ARCADES | v1.1",143,31,12,0xff8ecae7,false);
            label(c,"PRAVI MAJSTOR S MORA",184,58,21,white,true);

            rect(c,330,13,45,46,12,0xff1b5276);
            label(c,muted?"×":"♫",352,44,25,white,true);

            fill(0xff36718f);
            c.drawRect(16,73,374,147,p);

            label(c,"REZULTAT",67,101,12,0xffb6d8e8,false);
            label(c,String.format(Locale.ROOT,"%03d",score),65,139,33,white,true);

            label(c,"REKORD",328,101,12,0xffb6d8e8,false);
            label(c,String.format(Locale.ROOT,"%03d",best),327,139,33,white,true);

            label(c,ended?"KRAJ IGRE":paused?"SPREMNO":"● U LOVU",
                194,120,12,0xff5fd7f7,true);

            float boardX=16,boardY=159,boardW=358,boardH=552;

            rect(c,boardX,boardY,boardW,boardH,17,0xff75b9d7);
            rect(c,boardX+4,boardY+4,boardW-8,boardH-8,13,0xffc8effc);

            c.save();

            Path clip=new Path();
            clip.addRoundRect(boardX+5,boardY+5,
                boardX+boardW-5,boardY+boardH-5,
                12,12,Path.Direction.CW);
            c.clipPath(clip);

            fill(0xffb8e8fa);

            Path wave=new Path();
            wave.moveTo(20,258);
            wave.cubicTo(110,213,230,300,372,242);
            wave.lineTo(372,340);
            wave.cubicTo(215,388,100,315,20,369);
            wave.close();
            c.drawPath(wave,p);

            fill(0xffa8def2);

            Path wave2=new Path();
            wave2.moveTo(20,482);
            wave2.cubicTo(160,430,230,532,372,472);
            wave2.lineTo(372,610);
            wave2.cubicTo(250,566,130,655,20,601);
            wave2.close();
            c.drawPath(wave2,p);

            cell=Math.min((boardW-12)/COLS,(boardH-12)/ROWS);

            float gx=boardX+(boardW-COLS*cell)/2;
            float gy=boardY+(boardH-ROWS*cell)/2;

            for(int i=0;i<24;i++) {
                float bx=boardX+17+((i*83)%315);
                float by=boardY+19+((i*137)%506);

                fill(0x5598d4ed);
                c.drawCircle(bx,by,2+(i%3),p);
            }

            donkey(c,gx+(fx+.5f)*cell,gy+(fy+.5f)*cell,cell);

            for(int i=body.size()-1;i>=0;i--) {
                Point q=body.get(i);

                int ddx=i==0?vx:body.get(i-1).x-q.x;
                int ddy=i==0?vy:body.get(i-1).y-q.y;

                shark(c,gx+(q.x+.5f)*cell,
                    gy+(q.y+.5f)*cell,cell,i,ddx,ddy);
            }

            c.restore();

            if(System.currentTimeMillis()<kmeUntil)
                label(c,"KME!",195,207,36,0xffe63d55,true);

            if(paused) {
                rect(c,33,365,324,133,16,0xeef5fcff);

                if(ended) {
                    label(c,"Bravo, najeo si se",195,404,21,navy,true);
                    label(c,"dovoljno!",195,434,25,blue,true);
                } else {
                    label(c,started?"PAUZA":"SPREMAN ZA LOV?",
                        195,415,23,navy,true);
                }

                label(c,ended?"DODIRNI ZA NOVU IGRU":"DODIRNI ZA NASTAVAK",
                    195,473,14,blue,true);
            }

            label(c,"POJEDI MAGARČIĆE  •  RASTI I PREŽIVI",
                159,750,12,0xffb6d8e8,true);

            rect(c,294,723,80,46,12,0xff1d6289);
            label(c,paused?"IGRAJ":"Ⅱ PAUZA",334,752,13,white,true);

            actual.restore();

            if(!paused && System.currentTimeMillis()-tick>
                Math.max(80,190-score*4)) {
                advance();
                tick=System.currentTimeMillis();
            }

            postInvalidateDelayed(33);
        }

        void shark(Canvas c,float x,float y,float s,int index,int dx,int dy) {
            c.save();
            c.translate(x,y);
            c.rotate((float)Math.toDegrees(Math.atan2(dy,dx)));

            if(index==0) {
                fill(0xff0877b4);
                c.drawOval(-s*.52f,-s*.41f,s*.52f,s*.41f,p);

                fill(white);
                c.drawOval(-s*.05f,s*.03f,s*.53f,s*.38f,p);

                fill(0xff03537e);
                Path fin=new Path();
                fin.moveTo(-s*.2f,-s*.3f);
                fin.lineTo(-s*.08f,-s*.75f);
                fin.lineTo(s*.21f,-s*.3f);
                fin.close();
                c.drawPath(fin,p);

                fill(white);
                c.drawCircle(s*.22f,-s*.16f,s*.115f,p);

                fill(navy);
                c.drawCircle(s*.26f,-s*.16f,s*.058f,p);

                fill(0xfff1faff);
                c.drawCircle(s*.28f,-s*.19f,s*.023f,p);

            } else if(index==body.size()-1) {
                fill(0xff09618f);

                Path tail=new Path();
                tail.moveTo(s*.42f,0);
                tail.lineTo(-s*.42f,-s*.48f);
                tail.lineTo(-s*.22f,0);
                tail.lineTo(-s*.42f,s*.48f);
                tail.close();
                c.drawPath(tail,p);

            } else {
                fill(0xff1286c2);
                c.drawRoundRect(-s*.57f,-s*.39f,
                    s*.57f,s*.39f,s*.22f,s*.22f,p);

                fill(white);
                c.drawRoundRect(-s*.51f,s*.1f,
                    s*.51f,s*.37f,s*.12f,s*.12f,p);

                if(index%3==0) {
                    fill(0xff075982);

                    Path fin=new Path();
                    fin.moveTo(-s*.22f,-s*.33f);
                    fin.lineTo(0,-s*.67f);
                    fin.lineTo(s*.22f,-s*.33f);
                    fin.close();
                    c.drawPath(fin,p);
                }
            }

            c.restore();
        }

        void donkey(Canvas c,float x,float y,float s) {
            c.save();
            c.translate(x,y);

            fill(0xff4b525c);
            c.drawOval(-s*.39f,-s*.34f,s*.39f,s*.35f,p);

            Path ear=new Path();
            ear.moveTo(-s*.3f,-s*.16f);
            ear.lineTo(-s*.37f,-s*.74f);
            ear.lineTo(-s*.09f,-s*.45f);
            ear.close();
            c.drawPath(ear,p);

            ear.reset();
            ear.moveTo(s*.3f,-s*.16f);
            ear.lineTo(s*.37f,-s*.74f);
            ear.lineTo(s*.09f,-s*.45f);
            ear.close();
            c.drawPath(ear,p);

            fill(0xffa8a6ad);
            c.drawOval(-s*.2f,s*.08f,s*.2f,s*.36f,p);

            fill(white);
            c.drawCircle(-s*.17f,-s*.1f,s*.1f,p);
            c.drawCircle(s*.17f,-s*.1f,s*.1f,p);

            fill(navy);
            c.drawCircle(-s*.16f,-s*.1f,s*.047f,p);
            c.drawCircle(s*.16f,-s*.1f,s*.047f,p);

            fill(0xffe43852);
            c.drawRect(-s*.4f,s*.29f,s*.4f,s*.46f,p);

            fill(0xff1466cf);
            c.drawRect(0,s*.29f,s*.4f,s*.46f,p);

            c.restore();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if(e.getAction()==MotionEvent.ACTION_DOWN) {
                downX=e.getX();
                downY=e.getY();
                return true;
            }

            if(e.getAction()==MotionEvent.ACTION_UP) {
                float x=(e.getX()-ox)/scale;
                float y=(e.getY()-oy)/scale;

                float dx=e.getX()-downX;
                float dy=e.getY()-downY;

                if(Math.abs(dx)<20 && Math.abs(dy)<20) {

                    if(x>319 && y<69) {
                        muted=!muted;
                        music.enabled=!muted;

                        if(muted)
                            pauseBackground();
                        else
                            resumeBackground();

                    } else if(x>284 && y>718) {

                        if(ended)
                            restart();

                        paused=!paused;
                        started=true;
                        tick=System.currentTimeMillis();

                        if(paused)
                            pauseBackground();
                        else
                            resumeBackground();

                    } else if(paused) {

                        if(ended)
                            restart();

                        paused=false;
                        started=true;
                        tick=System.currentTimeMillis();

                        resumeBackground();
                    }

                } else if(!paused) {

                    int tx=Math.abs(dx)>Math.abs(dy)?
                        (dx>0?1:-1):0;

                    int ty=tx==0?(dy>0?1:-1):0;

                    if(tx!=-vx || ty!=-vy) {
                        nx=tx;
                        ny=ty;
                    }
                }

                invalidate();
                return true;
            }

            return true;
        }
    }

    static class Music {
        volatile boolean running=false,enabled=true;
        Thread thread;

        void start() {
            if(running)
                return;

            running=true;

            thread=new Thread(()->{
                int[] n={110,110,117,110,110,117,123,117,110,98};
                int k=0;

                while(running) {
                    if(enabled) {
                        tone(n[k++%n.length],250,.065);
                    } else {
                        try {
                            Thread.sleep(250);
                        } catch(Exception ignored) {}
                    }
                }
            });

            thread.setDaemon(true);
            thread.start();
        }

        void stop() {
            running=false;
        }

        void beep() {
            if(enabled) {
                new Thread(()->tone(330,140,.13)).start();
            }
        }

        static void tone(int hz,int ms,double vol) {
            int rate=22050;
            int n=rate*ms/1000;
            short[] data=new short[n];

            for(int i=0;i<n;i++) {
                double env=Math.min(1.,(n-i)/(rate*.04));

                data[i]=(short)(
                    Math.sin(2*Math.PI*hz*i/rate)*
                    32767*vol*env
                );
            }

            try {
                AudioTrack t=new AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    rate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    n*2,
                    AudioTrack.MODE_STATIC
                );

                t.write(data,0,n);
                t.play();

                Thread.sleep(ms+15);

                t.stop();
                t.release();

            } catch(Exception ignored) {}
        }
    }
}
