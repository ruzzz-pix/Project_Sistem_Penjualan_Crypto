package main.java.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import main.java.model.AsetDigital;

/*
 * DAO untuk class AsetDigital (tabel aset_digital = katalog milik penjual).
 * Di katalog, kolom jumlah_aset berarti stok.
 */
public class AsetDigitalDAO {

    public List<AsetDigital> findByPenjual(int penjualId) throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.semuaAset();
        }
        String sql = "SELECT id, nama_aset, jumlah_aset, harga_per_unit FROM aset_digital WHERE penjual_id = ? ORDER BY id";
        List<AsetDigital> hasil = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, penjualId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new AsetDigital(rs.getInt("id"), rs.getString("nama_aset"),
                            rs.getDouble("jumlah_aset"), rs.getDouble("harga_per_unit")));
                }
            }
        }
        return hasil;
    }

    // CREATE, mengembalikan id baru
    public int insert(AsetDigital a, int penjualId) throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.tambahAset(a);
        }
        String sql = "INSERT INTO aset_digital (nama_aset, jumlah_aset, harga_per_unit, penjual_id) VALUES (?, ?, ?, ?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, new String[] { "id" })) {
            pstmt.setString(1, a.getNamaAset());
            pstmt.setDouble(2, a.getJumlahAset());
            pstmt.setDouble(3, a.getHargaPerUnit());
            pstmt.setInt(4, penjualId);
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Gagal mengambil id aset baru");
                }
                return keys.getInt(1);
            }
        }
    }

    public void update(AsetDigital a) throws SQLException {
        if (DemoStore.AKTIF) {
            DemoStore.ubahAset(a);
            return;
        }
        String sql = "UPDATE aset_digital SET nama_aset = ?, jumlah_aset = ?, harga_per_unit = ? WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, a.getNamaAset());
            pstmt.setDouble(2, a.getJumlahAset());
            pstmt.setDouble(3, a.getHargaPerUnit());
            pstmt.setInt(4, a.getId());
            pstmt.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        if (DemoStore.AKTIF) {
            DemoStore.hapusAset(id);
            return;
        }
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("DELETE FROM aset_digital WHERE id = ?")) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        }
    }
}
