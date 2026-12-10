package dev.savegarage.mobile;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.text.DecimalFormat;

public class MainActivity extends Activity {
    private static final int PICK_SAVE=10, EXPORT_SAVE=11;
    private LinearLayout root;
    private TextView status, details;
    private byte[] currentData;
    private String currentName="save.dat";
    private File backupFile;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); getWindow().setStatusBarColor(0xFF080C16); getWindow().setNavigationBarColor(0xFF080C16);
        backupFile=new File(getFilesDir(),"latest-save-backup.bin"); buildUi();
        if(backupFile.exists()) status.setText("Backup locale disponibile");
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String s,int z,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void buildUi(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(22),dp(34),dp(22),dp(28));root.setBackgroundColor(0xFF080C16);scroll.addView(root);setContentView(scroll);
        root.addView(text("SAVE GARAGE",13,0xFF78AAFF,true));
        TextView title=text("Mobile companion",30,Color.WHITE,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(12);root.addView(title,p);
        TextView intro=text("Gestisci una copia dei tuoi file di salvataggio: importa, controlla e crea backup locali.",15,0xFFADB8CA,false);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);root.addView(intro,p);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(18),dp(18),dp(18),dp(18));panel.setBackgroundColor(0xFF141D2D);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(28);root.addView(panel,p);
        panel.addView(text("FILE SELEZIONATO",11,0xFF8FA2C0,true));details=text("Nessun file importato",16,Color.WHITE,true);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);panel.addView(details,p);
        status=text("Pronto",13,0xFF9EABC0,false);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);panel.addView(status,p);
        addButton("Importa file di salvataggio",this::pickFile);addButton("Crea / aggiorna backup locale",this::saveBackup);addButton("Esporta file selezionato",this::exportCurrent);addButton("Ripristina ultimo backup",this::restoreBackup);
        TextView note=text("NOTA IMPORTANTE",12,0xFF8FA2C0,true);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(30);root.addView(note,p);
        TextView disclaimer=text("Questa prima build gestisce soltanto importazione, esportazione e copie di backup. Non modifica ancora il contenuto dei salvataggi GTA. Non sostituisce Save Garage per Windows, macOS o Linux.",13,0xFFADB8CA,false);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);root.addView(disclaimer,p);
        TextView version=text("Version 0.1.0 • Android 10+",11,0xFF64748B,false);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(24);root.addView(version,p);
    }
    private void addButton(String s,Runnable a){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF2456A6));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(54));p.topMargin=dp(12);root.addView(b,p);b.setOnClickListener(v->a.run());}
    private void pickFile(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_SAVE);}
    private String displayName(Uri u){String n="save.dat";Cursor c=getContentResolver().query(u,null,null,null,null);if(c!=null){try{if(c.moveToFirst()){int x=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(x>=0)n=c.getString(x);}}finally{c.close();}}return n;}
    @Override protected void onActivityResult(int r,int result,Intent d){super.onActivityResult(r,result,d);if(result!=RESULT_OK||d==null||d.getData()==null)return;Uri u=d.getData();try{
        if(r==PICK_SAVE){try(InputStream in=getContentResolver().openInputStream(u);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException("File non leggibile");byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);currentData=out.toByteArray();currentName=displayName(u);}details.setText(currentName);status.setText(size(currentData.length)+" • SHA-256: "+sha(currentData).substring(0,16)+"…");}
        else if(r==EXPORT_SAVE){try(OutputStream out=getContentResolver().openOutputStream(u)){if(out==null)throw new IOException("Destinazione non disponibile");out.write(currentData);}status.setText("Esportazione completata");}
    }catch(Exception e){status.setText("Errore: "+e.getMessage());}}
    private void saveBackup(){if(currentData==null){status.setText("Importa prima un file");return;}try(FileOutputStream o=new FileOutputStream(backupFile)){o.write(currentData);status.setText("Backup locale salvato • "+size(currentData.length));}catch(Exception e){status.setText("Errore backup: "+e.getMessage());}}
    private void exportCurrent(){if(currentData==null){status.setText("Importa prima un file");return;}Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/octet-stream");i.putExtra(Intent.EXTRA_TITLE,currentName);startActivityForResult(i,EXPORT_SAVE);}
    private void restoreBackup(){if(!backupFile.exists()){status.setText("Nessun backup trovato");return;}try(FileInputStream in=new FileInputStream(backupFile);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);currentData=out.toByteArray();details.setText("Backup ripristinato");status.setText("Backup caricato • "+size(currentData.length));}catch(Exception e){status.setText("Errore ripristino: "+e.getMessage());}}
    private String size(long n){return new DecimalFormat("#,##0.0").format(n/1024.0)+" KB";}
    private String sha(byte[] b)throws Exception{byte[] d=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();for(byte x:d)s.append(String.format("%02x",x));return s.toString();}
}
