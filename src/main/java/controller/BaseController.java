package main.java.controller;

import java.io.IOException;
import java.util.Optional;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Modality;
import javafx.stage.Stage;

/*
 * Abstract class untuk semua controller tabel.
 * Isinya method bantu yang dipakai bareng (alert, konfirmasi, input angka),
 * jadi kodenya nggak ditulis ulang di setiap controller.
 */
public abstract class BaseController {

    // tiap controller wajib punya cara mengosongkan form-nya sendiri
    protected abstract void clearForm();

    protected void showAlert(String judul, String pesan) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(judul);
        alert.setHeaderText(null);
        alert.setContentText(pesan);
        alert.showAndWait();
    }

    protected void showWarning(String pesan) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Peringatan");
        alert.setHeaderText(null);
        alert.setContentText(pesan);
        alert.showAndWait();
    }

    protected void showError(String judul, String pesan) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(judul);
        alert.setHeaderText(null);
        alert.setContentText(pesan);
        alert.showAndWait();
    }

    protected boolean konfirmasi(String pesan) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, pesan, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText(null);
        alert.showAndWait();
        return alert.getResult() == ButtonType.YES;
    }

    // minta satu input teks, null kalau user batal
    protected String mintaInput(String judul, String pesan) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(judul);
        dialog.setHeaderText(null);
        dialog.setContentText(pesan);
        Optional<String> hasil = dialog.showAndWait();
        if (hasil.isPresent() && !hasil.get().trim().isEmpty()) {
            return hasil.get().trim();
        }
        return null;
    }

    // koma boleh dipakai sebagai desimal (0,5). Kalau bukan angka -> NumberFormatException
    protected double parseAngka(String teks) throws NumberFormatException {
        if (teks == null || teks.trim().isEmpty()) {
            throw new NumberFormatException("kosong");
        }
        return Double.parseDouble(teks.trim().replace(",", "."));
    }

    // jendela untuk menampilkan tagihan / invoice
    protected void tampilkanDokumen(String judul, String isi) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/main/resources/invoice.fxml"));
            Parent root = loader.load();
            InvoiceController controller = loader.getController();
            controller.setData(judul, isi);

            Stage stage = new Stage();
            stage.setTitle(judul);
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            showWarning("Gagal membuka jendela: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
