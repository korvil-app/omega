package com.korvil.omega;

import android.content.Context;
import android.os.Environment;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.security.SecureRandom;
import java.util.Enumeration;
import java.util.Locale;

/**
 * Servidor local para receber arquivos do celular/notebook pelo Wi-Fi da casa.
 * Só funciona enquanto o usuário liga a função no Ômega e exige o código
 * mostrado na tela da TV Box. Nada sai da rede local.
 */
public class ReceberArquivos {

    public interface AoReceber {
        void arquivoRecebido(File arquivo);
    }

    public static final int PORTA = 8088;

    private final Context context;
    private final AoReceber callback;
    private ServerSocket server;
    private Thread thread;
    private volatile boolean rodando;
    private String codigo;

    public ReceberArquivos(Context context, AoReceber callback) {
        this.context = context.getApplicationContext();
        this.callback = callback;
    }

    public synchronized String iniciar() throws Exception {
        if (rodando) return codigo;
        codigo = String.format(Locale.US, "%06d",
                new SecureRandom().nextInt(1000000));
        server = new ServerSocket(PORTA);
        rodando = true;
        thread = new Thread(new Runnable() {
            @Override
            public void run() {
                while (rodando) {
                    try {
                        final Socket socket = server.accept();
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                atender(socket);
                            }
                        }).start();
                    } catch (Exception e) {
                        if (rodando) {
                            // Um cliente com erro não derruba o servidor.
                        }
                    }
                }
            }
        });
        thread.setDaemon(true);
        thread.start();
        return codigo;
    }

    public synchronized void parar() {
        rodando = false;
        try {
            if (server != null) server.close();
        } catch (Exception ignored) {
        }
        server = null;
    }

    public boolean estaRodando() {
        return rodando;
    }

    public String getCodigo() {
        return codigo;
    }

    public static String enderecoLocal() {
        String reserva = null;
        try {
            Enumeration<NetworkInterface> interfaces =
                    NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> enderecos = ni.getInetAddresses();
                while (enderecos.hasMoreElements()) {
                    InetAddress endereco = enderecos.nextElement();
                    if (endereco instanceof Inet4Address
                            && !endereco.isLoopbackAddress()) {
                        String ip = endereco.getHostAddress();
                        if (ip.startsWith("192.168.")) return ip;
                        if (reserva == null) reserva = ip;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return reserva;
    }

    public File pastaDestino() {
        File downloads = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS);
        File pasta = new File(downloads, "Omega");
        if (!pasta.exists() && !pasta.mkdirs()) {
            pasta = new File(context.getExternalFilesDir(null), "Recebidos");
            if (!pasta.exists()) pasta.mkdirs();
        }
        return pasta;
    }

    private void atender(Socket socket) {
        try {
            socket.setSoTimeout(120000);
            BufferedInputStream entrada =
                    new BufferedInputStream(socket.getInputStream());
            String linha = lerLinha(entrada);
            if (linha == null) return;
            String[] partes = linha.split(" ");
            if (partes.length < 2) return;
            String metodo = partes[0];
            String caminho = partes[1];

            long tamanho = 0;
            String codigoRecebido = "";
            String cabecalho;
            while ((cabecalho = lerLinha(entrada)) != null
                    && cabecalho.length() > 0) {
                int doisPontos = cabecalho.indexOf(':');
                if (doisPontos < 0) continue;
                String nome = cabecalho.substring(0, doisPontos).trim()
                        .toLowerCase(Locale.US);
                String valor = cabecalho.substring(doisPontos + 1).trim();
                if ("content-length".equals(nome)) {
                    try {
                        tamanho = Long.parseLong(valor);
                    } catch (Exception ignored) {
                    }
                } else if ("x-codigo".equals(nome)) {
                    codigoRecebido = valor;
                }
            }

            OutputStream saida = socket.getOutputStream();
            if ("GET".equals(metodo) && ("/".equals(caminho)
                    || caminho.startsWith("/?"))) {
                responder(saida, 200, "text/html; charset=UTF-8", pagina());
            } else if ("POST".equals(metodo)
                    && caminho.startsWith("/enviar")) {
                if (codigo == null || !codigo.equals(codigoRecebido)) {
                    responder(saida, 403, "text/plain; charset=UTF-8",
                            "Código errado. Confira o código na tela da TV Box.");
                    return;
                }
                String nomeArquivo = parametro(caminho, "nome");
                File destino = arquivoLivre(nomeSeguro(nomeArquivo));
                salvar(entrada, destino, tamanho);
                responder(saida, 200, "text/plain; charset=UTF-8",
                        "Recebido: " + destino.getName());
                if (callback != null) callback.arquivoRecebido(destino);
            } else {
                responder(saida, 404, "text/plain; charset=UTF-8",
                        "Não encontrado.");
            }
        } catch (Exception ignored) {
            // Cliente fechou ou rede caiu: só encerra esta conexão.
        } finally {
            try {
                socket.close();
            } catch (Exception ignored) {
            }
        }
    }

    /** Lê uma linha sem consumir bytes do corpo do arquivo. */
    private static String lerLinha(InputStream entrada) throws Exception {
        java.io.ByteArrayOutputStream linha =
                new java.io.ByteArrayOutputStream();
        int b;
        boolean leuAlgo = false;
        while ((b = entrada.read()) >= 0) {
            leuAlgo = true;
            if (b == '\n') break;
            if (b != '\r') linha.write(b);
            if (linha.size() > 16384) throw new Exception("Linha longa demais");
        }
        if (!leuAlgo) return null;
        return new String(linha.toByteArray(), "UTF-8");
    }

    private void salvar(InputStream entrada, File destino, long tamanho)
            throws Exception {
        File temporario = new File(destino.getParentFile(),
                destino.getName() + ".parte");
        FileOutputStream arquivo = new FileOutputStream(temporario);
        byte[] buffer = new byte[65536];
        long restante = tamanho;
        while (restante > 0) {
            int lidos = entrada.read(buffer, 0,
                    (int) Math.min(buffer.length, restante));
            if (lidos < 0) break;
            arquivo.write(buffer, 0, lidos);
            restante -= lidos;
        }
        arquivo.flush();
        arquivo.close();
        if (restante > 0) {
            temporario.delete();
            throw new Exception("Arquivo incompleto");
        }
        if (!temporario.renameTo(destino)) {
            temporario.delete();
            throw new Exception("Não consegui guardar o arquivo");
        }
    }

    private File arquivoLivre(String nome) {
        File pasta = pastaDestino();
        File destino = new File(pasta, nome);
        if (!destino.exists()) return destino;
        int ponto = nome.lastIndexOf('.');
        String base = ponto > 0 ? nome.substring(0, ponto) : nome;
        String extensao = ponto > 0 ? nome.substring(ponto) : "";
        for (int i = 1; i < 1000; i++) {
            destino = new File(pasta, base + "-" + i + extensao);
            if (!destino.exists()) return destino;
        }
        return destino;
    }

    private static String nomeSeguro(String nome) {
        if (nome == null || nome.trim().length() == 0) return "arquivo";
        nome = nome.replace('\\', '/');
        int barra = nome.lastIndexOf('/');
        if (barra >= 0) nome = nome.substring(barra + 1);
        nome = nome.replaceAll("[^A-Za-z0-9._ \\-()]", "_").trim();
        if (nome.length() == 0 || ".".equals(nome) || "..".equals(nome)) {
            return "arquivo";
        }
        return nome;
    }

    private static String parametro(String caminho, String chave) {
        try {
            int interrogacao = caminho.indexOf('?');
            if (interrogacao < 0) return null;
            String[] pares = caminho.substring(interrogacao + 1).split("&");
            for (String par : pares) {
                int igual = par.indexOf('=');
                if (igual > 0 && chave.equals(par.substring(0, igual))) {
                    return URLDecoder.decode(
                            par.substring(igual + 1), "UTF-8");
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void responder(OutputStream saida, int status, String tipo,
                           String corpo) throws Exception {
        byte[] bytes = corpo.getBytes("UTF-8");
        String textoStatus = status == 200 ? "OK"
                : status == 403 ? "Forbidden" : "Not Found";
        String cabecalho = "HTTP/1.1 " + status + " " + textoStatus + "\r\n"
                + "Content-Type: " + tipo + "\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Connection: close\r\n\r\n";
        saida.write(cabecalho.getBytes("UTF-8"));
        saida.write(bytes);
        saida.flush();
    }

    private String pagina() {
        return "<!doctype html><html lang='pt-BR'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>Enviar para o Ômega</title><style>"
                + "body{background:#050510;color:#fff;font-family:sans-serif;"
                + "margin:0;padding:24px}main{max-width:520px;margin:auto}"
                + "h1{color:#c084fc}label{display:block;margin:18px 0 6px}"
                + "input{width:100%;box-sizing:border-box;padding:14px;font-size:18px;"
                + "border-radius:10px;border:1px solid #555;background:#151528;color:#fff}"
                + "button{width:100%;margin-top:22px;padding:16px;font-size:20px;"
                + "border:0;border-radius:12px;background:#7c3aed;color:#fff}"
                + "#estado{margin-top:18px;font-size:18px;white-space:pre-wrap}</style>"
                + "</head><body><main><h1>Enviar para o Ômega</h1>"
                + "<p>Escolha um arquivo ou programa do celular/notebook. "
                + "Ele vai direto para a TV Box pelo Wi-Fi da casa.</p>"
                + "<label>Código mostrado na TV Box</label>"
                + "<input id='codigo' inputmode='numeric' autocomplete='off'>"
                + "<label>Arquivo</label><input id='arquivo' type='file'>"
                + "<button onclick='enviar()'>Enviar para a TV Box</button>"
                + "<div id='estado'></div></main><script>"
                + "function enviar(){var f=document.getElementById('arquivo').files[0];"
                + "var c=document.getElementById('codigo').value.trim();"
                + "var e=document.getElementById('estado');"
                + "if(!f){e.textContent='Escolha um arquivo primeiro.';return;}"
                + "if(!c){e.textContent='Digite o código da tela da TV Box.';return;}"
                + "var x=new XMLHttpRequest();"
                + "x.open('POST','/enviar?nome='+encodeURIComponent(f.name));"
                + "x.setRequestHeader('X-Codigo',c);"
                + "x.upload.onprogress=function(ev){if(ev.lengthComputable){"
                + "e.textContent='Enviando '+f.name+': '+"
                + "Math.round(ev.loaded*100/ev.total)+'%';}};"
                + "x.onload=function(){e.textContent=x.responseText;};"
                + "x.onerror=function(){e.textContent='Não consegui enviar. "
                + "Confira se os dois estão no mesmo Wi-Fi.';};"
                + "x.send(f);}"
                + "</script></body></html>";
    }
}
