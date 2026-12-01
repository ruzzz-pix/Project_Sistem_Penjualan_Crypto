package main.java.view;

import java.io.IOException;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import main.java.controller.Sesi;
import main.java.model.Cetak;

/*
 * Aplikasi dibuka di jendela pembeli (tanpa login).
 * Admin masuk lewat tombol Login Admin di sidebar, dan keluar lewat Logout
 * yang membawa kembali ke jendela pembeli ini.
 */
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        bukaJendelaPembeli(primaryStage);
    }

    // dipanggil dari start() dan dari Logout admin. stage null berarti buat jendela baru.
    public static void bukaJendelaPembeli(Stage stage) throws IOException {
        Parent root = new FXMLLoader(Main.class.getResource("/main/resources/user_window.fxml")).load();
        Stage jendela = stage != null ? stage : new Stage();
        jendela.setTitle(Cetak.TOKO);
        jendela.setScene(new Scene(root, 1150, 720));
        jendela.setMinWidth(950);
        jendela.setMinHeight(620);
        jendela.show();
        Sesi.setJendelaPembeli(jendela);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
