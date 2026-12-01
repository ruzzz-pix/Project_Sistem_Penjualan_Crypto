package main.java.controller;

import java.sql.SQLException;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.database.AsetDigitalDAO;
import main.java.database.DemoStore;
import main.java.database.PenjualanCryptoDAO;
import main.java.database.PersonDAO;
import main.java.model.AsetDigital;
import main.java.model.Customer;
import main.java.model.Penjual;
import main.java.model.PenjualanCrypto;

/*
 * Controller tab Beli Crypto (beli_crypto.fxml), sisi pembeli tanpa login.
 * Pembeli mengisi nama, lalu memasukkan satu atau beberapa aset ke keranjang.
 * Tiap aset diberi wallet tujuan sendiri karena BTC, ETH, dan lainnya beda jaringan.
 * Bayar Sekarang menyimpan semua isi keranjang sebagai satu transaksi berstatus MENUNGGU_BAYAR
 * (tiap aset jadi satu baris di detail_penjualan). Aset yang sama ke wallet yang sama
 * tidak jadi dua baris: jumlahnya digabung. Wallet aset pertama dipakai untuk mengenali pembeli.
 */
public class BeliCryptoController extends BaseController {
    @FXML private TextField txtNama;
    @FXML private TextField txtProduk;
    @FXML private TextField txtJumlah;
    @FXML private TextField txtWalletTujuan;
    @FXML private Label lblTotal;
    @FXML private Label lblRekening;
    @FXML private Label lblStatus;
    @FXML private TableView<AsetDigital> tblProduk;
    @FXML private TableColumn<AsetDigital, String> colHarga;
    @FXML private TableColumn<AsetDigital, String> colStok;
    @FXML private TableView<AsetDigital> tblKeranjang;
    @FXML private TableColumn<AsetDigital, String> colItemAset;
    @FXML private TableColumn<AsetDigital, String> colItemJumlah;
    @FXML private TableColumn<AsetDigital, String> colItemWallet;
    @FXML private TableColumn<AsetDigital, String> colItemSubtotal;

    private final PersonDAO personDAO = new PersonDAO();
    private final AsetDigitalDAO asetDAO = new AsetDigitalDAO();
    private final PenjualanCryptoDAO penjualanDAO = new PenjualanCryptoDAO();

    // keranjang = transaksi yang belum disimpan. Isinya aset yang dipesan (jumlahAset = jumlah beli).
    private PenjualanCrypto keranjang = new PenjualanCrypto();
    private final ObservableList<AsetDigital> isiKeranjang = FXCollections.observableArrayList();

    private UserWindowController jendela;
    private Penjual toko;

    public void setJendela(UserWindowController jendela) {
        this.jendela = jendela;
    }

    @FXML
    public void initialize() {
        colHarga.setCellValueFactory(c -> Bindings.createStringBinding(
                () -> PenjualanCrypto.rupiah(c.getValue().getHargaPerUnit()), c.getValue().hargaPerUnitProperty()));
        colStok.setCellValueFactory(c -> Bindings.createStringBinding(
                () -> PenjualanCrypto.angka(c.getValue().getJumlahAset()), c.getValue().jumlahAsetProperty()));

        colItemAset.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNamaAset()));
        colItemJumlah.setCellValueFactory(c -> new ReadOnlyStringWrapper(PenjualanCrypto.angka(c.getValue().getJumlahAset())));
        colItemWallet.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getAlamatWallet()));
        colItemSubtotal.setCellValueFactory(c -> new ReadOnlyStringWrapper(PenjualanCrypto.rupiah(c.getValue().hitungNilaiAset())));
        tblKeranjang.setItems(isiKeranjang);

        // pilih baris -> nama produk masuk ke form
        tblProduk.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) ->
                txtProduk.setText(baru == null ? "" : baru.getNamaAset()));

        // kalau pernah belanja, nama terisi lagi
        Customer terakhir = Sesi.getCustomerAktif();
        if (terakhir != null) {
            txtNama.setText(terakhir.getNama());
        }
        muatProduk();
        tampilkanKeranjang();
    }

    private void muatProduk() {
        try {
            toko = Sesi.penjualToko();
            if (toko == null) {
                lblStatus.setText("Status: Belum ada penjual di database, produk belum bisa ditampilkan.");
                return;
            }
            toko.getKatalog().setAll(asetDAO.findByPenjual(toko.getId()));
            tblProduk.setItems(toko.getKatalog());
            lblRekening.setText(TeksRekening.dari(toko));
            lblStatus.setText(DemoStore.statusTerhubung() + " (" + toko.getKatalog().size() + " produk)");
        } catch (SQLException e) {
            lblStatus.setText("Status: Connection failed! " + e.getMessage());
            e.printStackTrace();
        }
    }

    // total dihitung dari objek PenjualanCrypto, jadi rumus biayanya sama dengan transaksi asli
    private void tampilkanKeranjang() {
        isiKeranjang.setAll(keranjang.getListAset());
        tblKeranjang.refresh();
        if (isiKeranjang.isEmpty()) {
            lblTotal.setText("Keranjang masih kosong.");
            return;
        }
        lblTotal.setText(isiKeranjang.size() + " aset   |   Total aset " + PenjualanCrypto.rupiah(keranjang.hitungTotalAset())
                + "   |   Total bayar (dengan biaya) " + PenjualanCrypto.rupiah(keranjang.hitungTotalPembayaran()));
    }

    // baris keranjang untuk aset dan wallet yang sama, null kalau belum ada
    private AsetDigital cariDiKeranjang(int idAset, String wallet) {
        for (AsetDigital item : keranjang.getListAset()) {
            if (item.getId() == idAset && item.getAlamatWallet().equalsIgnoreCase(wallet)) {
                return item;
            }
        }
        return null;
    }

    // total aset ini di keranjang, dari semua wallet, untuk dicek ke stok
    private double totalDiKeranjang(int idAset) {
        double total = 0;
        for (AsetDigital item : keranjang.getListAset()) {
            if (item.getId() == idAset) {
                total += item.getJumlahAset();
            }
        }
        return total;
    }

    @FXML
    private void handleTambahKeranjang() {
        AsetDigital produk = tblProduk.getSelectionModel().getSelectedItem();
        if (produk == null) {
            showWarning("Pilih produk dulu dengan klik salah satu baris di tabel.");
            return;
        }
        double jumlah;
        try {
            jumlah = parseAngka(txtJumlah.getText());
        } catch (NumberFormatException e) {
            showWarning("Salah input! Jumlah harus angka, misalnya 0,5 atau 2.");
            return;
        }
        if (jumlah <= 0) {
            showWarning("Jumlah harus lebih dari 0.");
            return;
        }
        String wallet = txtWalletTujuan.getText() == null ? "" : txtWalletTujuan.getText().trim();
        if (wallet.isEmpty()) {
            showWarning("Isi wallet tujuan untuk " + produk.getNamaAset() + ". Pastikan alamatnya sesuai jaringan aset ini.");
            return;
        }
        // yang sudah ada di keranjang ikut dihitung, supaya totalnya tidak melebihi stok
        double sudah = totalDiKeranjang(produk.getId());
        if (sudah + jumlah > produk.getJumlahAset()) {
            showWarning("Jumlah melebihi stok. Stok " + produk.getNamaAset() + ": "
                    + PenjualanCrypto.angka(produk.getJumlahAset()) + ", sudah di keranjang: " + PenjualanCrypto.angka(sudah));
            return;
        }
        AsetDigital item = cariDiKeranjang(produk.getId(), wallet);
        if (item == null) {
            item = new AsetDigital(produk.getId(), produk.getNamaAset(), jumlah, produk.getHargaPerUnit());
            item.setAlamatWallet(wallet);
            keranjang.addAset(item);
        } else {
            item.setJumlahAset(item.getJumlahAset() + jumlah);
        }
        txtJumlah.clear();
        txtWalletTujuan.clear();
        tblProduk.getSelectionModel().clearSelection();
        tampilkanKeranjang();
    }

    @FXML
    private void handleHapusItem() {
        AsetDigital item = tblKeranjang.getSelectionModel().getSelectedItem();
        if (item == null) {
            showWarning("Pilih dulu item di tabel keranjang.");
            return;
        }
        keranjang.getListAset().remove(item);
        tampilkanKeranjang();
    }

    @FXML
    private void handleKosongkan() {
        keranjang = new PenjualanCrypto();
        tampilkanKeranjang();
    }

    // checkout: semua isi keranjang jadi satu transaksi
    @FXML
    private void handleBeli() {
        if (toko == null) {
            showWarning("Belum ada penjual, jadi belum ada produk yang bisa dibeli.");
            return;
        }
        if (keranjang.getListAset().isEmpty()) {
            showWarning("Keranjang masih kosong. Pilih produk, isi jumlah, lalu klik Tambah ke Keranjang.");
            return;
        }
        String nama = txtNama.getText() == null ? "" : txtNama.getText().trim();
        // pembeli tidak login, jadi dikenali lewat wallet aset pertama di keranjang
        String wallet = keranjang.getListAset().get(0).getAlamatWallet();
        Customer pembeli = new Customer(0, "", nama, wallet);
        if (!pembeli.validate()) {
            showWarning("Nama wajib diisi.");
            return;
        }
        // stok dicek sekali lagi dengan data katalog terbaru
        muatProduk();
        for (AsetDigital item : keranjang.getListAset()) {
            AsetDigital stok = cariDiKatalog(item.getId());
            if (stok == null || totalDiKeranjang(item.getId()) > stok.getJumlahAset()) {
                showWarning("Stok " + item.getNamaAset() + " tidak cukup lagi. Kurangi jumlahnya di keranjang.");
                return;
            }
        }
        try {
            Customer customer = cariAtauBuatCustomer(pembeli);
            PenjualanCrypto transaksi = keranjang;
            transaksi.setInvoiceNo(penjualanDAO.invoiceBaru());
            transaksi.setTanggalWaktu(PenjualanCrypto.waktuSekarang());
            transaksi.setPenjual(toko);
            transaksi.setCustomer(customer);
            transaksi.setId(penjualanDAO.insert(transaksi));

            Sesi.setCustomerAktif(customer);
            if (jendela != null) {
                jendela.setNamaPembeli(customer.getNama());
            }
            keranjang = new PenjualanCrypto();
            clearForm();
            bayarSekarang(transaksi);
        } catch (SQLException e) {
            showError("Gagal menyimpan pesanan", e.getMessage());
            e.printStackTrace();
        }
    }

    private AsetDigital cariDiKatalog(int idAset) {
        for (AsetDigital a : toko.getKatalog()) {
            if (a.getId() == idAset) {
                return a;
            }
        }
        return null;
    }

    // rekening dan nominal ditampilkan, pembeli mengisi ID transaksi transfer.
    // Setelah diisi status jadi MENUNGGU_VERIFIKASI. Kalau dibatalkan, bisa diisi nanti lewat Histori Transaksi.
    private void bayarSekarang(PenjualanCrypto transaksi) {
        String bukti = mintaInput("Pembayaran " + transaksi.getInvoiceNo(), TeksRekening.instruksiBayar(transaksi));
        if (bukti == null) {
            showAlert("Menunggu pembayaran", "Pesanan " + transaksi.getInvoiceNo()
                    + " tersimpan dengan status MENUNGGU_BAYAR.\nID transaksi bisa diisi nanti di Histori Transaksi.");
            return;
        }
        transaksi.kirimBuktiBayar(bukti);
        try {
            penjualanDAO.updateStatus(transaksi);
        } catch (SQLException e) {
            showError("Gagal menyimpan status", e.getMessage());
            return;
        }
        showAlert("Menunggu verifikasi", "ID transaksi tersimpan.\nStatus " + transaksi.getInvoiceNo()
                + " sekarang MENUNGGU_VERIFIKASI. Admin akan memeriksa pembayaranmu.");
    }

    // wallet yang sama dianggap pembeli yang sama, jadi datanya tidak dobel
    private Customer cariAtauBuatCustomer(Customer input) throws SQLException {
        for (Customer c : personDAO.findAllCustomer()) {
            if (c.getAlamatWallet().equalsIgnoreCase(input.getAlamatWallet())) {
                return c;
            }
        }
        input.setKode(personDAO.kodeBaru("CST"));
        input.setId(personDAO.insert(input));
        return input;
    }

    @FXML
    private void handleBersihkan() {
        clearForm();
        txtNama.clear();
    }

    @FXML
    private void handleMuatUlang() {
        muatProduk();
    }

    // nama dibiarkan, jadi pembeli bisa langsung beli lagi
    @Override
    protected void clearForm() {
        txtJumlah.clear();
        txtWalletTujuan.clear();
        tblProduk.getSelectionModel().clearSelection();
        txtProduk.clear();
        tampilkanKeranjang();
        muatProduk();
    }
}
