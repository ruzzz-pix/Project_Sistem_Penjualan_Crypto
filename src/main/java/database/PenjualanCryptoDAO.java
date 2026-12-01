package main.java.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import main.java.model.AsetDigital;
import main.java.model.Customer;
import main.java.model.Penjual;
import main.java.model.PenjualanCrypto;
import main.java.model.Person;

/*
 * DAO untuk class PenjualanCrypto (association, materi TM13).
 * Tabel penjualan_crypto menyimpan id penjual dan id customer,
 * aset yang dipesan disimpan per baris di tabel detail_penjualan
 * (jumlah dan harga saat pesan ikut disimpan).
 */
public class PenjualanCryptoDAO {
    private static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    private final PersonDAO personDAO = new PersonDAO();

    // RETRIEVE: objek Penjual, Customer, dan AsetDigital dirakit lagi dari id yang tersimpan
    public List<PenjualanCrypto> findAll() throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.semuaPenjualan();
        }
        Map<Integer, Person> pihak = new HashMap<>();
        for (Person p : personDAO.findAll()) {
            pihak.put(p.getId(), p);
        }
        List<PenjualanCrypto> hasil = new ArrayList<>();
        Map<Integer, PenjualanCrypto> perId = new HashMap<>();
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            String sql = "SELECT id, invoice_no, tanggal_waktu, status, bukti_bayar, bukti_kirim, penjual_id, customer_id "
                    + "FROM penjualan_crypto ORDER BY id";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    Person penjual = pihak.get(rs.getInt("penjual_id"));
                    Person customer = pihak.get(rs.getInt("customer_id"));
                    if (!(penjual instanceof Penjual) || !(customer instanceof Customer)) {
                        continue;
                    }
                    Timestamp ts = rs.getTimestamp("tanggal_waktu");
                    PenjualanCrypto t = new PenjualanCrypto(rs.getInt("id"), rs.getString("invoice_no"),
                            ts == null ? "-" : ts.toLocalDateTime().format(FORMAT_WAKTU),
                            (Penjual) penjual, (Customer) customer);
                    t.setStatus(rs.getString("status"));
                    t.setBuktiBayar(rs.getString("bukti_bayar"));
                    t.setBuktiKirim(rs.getString("bukti_kirim"));
                    hasil.add(t);
                    perId.put(t.getId(), t);
                }
            }
            String sqlDetail = "SELECT penjualan_id, aset_id, nama_aset, jumlah, harga_per_unit, alamat_wallet, hash_kirim "
                    + "FROM detail_penjualan ORDER BY id";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sqlDetail)) {
                while (rs.next()) {
                    PenjualanCrypto t = perId.get(rs.getInt("penjualan_id"));
                    if (t != null) {
                        AsetDigital item = new AsetDigital(rs.getInt("aset_id"), rs.getString("nama_aset"),
                                rs.getDouble("jumlah"), rs.getDouble("harga_per_unit"));
                        item.setAlamatWallet(rs.getString("alamat_wallet"));
                        item.setHashKirim(rs.getString("hash_kirim"));
                        t.addAset(item);
                    }
                }
            }
        }
        return hasil;
    }

    // nomor invoice berikutnya, misalnya INV-004
    public String invoiceBaru() throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.invoiceBaru();
        }
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            int nomor;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COALESCE(MAX(id), 0) + 1 FROM penjualan_crypto")) {
                rs.next();
                nomor = rs.getInt(1);
            }
            // jaga-jaga kalau nomornya sudah terpakai
            try (PreparedStatement pstmt = conn.prepareStatement("SELECT 1 FROM penjualan_crypto WHERE invoice_no = ?")) {
                while (true) {
                    String invoice = String.format("INV-%03d", nomor);
                    pstmt.setString(1, invoice);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (!rs.next()) {
                            return invoice;
                        }
                    }
                    nomor++;
                }
            }
        }
    }

    // CREATE: header + detail dalam satu transaksi. Mengembalikan id baru.
    public int insert(PenjualanCrypto t) throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.tambahPenjualan(t);
        }
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int id;
                String sql = "INSERT INTO penjualan_crypto (invoice_no, tanggal_waktu, status, bukti_bayar, bukti_kirim, penjual_id, customer_id) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(sql, new String[] { "id" })) {
                    pstmt.setString(1, t.getInvoiceNo());
                    pstmt.setObject(2, LocalDateTime.now());
                    pstmt.setString(3, t.getStatus());
                    pstmt.setString(4, t.getBuktiBayar());
                    pstmt.setString(5, t.getBuktiKirim());
                    pstmt.setInt(6, t.getPenjual().getId());
                    pstmt.setInt(7, t.getCustomer().getId());
                    pstmt.executeUpdate();
                    try (ResultSet keys = pstmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal mengambil id transaksi baru");
                        }
                        id = keys.getInt(1);
                    }
                }
                String sqlDetail = "INSERT INTO detail_penjualan (penjualan_id, aset_id, nama_aset, jumlah, harga_per_unit, alamat_wallet) "
                        + "VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlDetail)) {
                    for (AsetDigital item : t.getListAset()) {
                        pstmt.setInt(1, id);
                        if (item.getId() > 0) {
                            pstmt.setInt(2, item.getId());
                        } else {
                            pstmt.setNull(2, Types.INTEGER);
                        }
                        pstmt.setString(3, item.getNamaAset());
                        pstmt.setDouble(4, item.getJumlahAset());
                        pstmt.setDouble(5, item.getHargaPerUnit());
                        pstmt.setString(6, item.getAlamatWallet());
                        pstmt.executeUpdate();
                    }
                }
                conn.commit();
                return id;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // UPDATE status + bukti (dipakai setelah input ID bayar dan verifikasi)
    public void updateStatus(PenjualanCrypto t) throws SQLException {
        if (DemoStore.AKTIF) {
            return; // objeknya sama dengan yang di memori, jadi sudah ikut berubah
        }
        String sql = "UPDATE penjualan_crypto SET status = ?, bukti_bayar = ?, bukti_kirim = ? WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, t.getStatus());
            pstmt.setString(2, t.getBuktiBayar());
            pstmt.setString(3, t.getBuktiKirim());
            pstmt.setInt(4, t.getId());
            pstmt.executeUpdate();
        }
    }

    // Kirim aset: kurangi stok semua item, simpan hash tiap item, dan ubah status jadi SELESAI
    // dalam satu transaksi. Hash per item sudah diisi controller lewat setHashKirim.
    // false kalau ada stok yang tidak cukup (tidak ada yang berubah).
    public boolean kirimAset(PenjualanCrypto t, String hash) throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.kurangiStok(t);
        }
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sqlStok = "UPDATE aset_digital SET jumlah_aset = jumlah_aset - ? "
                        + "WHERE penjual_id = ? AND nama_aset = ? AND jumlah_aset >= ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlStok)) {
                    for (AsetDigital item : t.getListAset()) {
                        pstmt.setDouble(1, item.getJumlahAset());
                        pstmt.setInt(2, t.getPenjual().getId());
                        pstmt.setString(3, item.getNamaAset());
                        pstmt.setDouble(4, item.getJumlahAset());
                        if (pstmt.executeUpdate() == 0) {
                            conn.rollback();
                            return false;
                        }
                    }
                }
                // satu baris detail = satu aset ke satu wallet, jadi dicari lewat nama aset dan wallet-nya
                String sqlHash = "UPDATE detail_penjualan SET hash_kirim = ? "
                        + "WHERE penjualan_id = ? AND nama_aset = ? AND alamat_wallet = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlHash)) {
                    for (AsetDigital item : t.getListAset()) {
                        pstmt.setString(1, item.getHashKirim());
                        pstmt.setInt(2, t.getId());
                        pstmt.setString(3, item.getNamaAset());
                        pstmt.setString(4, item.getAlamatWallet());
                        pstmt.executeUpdate();
                    }
                }
                String sqlStatus = "UPDATE penjualan_crypto SET status = ?, bukti_kirim = ? WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlStatus)) {
                    pstmt.setString(1, PenjualanCrypto.SELESAI);
                    pstmt.setString(2, hash);
                    pstmt.setInt(3, t.getId());
                    pstmt.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // DELETE: detail ikut terhapus (ON DELETE CASCADE)
    public void delete(int id) throws SQLException {
        if (DemoStore.AKTIF) {
            DemoStore.hapusPenjualan(id);
            return;
        }
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("DELETE FROM penjualan_crypto WHERE id = ?")) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        }
    }
}
