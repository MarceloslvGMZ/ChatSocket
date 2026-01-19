package br.com.chatapp.cliente;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Cliente extends Thread {

    private final String nome;
    private final ChatController controller;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    public Cliente(String nome, ChatController controller) {
        this.nome = nome;
        this.controller = controller;
    }

    @Override
    public void run() {
        try {
            socket = new Socket("localhost", 12345);
            out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            // primeira mensagem do servidor
            String first = in.readLine();
            if (first == null) {
                controller.receberNaConversaTodos("Erro: servidor fechou conexão prematuramente.");
                closeEverything();
                return;
            }

            // envia o nome se servidor pedir
            if (first.startsWith("Digite") || first.toUpperCase().contains("NOME")) {
                out.println(nome);
            } else if (first.startsWith("BEMVINDO|")) {
                processServerLine(first);
            }

            // loop principal recebendo mensagens
            String linha;
            while ((linha = in.readLine()) != null) {
                processServerLine(linha);
            }

        } catch (Exception e) {
            controller.receberNaConversaTodos("Erro ao conectar ao servidor: " + e.getMessage());
        }
    }

    private void processServerLine(String linha) {
        if (linha == null || linha.trim().isEmpty()) return;

        try {
            // USERLIST
            if (linha.startsWith("USERLIST|")) {
                String payload = linha.substring("USERLIST|".length());
                controller.atualizarListaUsuarios(payload);
                return;
            }

            // PRIVADO|remetente|texto
            if (linha.startsWith("PRIVADO|")) {
                String[] p = linha.split("\\|", 3);
                if (p.length == 3) {
                    String remetente = p[1];
                    String texto = p[2];
                    controller.abrirOuReceberPrivado(remetente, remetente + ": " + texto);
                }
                return;
            }

            // GLOBAL|remetente|mensagem  (padronizado)
            if (linha.startsWith("GLOBAL|")) {
                String[] p = linha.split("\\|", 3);
                if (p.length == 3) {
                    String remetente = p[1];
                    String msg = p[2];

                    if (remetente.equalsIgnoreCase(nome)) {
                        controller.receberNaConversaTodos("Voce: " + msg);
                    } else {
                        controller.receberNaConversaTodos(remetente + ": " + msg);
                    }
                } else if (p.length == 2) {
                    // fallback caso servidor envie GLOBAL|mensagem (legado)
                    String msg = p[1];
                    controller.receberNaConversaTodos(msg);
                }
                return;
            }

            // mensagens especiais
            if (linha.startsWith("BEMVINDO|")) {
                String nome = linha.substring("BEMVINDO|".length());
                controller.receberNaConversaTodos("Bem-vindo, " + nome + "!");
                return;
            }

            if (linha.startsWith("INFO|")) {
                controller.receberNaConversaTodos("[INFO] " + linha.substring("INFO|".length()));
                return;
            }

            if (linha.startsWith("ERRO|")) {
                controller.receberNaConversaTodos("[ERRO] " + linha.substring("ERRO|".length()));
                return;
            }

            // fallback
            controller.receberNaConversaTodos(linha);

        } catch (Exception e) {
            controller.receberNaConversaTodos("Erro ao processar mensagem do servidor: " + e.getMessage());
        }
    }

    // envio GLOBAL agora envia: GLOBAL|remetente|texto
    public void enviarMensagemGlobal(String texto) {
        if (out != null) out.println("GLOBAL|" + nome + "|" + texto);
    }

    public void enviarMensagemPrivada(String destino, String texto) {
        if (out != null) out.println("PRIVADO|" + destino + "|" + texto);
    }

    public void enviarLogout() {
        if (out != null) out.println("LOGOUT|" + nome);
    }

    public void closeEverything() {
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (Exception ignored) {}
    }
}
