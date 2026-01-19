package br.com.chatapp.cliente;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

public class ChatController {

    @FXML
    private TextArea areaChat;

    @FXML
    private TextField campoMensagem;

    @FXML
    private ListView<String> listaUsuarios;

    private Cliente clienteThread;
    private String meuNome;

    private String conversaSelecionada = "Todos";

    private final Map<String, List<String>> historico = new HashMap<>();

    // 🔵 ADICIONADO: índice de notificações
    private final Map<String, Integer> notificacoes = new HashMap<>();

    @FXML
    public void initialize() {
        historico.put("Todos", new ArrayList<>());
        listaUsuarios.setItems(FXCollections.observableArrayList("Todos"));

        listaUsuarios.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {

                // 🔵 Remover contador ao abrir chat
                String nomeLimpo = removerIndicador(newV);
                conversaSelecionada = nomeLimpo;
                notificacoes.put(nomeLimpo, 0);

                atualizarListaSemReset();
                mostrarHistorico(conversaSelecionada);
            }
        });
    }

    public void conectar(String nomeUsuario) {
        this.meuNome = nomeUsuario;
        clienteThread = new Cliente(nomeUsuario, this);
        clienteThread.start();
    }

    public void atualizarListaUsuarios(String csv) {
        Platform.runLater(() -> {

            String[] nomes = csv.isEmpty() ? new String[0] : csv.split(",");

            List<String> items = new ArrayList<>();
            items.add("Todos");

            for (String n : nomes) {
                if (!n.equals(meuNome)) {

                    historico.putIfAbsent(n, new ArrayList<>());
                    notificacoes.putIfAbsent(n, 0);

                    items.add(formatarComIndice(n));
                }
            }

            listaUsuarios.setItems(FXCollections.observableArrayList(items));

            if (!items.contains(formatarComIndice(conversaSelecionada))) {
                conversaSelecionada = "Todos";
                mostrarHistorico("Todos");
            }
        });
    }

    // 🔵 formata: "Maria (3)"
    private String formatarComIndice(String nome) {
        int qtd = notificacoes.getOrDefault(nome, 0);
        return qtd > 0 ? nome + " (" + qtd + ")" : nome;
    }

    // 🔵 remove "(3)" do texto vindo da ListView
    private String removerIndicador(String nome) {
        if (!nome.contains("(")) return nome;
        return nome.substring(0, nome.indexOf("(")).trim();
    }

    // 🔵 atualiza lista sem sobrescrever mapa de histórico
    private void atualizarListaSemReset() {
        List<String> nova = new ArrayList<>();
        nova.add("Todos");

        for (String nome : historico.keySet()) {
            if (!nome.equals("Todos") && !nome.equals(meuNome)) {
                nova.add(formatarComIndice(nome));
            }
        }

        Platform.runLater(() ->
            listaUsuarios.setItems(FXCollections.observableArrayList(nova))
        );
    }

    // GLOBAL
    public void receberNaConversaTodos(String texto) {
        historico.get("Todos").add(texto);

        if (conversaSelecionada.equals("Todos")) {
            Platform.runLater(() -> areaChat.appendText(texto + "\n"));
        }
    }


    // PRIVADO
    public void abrirOuReceberPrivado(String remetente, String texto) {

        historico.putIfAbsent(remetente, new ArrayList<>());
        historico.get(remetente).add(texto);

        // se você está olhando essa conversa
        if (conversaSelecionada.equals(remetente)) {
            Platform.runLater(() -> areaChat.appendText(texto + "\n"));
        } else {
            // se não está, marcar notificação
            notificacoes.put(remetente, notificacoes.getOrDefault(remetente, 0) + 1);
            atualizarListaSemReset();
        }
    }

    private void mostrarHistorico(String chave) {
        Platform.runLater(() -> {
            areaChat.clear();
            List<String> list = historico.getOrDefault(chave, new ArrayList<>());

            for (String s : list)
                areaChat.appendText(s + "\n");
        });
    }

    @FXML
    public void enviar() {
        String texto = campoMensagem.getText().trim();
        if (texto.isEmpty()) return;

        campoMensagem.clear();

        if (conversaSelecionada.equals("Todos")) {

            clienteThread.enviarMensagemGlobal(texto);

        } else {

            // privado
            clienteThread.enviarMensagemPrivada(conversaSelecionada, texto);
            historico.get(conversaSelecionada).add("Voce: " + texto);

            mostrarHistorico(conversaSelecionada);
        }

    }

    public void desconectar() {
        if (clienteThread != null) {
            clienteThread.enviarLogout();
            clienteThread.closeEverything();
        }
    }
}
