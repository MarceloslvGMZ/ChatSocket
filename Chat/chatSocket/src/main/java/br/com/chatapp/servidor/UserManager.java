package br.com.chatapp.servidor;

import java.io.PrintWriter;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserManager {

    // thread-safe map: nome -> PrintWriter
    private static final Map<String, PrintWriter> usuarios = new ConcurrentHashMap<>();

    public static void adicionarUsuario(String nome, PrintWriter out) {
        usuarios.put(nome, out);
    }

    public static void removerUsuario(String nome) {
        PrintWriter pw = usuarios.remove(nome);
        if (pw != null) {
            try { pw.close(); } catch (Exception ignored) {}
        }
    }

    public static PrintWriter getUsuario(String nome) {
        return usuarios.get(nome);
    }

    public static Map<String, PrintWriter> getTodosUsuarios() {
        return Collections.unmodifiableMap(usuarios);
    }

    public static void broadcast(String mensagem) {
        for (PrintWriter pw : usuarios.values()) {
            try { pw.println(mensagem); } catch (Exception ignored) {}
        }
    }

    public static void enviarMensagemPara(String nome, String mensagem) {
        PrintWriter pw = usuarios.get(nome);
        if (pw != null) {
            try { pw.println(mensagem); } catch (Exception ignored) {}
        }
    }
}
