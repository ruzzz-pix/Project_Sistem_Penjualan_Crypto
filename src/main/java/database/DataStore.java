package main.java.database;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import main.java.model.AsetDigital;
import main.java.model.Customer;
import main.java.model.Pembayaran;
import main.java.model.Penjual;
import main.java.model.PenjualanCrypto;
import main.java.model.Person;


public class DataStore {
    private static final ObservableList<Person> daftarPihak = FXCollections.observableArrayList();
    private static final ObservableList<Pembayaran> daftarRekening = FXCollections.observableArrayList();
    private static final ObservableList<PenjualanCrypto> daftarTransaksi = FXCollections.observableArrayList();

    // penjual yang sedang dipakai (sementara admin bawaan, nanti dari form login)
    private static Penjual penjualAktif;

    private static int idPerson = 0;
    private static int idRekening = 0;
    private static int idAset = 0;
    private static int idTransaksi = 0;
    private static int nomorInvoice = 0;
    private static int nomorCustomer = 0;
    private static int nomorPenjual = 0;

    private static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    // data contoh, supaya aplikasi nggak kosong waktu pertama dibuka
    static {
        Pembayaran rekening = new Pembayaran(idRekeningBaru(), "BCA", "1234567890", "Budi Santoso");
        daftarRekening.add(rekening);

        penjualAktif = new Penjual(idPersonBaru(), kodePenjualBaru(), "Budi", "PT Kripto Nusantara", rekening);
        penjualAktif.signUp("admin", "admin123");
        penjualAktif.addKatalog(new AsetDigital(idAsetBaru(), "BTC", 2, 1500000000));
        penjualAktif.addKatalog(new AsetDigital(idAsetBaru(), "ETH", 10, 50000000));
        daftarPihak.add(penjualAktif);

        Customer andi = new Customer(idPersonBaru(), kodeCustomerBaru(), "Andi Wijaya", "0xAbC123");
        daftarPihak.add(andi);

        PenjualanCrypto contoh = new PenjualanCrypto(idTransaksiBaru(), invoiceBaru(), waktuSekarang(), penjualAktif, andi);
        contoh.addAset(new AsetDigital(0, "BTC", 0.5, 1500000000));
        contoh.addAset(new AsetDigital(0, "ETH", 2, 50000000));
        daftarTransaksi.add(contoh);
    }

    public static ObservableList<Person> getDaftarPihak() {
        return daftarPihak;
    }

    public static ObservableList<Pembayaran> getDaftarRekening() {
        return daftarRekening;
    }

    public static ObservableList<PenjualanCrypto> getDaftarTransaksi() {
        return daftarTransaksi;
    }

    public static ObservableList<AsetDigital> getKatalog() {
        return penjualAktif.getKatalog();
    }

    public static Penjual getPenjualAktif() {
        return penjualAktif;
    }

    // pengganti auto increment
    public static int idPersonBaru() {
        return ++idPerson;
    }

    public static int idRekeningBaru() {
        return ++idRekening;
    }

    public static int idAsetBaru() {
        return ++idAset;
    }

    public static int idTransaksiBaru() {
        return ++idTransaksi;
    }

    public static String invoiceBaru() {
        return String.format("INV-%03d", ++nomorInvoice);
    }

    public static String kodeCustomerBaru() {
        return String.format("CST-%03d", ++nomorCustomer);
    }

    public static String kodePenjualBaru() {
        return String.format("PJ-%03d", ++nomorPenjual);
    }

    public static String waktuSekarang() {
        return LocalDateTime.now().format(FORMAT_WAKTU);
    }
}
