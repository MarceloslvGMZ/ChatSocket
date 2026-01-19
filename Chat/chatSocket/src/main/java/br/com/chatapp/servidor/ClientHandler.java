package br.com.chatapp.servidor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private String nome;
    private PrintWriter out;
    private BufferedReader in;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public String getNome() {
        return nome;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            // solicita nome
            out.println("Digite seu nome:");
            String nomeRecebido = in.readLine();

            if (nomeRecebido == null || nomeRecebido.trim().isEmpty()) {
                fechar();
                return;
            }

            this.nome = nomeRecebido.trim();

            // registra no UserManager (nome -> PrintWriter)
            UserManager.adicionarUsuario(this.nome, out);

            // notifica todos que alguém entrou — formato consistente: GLOBAL|remetente|mensagem
            UserManager.broadcast("GLOBAL|" + this.nome + "|entrou no chat.");

            // atualiza lista de usuários
            ChatServer.atualizarListaUsuarios();

            // loop de mensagens
            String msg;
            while ((msg = in.readLine()) != null) {
                tratarMensagem(msg);
            }

        } catch (IOException e) {
            System.out.println("O cliente caiu: " + nome + " (" + e.getMessage() + ")");
        }
    }

    private void tratarMensagem(String msg) {
        try {
            if (msg == null || msg.trim().isEmpty()) return;

            // ------------------------------
            // PRIVATE MESSAGE (cliente -> servidor usa: PRIVADO|destino|texto)
            // ------------------------------
            if (msg.startsWith("PRIVADO|")) {
                String[] partes = msg.split("\\|", 3);
                if (partes.length < 3) return;

                String destino = partes[1];
                String conteudo = partes[2];

                ClientHandler receptor = ChatServer.getClienteByNome(destino);

                if (receptor != null) {
                    // envia para o destinatário no formato CONSISTENTE: PRIVADO|remetente|conteudo
                    receptor.enviarMensagem("PRIVADO|" + this.nome + "|" + conteudo);
                    // envia cópia para o remetente (mesmo formato)
                    this.enviarMensagem("PRIVADO|" + this.nome + "|" + conteudo);
                } else {
                    this.enviarMensagem("INFO|Usuário '" + destino + "' não encontrado.");
                }

                return; // impede cair no global
            }

            // ------------------------------
            // LOGOUT
            // ------------------------------
            if (msg.equalsIgnoreCase("LOGOUT") || msg.equalsIgnoreCase("EXIT") || msg.startsWith("LOGOUT|")) {
                fechar();
                return;
            }

            if (msg.startsWith("GLOBAL|")) {
                String[] partes = msg.split("\\|", 3);

                String remetente;
                String conteudo;

                if (partes.length == 3) {
                    // formato: GLOBAL|remetente|mensagem
                    remetente = partes[1];
                    conteudo = partes[2];
                } else if (partes.length == 2) {
                    // formato legado: GLOBAL|mensagem  -> atribuímos o remetente atual
                    remetente = this.nome;
                    conteudo = partes[1];
                } else {
                    // inválido: ignora
                    return;
                }

                // rebroadcast no formato padronizado
                UserManager.broadcast("GLOBAL|" + remetente + "|" + conteudo);
                return;
            }

            // ------------------------------
            // qualquer outro caso: tratar como GLOBAL text plain (legacy)
            // ------------------------------
            UserManager.broadcast("GLOBAL|" + this.nome + "|" + msg);

        } catch (Exception e) {
            System.err.println("Erro tratando mensagem de " + nome + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void enviarMensagem(String mensagem) {
        if (out != null) {
            out.println(mensagem);
        }
    }

    private void fechar() {
        try { if (socket != null && !socket.isClosed()) socket.close(); }
        catch (Exception ignored) {}

        if (this.nome != null) {
            // notifica saida no formato padronizado
            UserManager.broadcast("GLOBAL|" + this.nome + "|saiu do chat.");
            ChatServer.removerCliente(this);
            ChatServer.atualizarListaUsuarios();
        }

        try { if (out != null) out.close(); } catch (Exception ignored) {}
        try { if (in != null) in.close(); } catch (Exception ignored) {}
    }
}
