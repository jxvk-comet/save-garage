package dev.savegarage.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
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
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8,12,22));
        getWindow().setNavigationBarColor(Color.rgb(8,12,22));
        getWindow().getDecorView().setSystemUiVisibility(0);
        backupFile=new File(getFilesDir(),"latest-save-backup.bin");
        buildUi();
        if (backupFile.exists()) status.setText("Backup locale disponibile");
    }

    private int dp(float v) { return (int)(v*getResources().getDisplayMetrics().density+0.5f); }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private void buildUi() {
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(34),dp(22),dp(28)); root.setBackgroundColor(Color.rgb(8,12,22));
        scroll.addView(root); setContentView(scroll);
        TextView brand=text("SAVE GARAGE",13,Color.rgb(120,170,255),true); root.addView(brand);
        TextView title=text("Mobile companion",30,Color.WHITE,true);
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(12); root.addView(title,tp);
        TextView intro=text("Gestisci una copia dei tuoi file di salvataggio: importa, controlla e crea backup locali.",15,0xFFADB8CA,false);
        tp=new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(8); root.addView(intro,tp);
        LinearLayout panel=new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL); panel.setPadding(dp(18),dp(18),dp(18),dp(18));
        panel.setBackgroundColor(0xFF141D2D); tp=new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(28); root.addView(panel,tp);
        panel.addView(text("FILE SELEZIONATO",11,0xFF8FA2C0,true));
        details=text("Nessun file importato",16,Color.WHITE,true); tp=new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(10); panel.addView(details,tp);
        status=text("Pronto",13,0xFF9EABC0,false); tp=new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(10); panel.addView(status,tp);
        addButton("Importa file di salvataggio",()->pickFile());
        addButton("Crea / aggiorna backup locale",()->saveBackup());
        addButton("Esporta file selezionato",()->exportCurrent());
        addButton("Ripristina ultimo backup",()->restoreBackup());
        TextView note=text("NOTA IMPORTANTE",12,0xFF8FA2C0,true); tp=new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(30); root.addView(note,tp);
        TextView disclaimer=text("Questa prima build gestisce soltanto importazione, esportazione e copie di backup. Non modifica ancora il contenuto dei salvataggi GTA. Non sostituisce Save Garage per Windows, macOS o Linux.",13,0xFFADB8CA,false);
        tp=new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(8); root.addView(disclaimer,tp);
        TextView version=text("Version 0.1.0 • Android 10+",11,0xFF64748B,false); tp=new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(24); root.addView(version,tp);
    }
    private void addButton(String label, Runnable action) {
        Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF2456A6));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(54)); p.topMargin=dp(12); root.addView(b,p);
        b.setOnClickListener(v->action.run());
    }
    private void pickFile() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("*/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,PICK_SAVE);
    }
    private String displayName(Uri uri) {
        String name="save.dat"; Cursor c=getContentResolver().query(uri,null,null,null,null);
        if(c!=null){try{if(c.moveToFirst()){int ix=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(ix>=0)name=c.getString(ix);}}finally{c.close();}}
        return name;
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        try {
            if(requestCode==PICK_SAVE) {
                try(InputStream in=getContentResolver().openInputStream(uri); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                    if(in==null)throw new IOException("Impossibile leggere il file");
                    byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1)out.write(buf,0,n);
                    currentData=out.toByteArray(); currentName=displayName(uri);
                }
                details.setText(currentName); status.setText(size(currentData.length)+" • SHA-256: "+sha(currentData).substring(0,16)+"…");
            } else if(requestCode==EXPORT_SAVE) {
                try(OutputStream out=getContentResolver().openOutputStream(uri)) {
                    if(out==null)throw new IOException("Impossibile creare il file");
                    out.write(currentData);
                }
                status.setText("Esportazione completata");
            }
        } catch(Exception e) { status.setText("Errore: "+e.getMessage()); }
    }
    private void saveBackup() {
        if(currentData==null){status.setText("Importa prima un file");return;}
        try(FileOutputStream out=new FileOutputStream(backupFile)){out.write(currentData);status.setText("Backup locale salvato • "+size(currentData.length));}
        catch(Exception e){status.setText("Errore backup: "+e.getMessage());}
    }
    private void exportCurrent() {
        if(currentData==null){status.setText("Importa prima un file");return;}
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType("application/octet-stream");
        i.putExtra(Intent.EXTRA_TITLE,currentName); startActivityForResult(i,EXPORT_SAVE);
    }
    private void restoreBackup() {
        if(!backupFile.exists()){status.setText("Nessun backup trovato");return;}
        try(FileInputStream in=new FileInputStream(backupFile);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
            currentData=out.toByteArray();currentName="restored-"+currentName;details.setText(currentName);
            status.setText("Backup caricato • "+size(currentData.length));
        }catch(Exception e){status.setText("Errore ripristino: "+e.getMessage());}
    }
    private String size(long n){return new DecimalFormat("#,##0.0").format(n/1024.0)+" KB";}
    private String sha(byte[] b)throws Exception{
        byte[] d=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();
        for(byte x:d)s.append(String.format("%02x",x));return s.toString();
    }
}
