package com.libreriamariale;

import com.libreriamariale.dto.*;
import com.libreriamariale.exception.BusinessValidationException;
import com.libreriamariale.exception.StockInsuficienteException;
import com.libreriamariale.model.EstadoStock;
import com.libreriamariale.model.MedioPago;
import com.libreriamariale.model.Rol;
import com.libreriamariale.service.AuthService;
import com.libreriamariale.service.ProductoService;
import com.libreriamariale.service.ReporteService;
import com.libreriamariale.service.VentaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class LibreriaMarialeDesktopTest {

    @Autowired private AuthService authService;
    @Autowired private ProductoService productoService;
    @Autowired private VentaService ventaService;
    @Autowired private ReporteService reporteService;

    @Test
    void autenticacionYRoles() {
        UsuarioResponse owner = authService.autenticar("beatriz", "admin", Rol.PROPIETARIA);
        assertThat(owner.nombreCompleto()).isEqualTo("Beatriz");

        UsuarioResponse emp = authService.autenticar("empleado", "ventas", Rol.EMPLEADO);
        assertThat(emp.nombreCompleto()).isEqualTo("Jorge");

        assertThatThrownBy(() -> authService.autenticar("beatriz", "admin", Rol.EMPLEADO))
                .isInstanceOf(BusinessValidationException.class);

        DashboardResponse empDash = reporteService.obtenerDashboard(false);
        assertThat(empDash.ventasHoyMonto()).isNull();
    }

    @Test
    void catalogoReposicionVentaYBloqueoSobreStock() {
        ProductoResponse created = productoService.crear(new ProductoRequest(
                "", "Resaltador Desktop", "Escritura", "Estante B",
                new BigDecimal("1.50"), new BigDecimal("3.00"), 2, 4, "Comercial Sur Útiles S.A.C."));
        assertThat(created.estadoStock()).isEqualTo(EstadoStock.BAJO_STOCK);

        // Bloqueo sobre stock
        assertThatThrownBy(() -> ventaService.registrarVenta(
                new VentaRequest(List.of(new VentaItemRequest(created.id(), 5)), MedioPago.EFECTIVO, null),
                "empleado"))
                .isInstanceOf(StockInsuficienteException.class);

        // Reposición +8 -> 10 unidades
        ProductoResponse rep = productoService.reponerStock(created.id(), new ReposicionRequest(8, "Prueba"));
        assertThat(rep.stock()).isEqualTo(10);
        assertThat(rep.estadoStock()).isEqualTo(EstadoStock.DISPONIBLE);

        // Venta con vuelto automático
        VentaResponse venta = ventaService.registrarVenta(
                new VentaRequest(List.of(new VentaItemRequest(created.id(), 2)), MedioPago.EFECTIVO, new BigDecimal("10.00")),
                "empleado");
        assertThat(venta.total()).isEqualByComparingTo("6.00");
        assertThat(venta.vuelto()).isEqualByComparingTo("4.00");

        // Verificar rebaja automática
        ProductoResponse after = productoService.obtenerPorId(created.id(), true);
        assertThat(after.stock()).isEqualTo(8);

        // Verificar reportes y CSV
        ReporteSemanalResponse sem = reporteService.obtenerReporteSemanal();
        assertThat(sem.ventasPorDia()).hasSize(7);
        assertThat(reporteService.exportarCsv("hoy")).contains("NumeroVenta,FechaHora,Productos");

        productoService.darDeBaja(created.id());
    }
}
