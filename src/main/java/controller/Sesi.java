package main.java.controller;

import java.sql.SQLException;

import javafx.stage.Stage;
import main.java.database.PersonDAO;
import main.java.model.Customer;
import main.java.model.Penjual;
import main.java.model.Person;

/*
 * Data yang dipakai bareng oleh beberapa jendela.
 * penjualAktif: admin yang login, diisi LoginController.
 * customerAktif: pembeli terakhir yang belanja di jendela pembeli (tanpa login).
 */
public class Sesi {
    private static Penjual penjualAktif;
    private static Customer customerAktif;
    private static Penjual penjualToko;
    private static Stage jendelaPembeli;

    public static Penjual getPenjualAktif() {
        return penjualAktif;
    }

    public static void setPenjualAktif(Penjual penjual) {
        penjualAktif = penjual;
    }

    public static Customer getCustomerAktif() {
        return customerAktif;
    }

    public static void setCustomerAktif(Customer customer) {
        customerAktif = customer;
    }

    public static Stage getJendelaPembeli() {
        return jendelaPembeli;
    }

    public static void setJendelaPembeli(Stage stage) {
        jendelaPembeli = stage;
    }

    // dipanggil setelah profil toko diubah, supaya pembeli membaca rekening terbaru
    public static void muatUlangToko() {
        penjualToko = null;
    }

    // Toko cuma punya satu penjual. Pembeli belanja di katalog penjual itu,
    // jadi ambil penjual pertama dari database. null kalau belum ada.
    public static Penjual penjualToko() throws SQLException {
        if (penjualAktif != null) {
            return penjualAktif;
        }
        if (penjualToko == null) {
            for (Person p : new PersonDAO().findAll()) {
                if (p instanceof Penjual) {
                    penjualToko = (Penjual) p;
                    break;
                }
            }
        }
        return penjualToko;
    }
}
