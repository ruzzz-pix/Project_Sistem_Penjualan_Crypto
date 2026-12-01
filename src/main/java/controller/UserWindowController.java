package main.java.controller;

import java.io.IOException;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

/*
 * Controller jendela pembeli (user_window.fxml). Tidak perlu login.
 * Menu: Beli Crypto dan Histori Transaksi. Admin masuk lewat tombol Login Admin.
 */
public class UserWindowController {
    @FXML private TabPane tabPane;
    @FXML private Label lblUser;

    @FXML
    public void initialize() {
        showBeliView();
    }

    @FXML
    private void showBeliView() {
        bukaTab("Beli Crypto", "beli_crypto.fxml");
    }

    @FXML
    private void showHistoriView() {
        // tab histori dibuat ulang tiap dibuka, supaya wallet pembeli terakhir ikut terisi
        for (Tab tab : tabPane.getTabs()) {
            if (tab.getText().equals("Histori Transaksi")) {
                tabPane.getTabs().remove(tab);
                break;
            }
        }
        bukaTab("Histori Transaksi", "histori_transaksi.fxml");
    }

    // dipanggil BeliCryptoController setelah pembelian, supaya sidebar menyapa pembeli
    public void setNamaPembeli(String nama) {
        lblUser.setText("Hi, " + nama);
    }

    @FXML
    private void handleLoginAdmin() {
        try {
            Parent root = new FXMLLoader(getClass().getResource("/main/resources/login_form.fxml")).load();
            Stage login = new Stage();
            login.setTitle("Admin Login");
            login.setScene(new Scene(root, 420, 360));
            login.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Gagal membuka form login: " + e.getMessage());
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
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/main/resources/" + fileFxml));
            Parent isi = loader.load();
            Object controller = loader.getController();
            if (controller instanceof BeliCryptoController) {
                ((BeliCryptoController) controller).setJendela(this);
            }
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
