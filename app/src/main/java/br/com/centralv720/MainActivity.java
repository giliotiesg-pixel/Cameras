package br.com.centralv720;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.view.*;
import android.widget.*;
import org.json.*;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

public class MainActivity extends Activity implements SurfaceHolder.Callback {
    private LinearLayout root, list;
    private SurfaceView surface;
    private MediaPlayer player;
    private TextView status;
    private String activeUrl = "";
    private CameraDiscovery discovery;
    private final int blue = Color.rgb(20,62,112);
    @Override public void onCreate(Bundle b) { super.onCreate(b); showHome(); }
    private TextView text(String s, int size) { TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(blue);v.setPadding(12,12,12,12);return v; }
    private Button button(String s, Runnable r) { Button b=new Button(this);b.setText(s);b.setOnClickListener(v->r.run());return b; }
    private void base(String title) { root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(14,18,14,10);root.setBackgroundColor(Color.rgb(245,247,251));setContentView(root);root.addView(text(title,24)); }
    private JSONArray cameras() { try{return new JSONArray(getPreferences(0).getString("cameras","[]"));}catch(Exception e){return new JSONArray();} }
    private void save(JSONArray a){getPreferences(0).edit().putString("cameras",a.toString()).apply();}
    private void showHome(){stop();base("CENTRAL V720");root.addView(text("Câmeras cadastradas • Wi-Fi / Internet",15));root.addView(button("Buscar câmeras no Wi-Fi",()->scanCameras()));root.addView(button("Cadastro RTSP (avançado)",()->addCamera()));root.addView(button("Adicionar ponte MJPEG local",()->addMjpeg()));root.addView(button("Ler QR Code da câmera",()->new IntentIntegrator(this).setPrompt("Aponte para o QR Code").setBeepEnabled(false).initiateScan()));ScrollView sc=new ScrollView(this);list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);sc.addView(list);root.addView(sc);JSONArray a=cameras();if(a.length()==0)list.addView(text("Nenhuma câmera cadastrada. Use Buscar câmeras no Wi-Fi. O cadastro RTSP é opcional.",15));for(int i=0;i<a.length();i++){final int idx=i;JSONObject c=a.optJSONObject(i);if(c==null)continue;String name=c.optString("name","Câmera");String url=c.optString("url","");list.addView(button("▶ "+name,()->play(name,url)));list.addView(button("Excluir "+name,()->new AlertDialog.Builder(this).setMessage("Excluir câmera?").setNegativeButton("Cancelar",null).setPositiveButton("Excluir",(d,w)->{JSONArray n=new JSONArray();for(int j=0;j<a.length();j++)if(j!=idx)n.put(a.opt(j));save(n);showHome();}).show()));}}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        IntentResult scan=IntentIntegrator.parseActivityResult(requestCode,resultCode,data);
        if(scan==null||scan.getContents()==null)return;
        String value=scan.getContents().trim();
        if(value.startsWith("rtsp://")||value.startsWith("rtsps://")){
            addCamera(value);
            Toast.makeText(this,"Endereço RTSP preenchido. Informe o nome e salve.",Toast.LENGTH_LONG).show();
        } else {
            String message;
            if(value.startsWith("https://")||value.startsWith("http://"))
                message="O QR Code contém um link, provavelmente para instalar ou configurar o aplicativo original. Não é um endereço de vídeo.";
            else
                message="O QR Code contém um identificador ou texto, não um endereço RTSP. A conexão de vídeo precisa ser identificada separadamente.";
            new AlertDialog.Builder(this).setTitle("QR Code lido").setMessage(message+"\n\nConteúdo: "+value)
                .setPositiveButton("Copiar código",(d,w)->{
                    ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE))
                        .setPrimaryClip(ClipData.newPlainText("Código da câmera",value));
                }).setNegativeButton("Fechar",null).show();
        }
    }
    private void scanCameras(){
        stop();base("Localizar câmeras no Wi-Fi");
        root.addView(text("Busca respostas RTSP e WS-Discovery/ONVIF na rede local. Câmeras V720 com protocolo proprietário podem não aparecer. Nenhum resultado comprova vídeo ao vivo.",14));
        TextView info=text("Preparando busca...",14);root.addView(info);
        ScrollView scroll=new ScrollView(this);LinearLayout results=new LinearLayout(this);results.setOrientation(LinearLayout.VERTICAL);scroll.addView(results);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(button("Cancelar e voltar",()->{if(discovery!=null)discovery.cancel();discovery=null;showHome();}));
        discovery=new CameraDiscovery(this);
        discovery.scan(new CameraDiscovery.Listener(){
            public void onProgress(String message){runOnUiThread(()->{if(discovery!=null)info.setText(message);});}
            public void onFound(String ip,String details){runOnUiThread(()->{
                if(discovery==null)return;
                results.addView(text(ip+" — "+details,14));
                if(details.matches(".*(?<![0-9])554 \\(RTSP respondeu\\).*"))results.addView(button("Configurar RTSP 554 em "+ip,()->{if(discovery!=null)discovery.cancel();discovery=null;addCamera("rtsp://"+ip+":554/");}));
                if(details.contains("8554 (RTSP respondeu)"))results.addView(button("Configurar RTSP 8554 em "+ip,()->{if(discovery!=null)discovery.cancel();discovery=null;addCamera("rtsp://"+ip+":8554/");}));
                if(details.contains("WS-Discovery"))results.addView(text("Dispositivo ONVIF: confirme o endereço de transmissão antes de cadastrar.",13));
            });}
            public void onComplete(String summary){runOnUiThread(()->{if(discovery!=null)info.setText(summary);});}
        });
    }
    private void addMjpeg(){
        base("Ponte MJPEG local");
        EditText name=new EditText(this);name.setHint("Nome da câmera");root.addView(name);
        EditText url=new EditText(this);url.setSingleLine(true);url.setHint("http://IP_DA_PONTE:8557/dev/ID/live");root.addView(url);
        root.addView(text("Use somente uma ponte instalada e autorizada por você. O endereço precisa fornecer vídeo MJPEG contínuo; não é a URL do aplicativo V720.",14));
        root.addView(button("Salvar câmera MJPEG",()->{
            String u=url.getText().toString().trim();
            try {
                java.net.URI uri=new java.net.URI(u);
                if(!("http".equals(uri.getScheme())||"https".equals(uri.getScheme()))||uri.getHost()==null||uri.getUserInfo()!=null)throw new IllegalArgumentException();
                JSONObject o=new JSONObject();
                o.put("name",name.getText().toString().trim().isEmpty()?"Câmera MJPEG":name.getText().toString().trim());
                o.put("url",u);JSONArray a=cameras();a.put(o);save(a);showHome();
            }catch(Exception e){Toast.makeText(this,"Informe um endereço HTTP(S) válido, sem credenciais na URL.",Toast.LENGTH_LONG).show();}
        }));
        root.addView(button("Voltar",()->showHome()));
    }
    private void addCamera(){addCamera("");}
    private void addCamera(String suggested){base("Cadastro RTSP avançado");EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Nome: Escritório");root.addView(name);EditText url=new EditText(this);url.setSingleLine(true);url.setHint("rtsp://IP:554/caminho");url.setText(suggested);root.addView(url);root.addView(text("A câmera precisa oferecer RTSP. O aplicativo V720 pode utilizar um protocolo fechado.",14));root.addView(button("Salvar endereço RTSP",()->{String u=url.getText().toString().trim();if(!u.startsWith("rtsp://")&&!u.startsWith("rtsps://")){Toast.makeText(this,"Informe um endereço RTSP válido",Toast.LENGTH_LONG).show();return;}try{JSONObject o=new JSONObject();o.put("name",name.getText().toString().trim().isEmpty()?"Câmera":name.getText().toString().trim());o.put("url",u);JSONArray a=cameras();a.put(o);save(a);showHome();}catch(Exception e){Toast.makeText(this,"Erro ao salvar",Toast.LENGTH_LONG).show();}}));root.addView(button("Voltar",()->showHome()));}
    private void play(String name,String url){if(url.startsWith("http://")||url.startsWith("https://")){stop();startActivity(new Intent(this,MjpegActivity.class).putExtra("source",url));return;}stop();activeUrl=url;base(name);surface=new SurfaceView(this);root.addView(surface,new LinearLayout.LayoutParams(-1,0,1));surface.getHolder().addCallback(this);status=text("Conectando...",15);root.addView(status);root.addView(button("Voltar às câmeras",()->showHome()));}
    @Override public void surfaceCreated(SurfaceHolder h){if(activeUrl.isEmpty())return;try{player=new MediaPlayer();player.setDisplay(h);player.setDataSource(this,android.net.Uri.parse(activeUrl));player.setOnPreparedListener(p->{status.setText("Transmitindo");p.start();});player.setOnErrorListener((p,what,extra)->{status.setText("Não foi possível abrir o vídeo. Verifique RTSP, rede e credenciais.");return true;});player.prepareAsync();}catch(Exception e){status.setText("Falha: "+e.getMessage());}}
    @Override public void surfaceChanged(SurfaceHolder h,int f,int w,int ht){}
    @Override public void surfaceDestroyed(SurfaceHolder h){stop();}
    private void stop(){activeUrl="";if(player!=null){try{player.reset();player.release();}catch(Exception ignored){}player=null;}}
    @Override protected void onDestroy(){if(discovery!=null)discovery.cancel();stop();super.onDestroy();}
}
