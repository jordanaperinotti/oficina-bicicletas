import java.io.IOException;

import persistence.FileManager;
import views.MenuView;

public class App {

    public static void main(String[] args) {
        FileManager fileManager = new FileManager();
        try {
            fileManager.loadData();
        } catch (IOException error) {
            System.out.println("Nao foi possivel carregar os dados: " + error.getMessage());
            return;
        }
        MenuView.start(fileManager);
    }
}
