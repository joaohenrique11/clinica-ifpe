package com.clinica.dao;

import com.clinica.model.Consultorio;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ConsultorioDao {
    public List<Consultorio> listar() throws SQLException {
        try (Connection c = Database.conectar(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT idConsultorio, Sala FROM Consultorio ORDER BY Sala")) {
            List<Consultorio> lista = new ArrayList<>();
            while (rs.next()) lista.add(new Consultorio(rs.getInt(1), rs.getString(2)));
            return lista;
        }
    }
}
