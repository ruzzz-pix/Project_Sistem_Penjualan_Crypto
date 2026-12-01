package main.java.database;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import main.java.model.AsetDigital;
import main.java.model.Customer;
import main.java.model.Pembayaran;
import main.java.model.Penjual;
import main.java.model.PenjualanCrypto;
import main.java.model.Person;

/*
 * Data contoh di memori, dipakai selama database belum beres.
 * Semua DAO cek AKTIF dulu. Kalau true, DAO baca dan tulis ke sini, bukan ke PostgreSQL.
 * Datanya hilang waktu aplikasi ditutup.
 *
 * Kalau database sudah siap, ubah AKTIF jadi false. Selain itu tidak ada yang perlu diganti.
 */
public class DemoStore {
    public static final boolean AKTIF = false;

    private static final List<Person> PIHAK = new ArrayList<>();
    private static final List<AsetDigital> ASET = new ArrayList<>();
    private static final List<PenjualanCrypto> PENJUALAN = new ArrayList<>();
    private static int idPerson = 1;
    private static int idAset = 1;
    private static int idPenjualan = 1;
    private static int idRekening = 1;

    static {
        Penjual admin = new Penjual(idPerson++, "PJ-001", "Budi Santoso", "PT Kripto Nusantara",
                new Pembayaran(idRekening++, "BCA", "1234567890", "Budi Santoso"));
        admin.signUp("admin", "admin123");
        Customer andi = new Customer(idPerson++, "CST-001", "Andi Pratama", "0xA1b2C3d4E5f6a7B8c9D0");
        Customer sari = new Customer(idPerson++, "CST-002", "Sari Wulandari", "0x9F8e7D6c5B4a3f2E1d0C");
        PIHAK.add(admin);
        PIHAK.add(andi);
        PIHAK.add(sari);

        AsetDigital btc = new AsetDigital(idAset++, "BTC", 2.5, 1050000000);
        AsetDigital eth = new AsetDigital(idAset++, "ETH", 20, 55000000);
        AsetDigital sol = new AsetDigital(idAset++, "SOL", 150, 2800000);
        ASET.add(btc);
        ASET.add(eth);
        ASET.add(sol);

        PenjualanCrypto a = baru("INV-001", "17-11-2026 09:15", admin, andi, PenjualanCrypto.MENUNGGU_BAYAR);
        a.addAset(item(btc, 0.5, "bc1qandi7x9k2m"));
        a.addAset(item(eth, 1, andi.getAlamatWallet()));

        PenjualanCrypto b = baru("INV-002", "17-11-2026 13:40", admin, sari, PenjualanCrypto.DIPROSES);
        b.addAset(item(eth, 5, sari.getAlamatWallet()));
        b.setBuktiBayar("TRX-88231");

        PenjualanCrypto c = baru("INV-003", "18-11-2026 08:05", admin, andi, PenjualanCrypto.SELESAI);
        AsetDigital solAndi = item(sol, 100, "7xKXandiSoL3aBc");
        solAndi.setHashKirim("5d1f8a2c9e7b4036");
        c.addAset(solAndi);
        c.setBuktiBayar("TRX-88307");
        c.setBuktiKirim("5d1f8a2c9e7b4036");
    }

    // salinan aset katalog untuk dimasukkan ke pesanan, lengkap dengan wallet tujuannya
    private static AsetDigital item(AsetDigital katalog, double jumlah, String wallet) {
        AsetDigital x = new AsetDigital(katalog.getId(), katalog.getNamaAset(), jumlah, katalog.getHargaPerUnit());
        x.setAlamatWallet(wallet);
        return x;
    }

    private static PenjualanCrypto baru(String invoice, String waktu, Penjual penjual, Customer customer, String status) {
        PenjualanCrypto t = new PenjualanCrypto(idPenjualan++, invoice, waktu, penjual, customer);
        t.setStatus(status);
        PENJUALAN.add(t);
        return t;
    }

    // teks status di bawah tabel
    public static String statusTerhubung() {
        return AKTIF ? "Status: Mode tampilan, memakai data contoh (belum pakai database)!"
                : "Status: Connected to PostgreSQL successfully!";
    }

    // ---------- person ----------

    static List<Person> semuaPihak() {
        return new ArrayList<>(PIHAK);
    }

    static Penjual cariPenjual(String username) {
        for (Person p : PIHAK) {
            if (p instanceof Penjual && username != null && username.equals(((Penjual) p).getUsername())) {
                return (Penjual) p;
            }
        }
        return null;
    }

    static int tambahPihak(Person p) {
        p.setId(idPerson++);
        if (p instanceof Penjual && ((Penjual) p).getRekening() != null) {
            ((Penjual) p).getRekening().setId(idRekening++);
        }
        PIHAK.add(p);
        return p.getId();
    }

    static void ubahPihak(Person p) {
        for (int i = 0; i < PIHAK.size(); i++) {
            if (PIHAK.get(i).getId() == p.getId()) {
                PIHAK.set(i, p);
                return;
            }
        }
    }

    static void hapusPihak(Person p) throws SQLException {
        for (PenjualanCrypto t : PENJUALAN) {
            if (t.getPenjual().getId() == p.getId() || t.getCustomer().getId() == p.getId()) {
                throw new SQLException("Masih dipakai transaksi " + t.getInvoiceNo() + ", tidak bisa dihapus.");
            }
        }
        PIHAK.removeIf(x -> x.getId() == p.getId());
        if (p instanceof Penjual) {
            ASET.clear();
        }
    }

    static String kodeBaru(String awalan) {
        int terbesar = 0;
        for (Person p : PIHAK) {
            if (p.getKode() != null && p.getKode().startsWith(awalan + "-")) {
                try {
                    terbesar = Math.max(terbesar, Integer.parseInt(p.getKode().substring(awalan.length() + 1)));
                } catch (NumberFormatException e) {
                    // kode yang bukan angka dilewati
                }
            }
        }
        return String.format("%s-%03d", awalan, terbesar + 1);
    }

    // ---------- aset ----------

    static List<AsetDigital> semuaAset() {
        return new ArrayList<>(ASET);
    }

    static int tambahAset(AsetDigital a) {
        a.setId(idAset++);
        ASET.add(a);
        return a.getId();
    }

    static void ubahAset(AsetDigital a) {
        for (int i = 0; i < ASET.size(); i++) {
            if (ASET.get(i).getId() == a.getId()) {
                ASET.set(i, a);
                return;
            }
        }
    }

    static void hapusAset(int id) {
        ASET.removeIf(x -> x.getId() == id);
    }

    // ---------- penjualan ----------

    static List<PenjualanCrypto> semuaPenjualan() {
        return new ArrayList<>(PENJUALAN);
    }

    static String invoiceBaru() {
        int nomor = idPenjualan;
        while (true) {
            String invoice = String.format("INV-%03d", nomor);
            boolean terpakai = false;
            for (PenjualanCrypto t : PENJUALAN) {
                if (invoice.equals(t.getInvoiceNo())) {
                    terpakai = true;
                }
            }
            if (!terpakai) {
                return invoice;
            }
            nomor++;
        }
    }

    static int tambahPenjualan(PenjualanCrypto t) {
        t.setId(idPenjualan++);
        PENJUALAN.add(t);
        return t.getId();
    }

    static void hapusPenjualan(int id) {
        PENJUALAN.removeIf(x -> x.getId() == id);
    }

    // kurangi stok semua item. false kalau ada yang kurang, dan stok tidak berubah sama sekali.
    static boolean kurangiStok(PenjualanCrypto t) {
        for (AsetDigital item : t.getListAset()) {
            AsetDigital stok = cariStok(item.getNamaAset());
            if (stok == null || stok.getJumlahAset() < item.getJumlahAset()) {
                return false;
            }
        }
        for (AsetDigital item : t.getListAset()) {
            AsetDigital stok = cariStok(item.getNamaAset());
            stok.setJumlahAset(stok.getJumlahAset() - item.getJumlahAset());
        }
        return true;
    }

    private static AsetDigital cariStok(String nama) {
        for (AsetDigital a : ASET) {
            if (a.getNamaAset().equalsIgnoreCase(nama)) {
                return a;
            }
        }
        return null;
    }
}
