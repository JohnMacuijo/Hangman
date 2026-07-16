import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class HangmanApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("game_view.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root, 860, 660);

        // Wire keyboard input through the controller
        GameController controller = loader.getController();
        controller.attachKeyHandler(scene);

        stage.setTitle("Hangman");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
