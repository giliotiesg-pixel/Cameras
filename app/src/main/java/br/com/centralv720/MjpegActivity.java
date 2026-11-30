package br.com.centralv720;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/** Viewer for an explicitly configured, trusted local MJPEG bridge. */
public final class MjpegActivity extends Activity {
    private ImageView image;
    private TextView status;
    private volatile boolean stopped;
    private volatile HttpURLConnection connection;
    private Thread worker;
    private final AtomicBoolean queued = new AtomicBoolean(false);
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        status = new TextView(this);
        status.setText("Aguardando vídeo da ponte MJPEG...");
        layout.addView(status);
        image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        layout.addView(image, new LinearLayout.LayoutParams(-1,0,1));
        Button back = new Button(this);
        back.setText("Voltar às câmeras");
        back.setOnClickListener(v -> finish());
        layout.addView(back);
        setContentView(layout);
    }
    @Override protected void onStart() {
        super.onStart();
        final String source = getIntent().getStringExtra("source");
        if (source == null) { status.setText("Endereço ausente."); return; }
        stopped = false;
        worker = new Thread(() -> receive(source), "mjpeg-viewer");
        worker.start();
    }
    private boolean active() { return !stopped && Thread.currentThread() == worker; }
    private void message(String s) {
        final Thread session=Thread.currentThread();
        runOnUiThread(() -> { if (!stopped && worker==session) status.setText(s); });
    }
    private void receive(String source) {
        int delay = 1000;
        while (active()) {
            HttpURLConnection c = null;
            try {
                URL url = new URL(source);
                if (!"http".equals(url.getProtocol()) && !"https".equals(url.getProtocol()))
                    throw new IOException("Protocolo inválido");
                c = (HttpURLConnection)url.openConnection();
                c.setConnectTimeout(5000);
                c.setReadTimeout(5000);
                c.setInstanceFollowRedirects(false);
                connection = c;
                if (!active()) break;
                if (c.getResponseCode()!=200) throw new IOException("HTTP indisponível");
                String type = c.getContentType();
                if (type == null || !type.toLowerCase(Locale.ROOT).startsWith("multipart/x-mixed-replace"))
                    throw new IOException("Fonte não é MJPEG contínuo");
                long last = 0;
                try (BufferedInputStream in = new BufferedInputStream(c.getInputStream())) {
                    while (active()) {
                        byte[] jpeg=MjpegFrames.next(in);
                        if (jpeg==null) throw new IOException("Fluxo encerrado");
                        long now=SystemClock.elapsedRealtime();
                        if (now-last<100 || !queued.compareAndSet(false,true)) continue;
                        last=now;
                        BitmapFactory.Options opt=new BitmapFactory.Options();
                        opt.inJustDecodeBounds=true;
                        BitmapFactory.decodeByteArray(jpeg,0,jpeg.length,opt);
                        if (opt.outWidth<=0 || opt.outHeight<=0 || opt.outWidth>8192 || opt.outHeight>8192) {
                            queued.set(false); continue;
                        }
                        opt.inJustDecodeBounds=false;
                        opt.inSampleSize=1;
                        while (opt.outWidth/opt.inSampleSize>1920 || opt.outHeight/opt.inSampleSize>1080)
                            opt.inSampleSize*=2;
                        Bitmap bitmap=BitmapFactory.decodeByteArray(jpeg,0,jpeg.length,opt);
                        if (bitmap==null) { queued.set(false); continue; }
                        final Thread session=Thread.currentThread();
                        runOnUiThread(() -> {
                            try {
                                if (!stopped && worker==session) {
                                    image.setImageBitmap(bitmap);
                                    status.setText("Recebendo quadros MJPEG");
                                } else bitmap.recycle();
                            } finally { queued.set(false); }
                        });
                        delay=1000;
                    }
                }
            } catch (Exception e) {
                if (active()) message("Sem vídeo MJPEG. Verifique a ponte e a rede; reconectando...");
            } finally {
                if (c!=null) c.disconnect();
                if (connection==c) connection=null;
            }
            if (!active()) break;
            try { Thread.sleep(delay); } catch (InterruptedException e) { break; }
            delay=Math.min(15000,delay*2);
        }
    }
    @Override protected void onStop() {
        stopped=true;
        Thread t=worker;
        worker=null;
        if (t!=null) t.interrupt();
        HttpURLConnection c=connection;
        if (c!=null) new Thread(c::disconnect,"mjpeg-close").start();
        super.onStop();
    }
}
