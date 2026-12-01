package main.java.controller;

import javafx.fxml.FXML;
import javafx.print.PrinterJob;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Stage;

/*
 * Controller jendela tagihan / invoice (invoice.fxml).
 * Teksnya berasal dari tagihan() atau struk() milik PenjualanCrypto.
 * Tombol Cetak bisa diarahkan ke "Microsoft Print to PDF" untuk file scan struk.
 */
public class InvoiceController {
    @FXML private Label lblJudul;
    @FXML private TextArea txtStruk;

    public void setData(String judul, String isi) {
        lblJudul.setText(judul);
        txtStruk.setText(isi);
    }

    @FXML
    private void handleCetak() {
        // createPrinterJob() null kalau tidak ada printer sama sekali
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return;
        }
        Stage stage = (Stage) txtStruk.getScene().getWindow();
        if (job.showPrintDialog(stage)) {
            Text halaman = new Text(txtStruk.getText());
            halaman.setFont(Font.font("Consolas", 10));
            if (job.printPage(halaman)) {
                job.endJob();
            }
        }
    }

    @FXML
    private void handleSalin() {
        ClipboardContent isi = new ClipboardContent();
        isi.putString(txtStruk.getText());
        Clipboard.getSystemClipboard().setContent(isi);
    }

    @FXML
    private void handleTutup() {
        Stage stage = (Stage) txtStruk.getScene().getWindow();
        stage.close();
    }
}
