package main.java.controller;

import java.io.IOException;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;
import main.java.view.Main;

/*
 * Controller dashboard (main_window.fxml).
 * Klik menu di sidebar buka tab baru. Kalau tabnya sudah ada, cukup pindah ke situ.
 */
public class MainWindowController {
    @FXML private TabPane tabPane;
    @FXML private Label lblUser;

    @FXML
    public void initialize() {
        if (Sesi.getPenjualAktif() != null) {
            lblUser.setText("Hi, " + Sesi.getPenjualAktif().getNama());
        }
        showAsetView();
        showPenjualanView();
        tabPane.getSelectionModel().selectFirst();
    }

    @FXML
    private void showAsetView() {
        bukaTab("Manage Product", "aset_table.fxml");
    }

    @FXML
    private void showPenjualanView() {
        bukaTab("Manage Penjualan", "penjualan_table.fxml");
    }

    @FXML
    private void showProfilView() {
        bukaTab("Profil Toko", "profil_toko.fxml");
    }

    // keluar dari mode admin, kembali ke jendela pembeli
    @FXML
    private void handleLogout() {
        try {
            Sesi.setPenjualAktif(null);
            Main.bukaJendelaPembeli(null);
            ((Stage) tabPane.getScene().getWindow()).close();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Gagal kembali ke jendela pembeli: " + e.getMessage());
            alert.showAndWait();
            e.printStackTrace();
        }
    }

    private void bukaTab(String judul, String fileFxml) {
        for (Tab tab : tabPane.getTabs()) {
            if (tab.getText().equals(judul)) {
                tabPane.getSelectionModel().select(tab);
                return;
            }
        }
        try {
            Parent isi = FXMLLoader.load(getClass().getResource("/main/resources/" + fileFxml));
            Tab tab = new Tab(judul, isi);
            tabPane.getTabs().add(tab);
            tabPane.getSelectionModel().select(tab);
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Gagal membuka " + fileFxml + ": " + e.getMessage());
            alert.showAndWait();
            e.printStackTrace();
        }
    }
}
