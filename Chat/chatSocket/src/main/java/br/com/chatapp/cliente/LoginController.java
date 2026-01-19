package br.com.chatapp.cliente;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {

    @FXML
    private TextField campoNome;

    public void entrar() {
        try {
            String nome = campoNome.getText().trim();
            if (nome.isEmpty()) return;

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/br/com/chatapp/cliente/chat.fxml")
            );

            Scene chatScene = new Scene(loader.load());

            ChatController controller = loader.getController();
            controller.conectar(nome);

            Stage stage = (Stage) campoNome.getScene().getWindow();
            stage.setScene(chatScene);
            stage.setTitle("Chat - " + nome);

            // quando fechar o chat → desconectar
            stage.setOnCloseRequest(event -> controller.desconectar());

            stage.show();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
