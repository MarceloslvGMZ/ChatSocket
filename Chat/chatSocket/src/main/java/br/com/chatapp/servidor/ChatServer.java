package br.com.chatapp.servidor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ChatServer {

    public static final int PORT = 12345;

    // Lista de todos os clientes conectados
    private static final List<ClientHandler> clients = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("Servidor iniciando na porta " + PORT + "...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Servidor iniciado na porta " + PORT + ".");

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("Novo cliente conectado: " + socket.getRemoteSocketAddress());

                ClientHandler handler = new ClientHandler(socket);

                // Adiciona à lista de clientes antes de iniciar a thread
                adicionarCliente(handler);

                Thread t = new Thread(handler);
                t.start();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // =========================
    //   GERENCIAMENTO LOCAL
    // =========================

    public static void adicionarCliente(ClientHandler handler) {
        synchronized (clients) {
            clients.add(handler);
        }
    }

    public static void removerCliente(ClientHandler handler) {
        if (handler == null) return;

        synchronized (clients) {
            clients.remove(handler);
        }

        String nome = handler.getNome();
        if (nome != null && !nome.isEmpty()) {
            UserManager.removerUsuario(nome);
        }
    }

    // Retorna o ClientHandler pelo nome (para DM)
    public static ClientHandler getClienteByNome(String nome) {
        if (nome == null) return null;
        synchronized (clients) {
            for (ClientHandler c : clients) {
                try {
                    String cn = c.getNome();
                    if (cn != null && cn.equalsIgnoreCase(nome)) {
                        return c;
                    }
                } catch (Exception ignored) {}
            }
        }
        return null;
    }

    // =========================
    //   LISTA DE USUARIOS
    // =========================

    public static void atualizarListaUsuarios() {
        try {
            List<String> nomes = new ArrayList<>(UserManager.getTodosUsuarios().keySet());
            String usersMsg = "USERLIST|" + String.join(",", nomes);

            UserManager.broadcast(usersMsg);

        } catch (Exception e) {
            System.err.println("Erro ao atualizar lista de usuários: " + e.getMessage());
            e.printStackTrace();
        }
    }

}
