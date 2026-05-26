package controlador;

import dao.VentaDAO;
import modelo.DetalleVenta;
import modelo.Usuario;
import modelo.Venta;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "VentaServlet", urlPatterns = {"/VentaServlet"})
public class VentaServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
            
        Usuario user = (Usuario) request.getSession().getAttribute("usuarioEnSesion");
        if(user == null) {
            response.sendRedirect("index.jsp");
            return;
        }

        // Obtener los arrays desde el formulario dinámico
        String[] idsProductos = request.getParameterValues("idProducto[]");
        String[] cantidades = request.getParameterValues("cantidad[]");
        String[] precios = request.getParameterValues("precio[]");

        if (idsProductos == null || idsProductos.length == 0) {
            // No enviaron datos
            response.sendRedirect("registrar_venta.jsp?error=vacio");
            return;
        }

        double totalGlobal = 0;
        List<DetalleVenta> listaDetalle = new ArrayList<>();

        for (int i = 0; i < idsProductos.length; i++) {
            int id = Integer.parseInt(idsProductos[i]);
            int cant = Integer.parseInt(cantidades[i]);
            double pre = Double.parseDouble(precios[i]);
            
            totalGlobal += (cant * pre);
            
            DetalleVenta det = new DetalleVenta();
            det.setIdProducto(id);
            det.setCantidad(cant);
            det.setPrecioUnitario(pre);
            listaDetalle.add(det);
        }

        // Toda la lógica transaccional solicitada, encapsulada directamente en el Servlet
        config.Conexion cn = new config.Conexion();
        java.sql.Connection con = null;
        
        try {
            con = cn.getConnection();
            con.setAutoCommit(false); // Iniciar Transacción
            
            // 1. Validar si hay stock suficiente en la tabla productos
            String sqlCheck = "SELECT nombre, stock FROM productos WHERE id_producto = ?";
            try (java.sql.PreparedStatement psCheck = con.prepareStatement(sqlCheck)) {
                for (DetalleVenta d : listaDetalle) {
                    psCheck.setInt(1, d.getIdProducto());
                    try (java.sql.ResultSet rsCheck = psCheck.executeQuery()) {
                        if (rsCheck.next()) {
                            int stockDisponible = rsCheck.getInt("stock");
                            if (stockDisponible < d.getCantidad()) {
                                // Falló la validación -> Deshacemos todo por seguridad
                                con.rollback();
                                response.sendRedirect("registrar_venta.jsp?error=stock&producto=" + java.net.URLEncoder.encode(rsCheck.getString("nombre"), "UTF-8"));
                                return;
                            }
                        }
                    }
                }
            }
            
            // 2. Insertar en ventas y recuperar el ID generado
            int idVentaGenerado = 0;
            String sqlVenta = "INSERT INTO ventas(total, id_usuario) VALUES(?, ?) RETURNING id_venta";
            try (java.sql.PreparedStatement psVenta = con.prepareStatement(sqlVenta)) {
                psVenta.setDouble(1, totalGlobal);
                psVenta.setInt(2, user.getIdUsuario());
                try (java.sql.ResultSet rs = psVenta.executeQuery()) {
                    if (rs.next()) {
                        idVentaGenerado = rs.getInt(1);
                    }
                }
            }
            
            if (idVentaGenerado == 0) {
                con.rollback();
                response.sendRedirect("registrar_venta.jsp?error=db");
                return;
            }
            
            // 3. Insertar el detalle en detalle_ventas 
            // 4. Update restando la cantidad vendida al stock del producto
            String sqlDetalle = "INSERT INTO detalle_ventas(id_venta, id_producto, cantidad, precio_unitario) VALUES(?, ?, ?, ?)";
            String sqlUpdateStock = "UPDATE productos SET stock = stock - ? WHERE id_producto = ?";
            
            try (java.sql.PreparedStatement psDetalle = con.prepareStatement(sqlDetalle);
                 java.sql.PreparedStatement psStock = con.prepareStatement(sqlUpdateStock)) {
                 
                for (DetalleVenta d : listaDetalle) {
                    // Detalle
                    psDetalle.setInt(1, idVentaGenerado);
                    psDetalle.setInt(2, d.getIdProducto());
                    psDetalle.setInt(3, d.getCantidad());
                    psDetalle.setDouble(4, d.getPrecioUnitario());
                    psDetalle.addBatch();
                    
                    // Stock Update
                    psStock.setInt(1, d.getCantidad());
                    psStock.setInt(2, d.getIdProducto());
                    psStock.addBatch();
                }
                
                psDetalle.executeBatch();
                psStock.executeBatch();
            }
            
            // Confirmamos la transacción
            con.commit();
            response.sendRedirect("registrar_venta.jsp?exito=ok");

        } catch (Exception e) {
            System.err.println("Error en Transacción SQL de VentaServlet: " + e.getMessage());
            try {
                if (con != null) con.rollback();
            } catch (Exception ex) { }
            response.sendRedirect("registrar_venta.jsp?error=db");
        } finally {
            try {
                if (con != null) {
                    con.setAutoCommit(true);
                    con.close();
                }
            } catch (Exception e) { }
        }
    }
}
