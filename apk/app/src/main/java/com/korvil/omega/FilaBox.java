package com.korvil.omega;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Fila persistente da Box: tudo que o celular/computador publica passa
 * para dentro dela e fica guardado (binário/cascata/connect), online ou
 * offline, até o celular confirmar que já publicou nos repositórios.
 * Nada se perde se a Box desligar no meio.
 */
public class FilaBox {

    private final File pasta;

    public FilaBox(Context context) {
        pasta = new File(context.getFilesDir(), "fila-box");
        if (!pasta.exists()) pasta.mkdirs();
    }

    public synchronized String guardar(byte[] conteudo) throws Exception {
        String id = System.currentTimeMillis() + "-" + conteudo.length;
        File tmp = new File(pasta, id + ".tmp");
        File destino = new File(pasta, id + ".item");
        FileOutputStream out = new FileOutputStream(tmp);
        out.write(conteudo);
        out.flush();
        out.getFD().sync();
        out.close();
        if (!tmp.renameTo(destino)) throw new Exception("não gravou na fila");
        return id;
    }

    public synchronized List<File> itens() {
        List<File> lista = new ArrayList<File>();
        File[] arquivos = pasta.listFiles();
        if (arquivos != null) {
            Arrays.sort(arquivos);
            for (File f : arquivos) {
                if (f.getName().endsWith(".item")) lista.add(f);
            }
        }
        return lista;
    }

    public synchronized int quantidade() {
        return itens().size();
    }

    public synchronized long bytes() {
        long total = 0;
        for (File f : itens()) total += f.length();
        return total;
    }

    public synchronized byte[] ler(String id) throws Exception {
        File f = arquivo(id);
        if (f == null || !f.exists()) return null;
        byte[] dados = new byte[(int) f.length()];
        FileInputStream in = new FileInputStream(f);
        int lidos = 0;
        while (lidos < dados.length) {
            int n = in.read(dados, lidos, dados.length - lidos);
            if (n < 0) break;
            lidos += n;
        }
        in.close();
        return dados;
    }

    /** Só sai da fila quando o celular confirma que publicou. */
    public synchronized boolean confirmar(String id) {
        File f = arquivo(id);
        return f != null && f.exists() && f.delete();
    }

    private File arquivo(String id) {
        if (id == null || id.contains("/") || id.contains("..")) return null;
        return new File(pasta, id + ".item");
    }
}
