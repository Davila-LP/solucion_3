package controlador;

import dao.ReporteDAO;
import modelo.Usuario;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "ReporteServlet", urlPatterns = {"/ReporteServlet"})
public class ReporteServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
            
        // Validar que el usuario esté logueado
        HttpSession session = request.getSession();
        Usuario user = (Usuario) session.getAttribute("usuarioEnSesion");
        if(user == null) {
            response.sendRedirect("index.jsp");
            return;
        }
        
        // Instanciar nuestro nuevo DAO de Reportes
        ReporteDAO dao = new ReporteDAO();
        
        // Ejecutar las tres consultas
        Map<String, Double> resumenVentas = dao.obtenerResumenVentas();
        List<Map<String, Object>> topProductos = dao.obtenerProductosMasVendidos();
        double[] ingresosMes = dao.obtenerIngresoMensual();
        double ingresosMesActual = dao.obtenerIngresosDelMes();
        Map<String, Integer> categorias = dao.obtenerVentasPorCategoria();
        
        // Anclar estos datos como atributos para el Request que será consumido por reportes.jsp
        request.setAttribute("resumen", resumenVentas);
        request.setAttribute("topProductos", topProductos);
        request.setAttribute("ingresosMes", ingresosMes);
        request.setAttribute("ingresosMesActual", ingresosMesActual);
        request.setAttribute("categorias", categorias);
        
        // Pasar el control al JSP, para que este se encargue únicamente de renderizar la vista (MVC Correcto)
        request.getRequestDispatcher("reportes.jsp").forward(request, response);
    }
}
