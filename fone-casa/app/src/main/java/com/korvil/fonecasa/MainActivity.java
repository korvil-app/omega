package com.korvil.fonecasa;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tela unica do KORVIL Fone Casa: estado da Lampada Steck e do
 * Plug: TV Sala, botoes grandes, escolha do fone Bluetooth,
 * mapeamento dos toques e registro das acoes.
 */
public class MainActivity extends Activity {

    private static final int REQ_PERMISSOES = 10;

    private static final int COR_FUNDO = 0xFF0B1026;
    private static final int COR_CARTAO = 0xFF16204A;
    private static final int COR_TEXTO = 0xFFF2F5FF;
    private static final int COR_SUAVE = 0xFFB9C4E8;
    private static final int COR_VERDE = 0xFF22E6A1;
    private static final int COR_AZUL = 0xFF4CC9FF;
    private static final int COR_AMARELO = 0xFFFFD166;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<String> conectados = new HashSet<String>();

    private TextView[] estadoTxt = new TextView[2];
    private Button[] alternarBtn = new Button[2];
    private EditText[] urlTxt = new EditText[2];
    private Button[] metodoBtn = new Button[2];
    private TextView resultadoTxt;
    private TextView foneEscolhidoTxt;
    private LinearLayout listaFones;
    private TextView ultimoBotaoTxt;
    private TextView logTxt;
    private Button servicoBtn;

    private final Runnable atualizar = new Runnable() {
        @Override
        public void run() {
            atualizarTela();
            handler.postDelayed(this, 1000);
        }
    };

    private final BroadcastReceiver bluetoothReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) {
                return;
            }
            BluetoothDevice device = intent.getParcelableExtra(
                    BluetoothDevice.EXTRA_DEVICE);
            if (device == null) {
                return;
            }
            String endereco = device.getAddress();
            if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(intent.getAction())) {
                conectados.add(endereco);
            } else if (BluetoothDevice.ACTION_ACL_DISCONNECTED
                    .equals(intent.getAction())) {
                conectados.remove(endereco);
            }
            montarListaFones();
            atualizarTela();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        montarTela();
        Updater.check(this, false);
        pedirPermissoes();
        // Liga o servico que escuta os toques do fone.
        try {
            FoneService.iniciar(this);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Não consegui ligar o serviço do fone: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
        IntentFilter filtro = new IntentFilter();
        filtro.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        filtro.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        registerReceiver(bluetoothReceiver, filtro);
    }

    @Override
    protected void onResume() {
        super.onResume();
        montarListaFones();
        handler.post(atualizar);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(atualizar);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        try {
            unregisterReceiver(bluetoothReceiver);
        } catch (Exception ignored) {
        }
        super.onDestroy();
    }

    /** Toques do fone tambem chegam aqui quando a tela esta aberta. */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (event.getRepeatCount() == 0
                && CasaStore.tratarBotaoMidia(this, keyCode, "fone")) {
            atualizarTela();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void pedirPermissoes() {
        List<String> pedir = new ArrayList<String>();
        if (Build.VERSION.SDK_INT >= 31
                && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
            pedir.add(Manifest.permission.BLUETOOTH_CONNECT);
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            pedir.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!pedir.isEmpty()) {
            requestPermissions(
                    pedir.toArray(new String[pedir.size()]), REQ_PERMISSOES);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        montarListaFones();
        atualizarTela();
    }

    private boolean temPermissaoBluetooth() {
        if (Build.VERSION.SDK_INT < 31) {
            return true;
        }
        return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    // ---------- Construcao da tela ----------

    private int dp(int valor) {
        return (int) (valor * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView texto(String conteudo, float tamanho, int cor,
                           boolean negrito) {
        TextView t = new TextView(this);
        t.setText(conteudo);
        t.setTextSize(tamanho);
        t.setTextColor(cor);
        if (negrito) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private Button botao(String conteudo, int corFundo) {
        Button b = new Button(this);
        b.setText(conteudo);
        b.setTextSize(18);
        b.setTextColor(0xFF06121F);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackgroundColor(corFundo);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(64));
        lp.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    private LinearLayout cartao() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundColor(COR_CARTAO);
        c.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(8), 0, dp(8));
        c.setLayoutParams(lp);
        return c;
    }

    private void montarTela() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(COR_FUNDO);
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(raiz);

        raiz.addView(texto("KORVIL Fone Casa", 30, COR_TEXTO, true));
        raiz.addView(texto(
                "Um fone Bluetooth dedicado a ligar e desligar os "
                        + "dispositivos inteligentes da casa. "
                        + "Quem executa é a Ômega, ligada pela S.O.K.\n"
                        + "1 toque no fone: lâmpada · 2 toques: plugue · "
                        + "3 toques: os dois.",
                16, COR_SUAVE, false));

        // Cartoes dos dispositivos
        for (int dev = 0; dev < 2; dev++) {
            raiz.addView(montarCartaoDispositivo(dev));
        }

        Button ambos = botao("ALTERNAR OS DOIS JUNTOS", COR_AMARELO);
        ambos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                salvarUrls();
                CasaStore.executarAcao(MainActivity.this,
                        CasaStore.ACAO_AMBOS, "tela");
                atualizarTela();
            }
        });
        raiz.addView(ambos);

        resultadoTxt = texto("", 15, COR_AMARELO, false);
        raiz.addView(resultadoTxt);

        raiz.addView(montarCartaoFone());
        raiz.addView(montarCartaoToques());
        raiz.addView(montarCartaoLog());

        LinearLayout cartaoAtualizacao = cartao();
        cartaoAtualizacao.addView(texto("Atualização pelo GitHub", 20, COR_TEXTO, true));
        cartaoAtualizacao.addView(texto(
                "Este app se atualiza pelo repositório korvil-app/omega, "
                        + "pasta fone-casa. Ao abrir, ele consulta sozinho; "
                        + "se tiver versão nova, aparece Atualizar agora, "
                        + "sem pendrive. O Android pede tua confirmação "
                        + "para instalar.", 15, COR_SUAVE, false));
        Button atualizarBtn = botao("PROCURAR ATUALIZAÇÃO AGORA", COR_AZUL);
        atualizarBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Updater.check(MainActivity.this, true);
            }
        });
        cartaoAtualizacao.addView(atualizarBtn);
        raiz.addView(cartaoAtualizacao);

        setContentView(scroll);
        atualizarTela();
    }

    private LinearLayout montarCartaoDispositivo(final int dev) {
        LinearLayout c = cartao();
        c.addView(texto(CasaStore.nomeDispositivo(dev), 22, COR_TEXTO, true));
        estadoTxt[dev] = texto("", 26, COR_VERDE, true);
        estadoTxt[dev].setGravity(Gravity.CENTER);
        c.addView(estadoTxt[dev]);

        alternarBtn[dev] = botao("", COR_VERDE);
        alternarBtn[dev].setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                salvarUrls();
                CasaStore.alternar(MainActivity.this, dev, "tela");
                atualizarTela();
            }
        });
        c.addView(alternarBtn[dev]);

        c.addView(texto(
                "URL de comando (opcional, ponte local/webhook). "
                        + "Sem ela, o toque registra a intenção, mas o "
                        + "aparelho ainda não obedece de verdade. "
                        + "Pode usar {estado}, {onoff} e {dispositivo} na URL.",
                13, COR_SUAVE, false));
        urlTxt[dev] = new EditText(this);
        urlTxt[dev].setHint("http://192.168.0.10/comando?estado={onoff}");
        urlTxt[dev].setTextColor(COR_TEXTO);
        urlTxt[dev].setHintTextColor(COR_SUAVE);
        urlTxt[dev].setText(CasaStore.getUrl(this, dev));
        urlTxt[dev].setSingleLine(true);
        c.addView(urlTxt[dev]);

        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        metodoBtn[dev] = new Button(this);
        metodoBtn[dev].setTextSize(15);
        metodoBtn[dev].setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String atual = CasaStore.getMetodo(MainActivity.this, dev);
                CasaStore.setMetodo(MainActivity.this, dev,
                        "GET".equals(atual) ? "POST" : "GET");
                atualizarTela();
            }
        });
        LinearLayout.LayoutParams lpMetodo = new LinearLayout.LayoutParams(
                0, dp(52), 1f);
        lpMetodo.setMargins(0, dp(4), dp(6), dp(4));
        metodoBtn[dev].setLayoutParams(lpMetodo);
        linha.addView(metodoBtn[dev]);

        Button salvar = new Button(this);
        salvar.setText("SALVAR URL");
        salvar.setTextSize(15);
        salvar.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lpSalvar = new LinearLayout.LayoutParams(
                0, dp(52), 1f);
        lpSalvar.setMargins(dp(6), dp(4), 0, dp(4));
        salvar.setLayoutParams(lpSalvar);
        salvar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                salvarUrls();
                Toast.makeText(MainActivity.this,
                        "URL de " + CasaStore.nomeDispositivo(dev) + " salva.",
                        Toast.LENGTH_SHORT).show();
                atualizarTela();
            }
        });
        linha.addView(salvar);
        c.addView(linha);
        return c;
    }

    private void salvarUrls() {
        for (int dev = 0; dev < 2; dev++) {
            if (urlTxt[dev] != null) {
                CasaStore.setUrl(this, dev,
                        urlTxt[dev].getText().toString());
            }
        }
    }

    private LinearLayout montarCartaoFone() {
        LinearLayout c = cartao();
        c.addView(texto("Fone da casa (Bluetooth)", 22, COR_TEXTO, true));
        foneEscolhidoTxt = texto("", 16, COR_AMARELO, false);
        c.addView(foneEscolhidoTxt);
        c.addView(texto(
                "Pareie o fone nas configurações Bluetooth do aparelho e "
                        + "toque nele aqui para escolher. Os toques dele "
                        + "viram os comandos da casa.",
                14, COR_SUAVE, false));

        listaFones = new LinearLayout(this);
        listaFones.setOrientation(LinearLayout.VERTICAL);
        c.addView(listaFones);

        Button atualizarFones = botao("ATUALIZAR LISTA DE FONES", COR_AZUL);
        atualizarFones.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pedirPermissoes();
                montarListaFones();
                atualizarTela();
            }
        });
        c.addView(atualizarFones);

        ultimoBotaoTxt = texto("", 16, COR_VERDE, true);
        c.addView(ultimoBotaoTxt);
        c.addView(texto(
                "Teste: toque no fone e veja aqui qual botão chegou. "
                        + "Se nada chegar, abra este programa uma vez, "
                        + "confirme que o fone está conectado e que nenhum "
                        + "outro aplicativo de música está pegando os toques.",
                13, COR_SUAVE, false));

        servicoBtn = botao("", COR_AMARELO);
        servicoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (FoneService.running) {
                    FoneService.parar(MainActivity.this);
                    CasaStore.log(MainActivity.this,
                            "Serviço do fone desligado pela tela.");
                } else {
                    FoneService.iniciar(MainActivity.this);
                }
                atualizarTela();
            }
        });
        c.addView(servicoBtn);
        return c;
    }

    private void montarListaFones() {
        if (listaFones == null) {
            return;
        }
        listaFones.removeAllViews();
        if (!temPermissaoBluetooth()) {
            listaFones.addView(texto(
                    "Falta permissão Bluetooth. Toque em ATUALIZAR LISTA "
                            + "DE FONES e permita, para ver os fones pareados.",
                    15, COR_AMARELO, false));
            return;
        }
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) {
            listaFones.addView(texto(
                    "Este aparelho não informou Bluetooth.",
                    15, COR_AMARELO, false));
            return;
        }
        if (!adapter.isEnabled()) {
            listaFones.addView(texto(
                    "Bluetooth desligado. Ligue o Bluetooth do aparelho "
                            + "e toque em atualizar.",
                    15, COR_AMARELO, false));
            return;
        }
        Set<BluetoothDevice> pareados;
        try {
            pareados = adapter.getBondedDevices();
        } catch (SecurityException e) {
            listaFones.addView(texto(
                    "Sem permissão para listar aparelhos Bluetooth.",
                    15, COR_AMARELO, false));
            return;
        }
        if (pareados == null || pareados.isEmpty()) {
            listaFones.addView(texto(
                    "Nenhum aparelho pareado ainda. Pareie o fone nas "
                            + "configurações Bluetooth e volte aqui.",
                    15, COR_SUAVE, false));
            return;
        }
        String escolhido = CasaStore.getFoneEndereco(this);
        for (final BluetoothDevice device : pareados) {
            String nome;
            try {
                nome = device.getName();
            } catch (SecurityException e) {
                nome = null;
            }
            if (nome == null || nome.isEmpty()) {
                nome = "Aparelho sem nome";
            }
            final String nomeFinal = nome;
            final String endereco = device.getAddress();
            boolean conectado = estaConectado(device);
            if (conectado) {
                conectados.add(endereco);
            }
            String rotulo = (endereco.equals(escolhido) ? "★ " : "")
                    + nome + "\n"
                    + (conectados.contains(endereco)
                            ? "conectado" : "desconectado")
                    + " · " + endereco;
            Button b = new Button(this);
            b.setText(rotulo);
            b.setTextSize(16);
            b.setAllCaps(false);
            b.setBackgroundColor(endereco.equals(escolhido)
                    ? COR_VERDE : 0xFF2A3A75);
            b.setTextColor(endereco.equals(escolhido)
                    ? 0xFF06121F : COR_TEXTO);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, dp(4), 0, dp(4));
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    CasaStore.setFone(MainActivity.this, endereco, nomeFinal);
                    CasaStore.log(MainActivity.this,
                            "Fone da casa escolhido: " + nomeFinal);
                    montarListaFones();
                    atualizarTela();
                }
            });
            listaFones.addView(b);
        }
    }

    /** Melhor esforço: método oculto isConnected + estado dos perfis. */
    private boolean estaConectado(BluetoothDevice device) {
        if (conectados.contains(device.getAddress())) {
            return true;
        }
        try {
            Method m = device.getClass().getMethod("isConnected");
            Object r = m.invoke(device);
            if (r instanceof Boolean && (Boolean) r) {
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private LinearLayout montarCartaoToques() {
        LinearLayout c = cartao();
        c.addView(texto("O que cada toque faz", 22, COR_TEXTO, true));
        c.addView(texto(
                "Quem executa ligar/desligar é a Ômega, ligada pela "
                        + "S.O.K. (o sistema que conecta tudo). "
                        + "Você pode trocar a ação de cada toque; fica salvo.",
                14, COR_SUAVE, false));
        String[] rotulos = {
                "1 toque (play/pause):",
                "2 toques (próximo):",
                "3 toques (anterior):"
        };
        for (int toque = 1; toque <= 3; toque++) {
            final int toqueFinal = toque;
            c.addView(texto(rotulos[toque - 1], 16, COR_TEXTO, true));
            Spinner spinner = new Spinner(this);
            ArrayAdapter<String> adaptador = new ArrayAdapter<String>(
                    this, android.R.layout.simple_spinner_item,
                    CasaStore.ACAO_NOMES);
            adaptador.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adaptador);
            spinner.setSelection(CasaStore.getAcao(this, toque));
            spinner.setOnItemSelectedListener(
                    new AdapterView.OnItemSelectedListener() {
                        @Override
                        public void onItemSelected(AdapterView<?> parent,
                                                   View view, int pos,
                                                   long id) {
                            if (CasaStore.getAcao(MainActivity.this,
                                    toqueFinal) != pos) {
                                CasaStore.setAcao(MainActivity.this,
                                        toqueFinal, pos);
                                CasaStore.log(MainActivity.this,
                                        toqueFinal + " toque(s) agora: "
                                                + CasaStore.ACAO_NOMES[pos]);
                                atualizarTela();
                            }
                        }

                        @Override
                        public void onNothingSelected(AdapterView<?> parent) {
                        }
                    });
            c.addView(spinner);

            Button testar = new Button(this);
            testar.setText("TESTAR " + toque + " TOQUE(S) SEM O FONE");
            testar.setTextSize(15);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
            lp.setMargins(0, dp(4), 0, dp(10));
            testar.setLayoutParams(lp);
            testar.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    salvarUrls();
                    int keyCode = toqueFinal == 1
                            ? KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                            : toqueFinal == 2
                            ? KeyEvent.KEYCODE_MEDIA_NEXT
                            : KeyEvent.KEYCODE_MEDIA_PREVIOUS;
                    CasaStore.tratarBotaoMidia(MainActivity.this,
                            keyCode, "teste");
                    atualizarTela();
                }
            });
            c.addView(testar);
        }
        return c;
    }

    private LinearLayout montarCartaoLog() {
        LinearLayout c = cartao();
        c.addView(texto("Registro das ações", 22, COR_TEXTO, true));
        logTxt = texto("", 14, COR_SUAVE, false);
        logTxt.setTypeface(Typeface.MONOSPACE);
        c.addView(logTxt);
        Button limpar = new Button(this);
        limpar.setText("LIMPAR REGISTRO");
        limpar.setTextSize(15);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        lp.setMargins(0, dp(6), 0, dp(4));
        limpar.setLayoutParams(lp);
        limpar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CasaStore.limparLog(MainActivity.this);
                atualizarTela();
            }
        });
        c.addView(limpar);
        return c;
    }

    private void atualizarTela() {
        for (int dev = 0; dev < 2; dev++) {
            if (estadoTxt[dev] == null) {
                continue;
            }
            boolean ligado = CasaStore.isLigado(this, dev);
            estadoTxt[dev].setText(ligado ? "● LIGADO" : "○ DESLIGADO");
            estadoTxt[dev].setTextColor(ligado ? COR_VERDE : COR_SUAVE);
            alternarBtn[dev].setText(ligado
                    ? "DESLIGAR " + CasaStore.nomeDispositivo(dev).toUpperCase()
                    : "LIGAR " + CasaStore.nomeDispositivo(dev).toUpperCase());
            alternarBtn[dev].setBackgroundColor(ligado ? COR_AMARELO : COR_VERDE);
            if (metodoBtn[dev] != null) {
                metodoBtn[dev].setText(
                        "Método: " + CasaStore.getMetodo(this, dev));
            }
        }
        if (resultadoTxt != null) {
            resultadoTxt.setText(CasaStore.ultimoResultado);
        }
        if (foneEscolhidoTxt != null) {
            String nome = CasaStore.getFoneNome(this);
            String endereco = CasaStore.getFoneEndereco(this);
            if (nome.isEmpty()) {
                foneEscolhidoTxt.setText("Nenhum fone escolhido ainda.");
            } else {
                foneEscolhidoTxt.setText("Fone da casa: " + nome
                        + (conectados.contains(endereco)
                                ? " (conectado)" : " (desconectado)"));
            }
        }
        if (ultimoBotaoTxt != null) {
            ultimoBotaoTxt.setText(
                    "Último botão do fone: " + CasaStore.ultimoBotao);
        }
        if (servicoBtn != null) {
            servicoBtn.setText(FoneService.running
                    ? "SERVIÇO DO FONE LIGADO — TOCAR PARA DESLIGAR"
                    : "SERVIÇO DO FONE DESLIGADO — TOCAR PARA LIGAR");
        }
        if (logTxt != null) {
            logTxt.setText(CasaStore.getLog(this));
        }
    }
}
