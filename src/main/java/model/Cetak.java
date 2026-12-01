package main.java.model;

/*
 * Interface Cetak
 * Dipakai class yang bisa bikin struk.
 * Versi GUI: struk() mengembalikan teks supaya bisa ditampilkan di jendela invoice.
 */
public interface Cetak {
    String TOKO = "Toko Crypto Kita"; // otomatis public static final
    String ALAMAT = "Jakarta, Indonesia"; // otomatis public static final

    String struk(); // otomatis public abstract
}
