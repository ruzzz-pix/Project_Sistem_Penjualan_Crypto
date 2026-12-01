package main.java.controller;

import java.io.IOException;
import java.sql.SQLException;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import main.java.database.PersonDAO;
import main.java.model.Cetak;
import main.java.model.Penjual;

/*
 * Controller form login admin/penjual (login_form.fxml), dibuka dari tombol Login Admin.
 * Data penjual diambil dari database, lalu dicek pakai signIn() dari interface Login.
 */
public class LoginController {
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblPesan;

    private final PersonDAO personDAO = new PersonDAO();

    @FXML
    private void handleSignIn() {
        String username = txtUsername.getText() == null ? "" : txtUsername.getText().trim();
        String password = txtPassword.getText() == null ? "" : txtPassword.getText();
        if (username.isEmpty() || password.isEmpty()) {
            lblPesan.setText("Username dan password wajib diisi.");
            return;
        }
        try {
            Penjual penjual = personDAO.findPenjualByUsername(username);
            if (penjual == null || !penjual.signIn(username, password)) {
                lblPesan.setText("Username atau password salah.");
                txtPassword.clear();
                return;
            }
            Sesi.setPenjualAktif(penjual);
            bukaDashboard();
        } catch (SQLException e) {
            lblPesan.setText("Gagal terhubung ke database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void bukaDashboard() {
        try {
            Parent root = new FXMLLoader(getClass().getResource("/main/resources/main_window.fxml")).load();
            Stage dashboard = new Stage();
            dashboard.setTitle(Cetak.TOKO);
            dashboard.setScene(new Scene(root, 1150, 720));
            dashboard.setMinWidth(950);
            dashboard.setMinHeight(620);
            dashboard.show();

            // tutup jendela login dan jendela pembeli
            Stage login = (Stage) txtUsername.getScene().getWindow();
            login.close();
            if (Sesi.getJendelaPembeli() != null) {
                Sesi.getJendelaPembeli().close();
            }
        } catch (IOException e) {
            lblPesan.setText("Gagal membuka dashboard: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
