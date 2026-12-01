package main.java.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import main.java.model.Pembayaran;

/*
 * DAO untuk class Pembayaran (tabel pembayaran = rekening tujuan transfer).
 * Insert/update/delete menerima Connection supaya bisa ikut transaksi PersonDAO
 * (rekening disimpan bersamaan dengan data penjual).
 */
public class PembayaranDAO {

    public List<Pembayaran> findAll() throws SQLException {
        String sql = "SELECT id, bank, nomor_rekening, atas_nama FROM pembayaran ORDER BY id";
        List<Pembayaran> hasil = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                hasil.add(new Pembayaran(rs.getInt("id"), rs.getString("bank"),
                        rs.getString("nomor_rekening"), rs.getString("atas_nama")));
            }
        }
        return hasil;
    }

    // mengembalikan id baru (auto increment)
    public int insert(Connection conn, Pembayaran p) throws SQLException {
        String sql = "INSERT INTO pembayaran (bank, nomor_rekening, atas_nama) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql, new String[] { "id" })) {
            pstmt.setString(1, p.getBank());
            pstmt.setString(2, p.getNomorRekening());
            pstmt.setString(3, p.getAtasNama());
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Gagal mengambil id pembayaran baru");
                }
                return keys.getInt(1);
            }
        }
    }

    public void update(Connection conn, Pembayaran p) throws SQLException {
        String sql = "UPDATE pembayaran SET bank = ?, nomor_rekening = ?, atas_nama = ? WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, p.getBank());
            pstmt.setString(2, p.getNomorRekening());
            pstmt.setString(3, p.getAtasNama());
            pstmt.setInt(4, p.getId());
            pstmt.executeUpdate();
        }
    }

    public void delete(Connection conn, int id) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement("DELETE FROM pembayaran WHERE id = ?")) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        }
    }
}
