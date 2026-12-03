package com.PetsSecrets.Veterinaria_Backend.services;

import com.PetsSecrets.Veterinaria_Backend.dtos.DashboardAnaliticoResponse;
import com.PetsSecrets.Veterinaria_Backend.dtos.DashboardAnaliticoResponse.*;
import com.PetsSecrets.Veterinaria_Backend.dtos.EstadisticasResponse;
import com.PetsSecrets.Veterinaria_Backend.models.Adopcion;
import com.PetsSecrets.Veterinaria_Backend.models.Cita;
import com.PetsSecrets.Veterinaria_Backend.models.Mascota;
import com.PetsSecrets.Veterinaria_Backend.models.Pedido;
import com.PetsSecrets.Veterinaria_Backend.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EstadisticasService {
    
    private final UsuarioRepository usuarioRepository;
    private final MascotaRepository mascotaRepository;
    private final AdopcionRepository adopcionRepository;
    private final CitaRepository citaRepository;
    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;

    @Autowired
    public EstadisticasService(UsuarioRepository usuarioRepository,
                              MascotaRepository mascotaRepository,
                              AdopcionRepository adopcionRepository,
                              CitaRepository citaRepository,
                              PedidoRepository pedidoRepository,
                              ProductoRepository productoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.mascotaRepository = mascotaRepository;
        this.adopcionRepository = adopcionRepository;
        this.citaRepository = citaRepository;
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
    }
    
    public EstadisticasResponse obtenerEstadisticasDashboard() {
        LocalDate hoy = LocalDate.now();
        
        Long usuarios = safeCount(usuarioRepository::count);
        Long mascotas = safeCount(() -> mascotaRepository.countByEstadoAdopcion(Mascota.EstadoAdopcion.disponible));
        Long pedidosPend = safeCount(() -> pedidoRepository.countByEstado(Pedido.EstadoPedido.pendiente));
        Long citasH = safeCount(() -> citaRepository.countByFecha(hoy));
        Long productosStk = safeCount(() -> productoRepository.countByStockGreaterThan(0));
        Double valorInv = calcularValorInventario();
        Long totalAdop = safeCount(() -> adopcionRepository.countByEstado(Adopcion.EstadoAdopcion.aprobada));
        Long citasSem = safeCount(() -> citaRepository.countCitasUltimaSemana(hoy.minusWeeks(1)));
        Long citasM = safeCount(() -> citaRepository.countCitasUltimoMes(hoy.minusMonths(1)));
        Long pedidosComp = safeCount(() -> pedidoRepository.countByEstado(Pedido.EstadoPedido.entregado));
        Long prodVend = calcularProductosVendidos();
        Double ingrTot = calcularIngresosTotales();

        return EstadisticasResponse.builder()
                .usuariosRegistrados(usuarios)
                .mascotasAdopcion(mascotas)
                .pedidosPendientes(pedidosPend)
                .citasHoy(citasH)
                .productosStock(productosStk)
                .valorInventario(valorInv)
                .totalAdopciones(totalAdop)
                .citasSemana(citasSem)
                .citasMes(citasM)
                .pedidosCompletados(pedidosComp)
                .productosVendidos(prodVend)
                .ingresosTotales(ingrTot)
                .build();
    }
    
    public EstadisticasResponse obtenerReporte(String fechaInicio, String fechaFin) {
        LocalDate hoy = LocalDate.now();
        
        LocalDate inicio = fechaInicio != null ? LocalDate.parse(fechaInicio) : hoy.minusMonths(1);
        LocalDate fin = fechaFin != null ? LocalDate.parse(fechaFin) : hoy;
        
        Long usuarios = safeCount(usuarioRepository::count);
        Long mascotas = safeCount(() -> mascotaRepository.countByEstadoAdopcion(Mascota.EstadoAdopcion.disponible));
        Long pedidosPend = safeCount(() -> pedidoRepository.countByEstado(Pedido.EstadoPedido.pendiente));
        Long citasH = safeCount(() -> citaRepository.countByFecha(hoy));
        Long productosStk = safeCount(() -> productoRepository.countByStockGreaterThan(0));
        Double valorInv = calcularValorInventario();
        Long totalAdop = safeCount(() -> adopcionRepository.countByEstado(Adopcion.EstadoAdopcion.aprobada));
        Long citasSem = safeCount(() -> citaRepository.countCitasEntreFechas(inicio, fin));
        Long citasM = safeCount(() -> citaRepository.countCitasEntreFechas(inicio, fin));
        Long pedidosComp = safeCount(() -> pedidoRepository.countByEstado(Pedido.EstadoPedido.entregado));
        Long prodVend = calcularProductosVendidos();
        Double ingrTot = calcularIngresosTotales();

        return EstadisticasResponse.builder()
                .usuariosRegistrados(usuarios)
                .mascotasAdopcion(mascotas)
                .pedidosPendientes(pedidosPend)
                .citasHoy(citasH)
                .productosStock(productosStk)
                .valorInventario(valorInv)
                .totalAdopciones(totalAdop)
                .citasSemana(citasSem)
                .citasMes(citasM)
                .pedidosCompletados(pedidosComp)
                .productosVendidos(prodVend)
                .ingresosTotales(ingrTot)
                .periodoInicio(inicio.toString())
                .periodoFin(fin.toString())
                .build();
    }

    private Long safeCount(java.util.function.Supplier<Long> supplier) {
        try {
            Long val = supplier.get();
            return val != null ? val : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }

    private Double calcularValorInventario() {
        try {
            return productoRepository.findAll().stream()
                    .mapToDouble(producto -> {
                        int stock = producto.getStock() != null ? producto.getStock() : 0;
                        double precio = producto.getPrecio() > 0 ? producto.getPrecio() : 0.0;
                        return stock * precio;
                    })
                    .sum();
        } catch (Exception e) {
            return 0.0;
        }
    }
    
    private Long calcularProductosVendidos() {
        try {
            Long total = pedidoRepository.countProductosVendidos(Pedido.EstadoPedido.entregado);
            return total != null ? total : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }
    
    private Double calcularIngresosTotales() {
        try {
            Double total = pedidoRepository.sumIngresosByEstado(Pedido.EstadoPedido.entregado);
            return total != null ? total : 0.0;
        } catch (Exception e) {
            return 0.0;
        }
    }

    @Transactional(readOnly = true)
    public DashboardAnaliticoResponse obtenerDashboardAnalitico(String periodo) {
        boolean esSemanal = "semanal".equalsIgnoreCase(periodo);
        return DashboardAnaliticoResponse.builder()
                .ejecutivo(construirEjecutivoData(esSemanal))
                .clinico(construirClinicoData())
                .tiendaInventario(construirTiendaInventarioData())
                .adopcionesBienestar(construirAdopcionesBienestarData())
                .build();
    }

    private EjecutivoData construirEjecutivoData(boolean esSemanal) {
        LocalDate hoy = LocalDate.now();
        List<IngresoPeriodo> evolucion = new ArrayList<>();

        if (esSemanal) {
            LocalDate inicio = hoy.minusWeeks(7).with(java.time.DayOfWeek.MONDAY);
            List<Pedido> pedidos = pedidoRepository.findPedidosActivosDesde(inicio.atStartOfDay());
            List<Cita> citas = citaRepository.findCitasNoCanceladasDesde(inicio);

            WeekFields wf = WeekFields.ISO;
            Map<String, Double> tiendaPorSem = new LinkedHashMap<>();
            Map<String, Double> servPorSem = new LinkedHashMap<>();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM");

            for (int i = 0; i < 8; i++) {
                LocalDate semIni = inicio.plusWeeks(i);
                String key = "Sem " + semIni.format(fmt);
                tiendaPorSem.put(key, 0.0);
                servPorSem.put(key, 0.0);
            }

            for (Pedido p : pedidos) {
                LocalDate f = p.getFechaPedido().toLocalDate();
                LocalDate semIni = f.with(java.time.DayOfWeek.MONDAY);
                String key = "Sem " + semIni.format(fmt);
                if (tiendaPorSem.containsKey(key) && p.getTotal() != null) {
                    tiendaPorSem.put(key, tiendaPorSem.get(key) + p.getTotal().doubleValue());
                }
            }

            for (Cita c : citas) {
                LocalDate semIni = c.getFecha().with(java.time.DayOfWeek.MONDAY);
                String key = "Sem " + semIni.format(fmt);
                if (servPorSem.containsKey(key) && c.getServicio() != null && c.getServicio().getPrecio() != null) {
                    servPorSem.put(key, servPorSem.get(key) + c.getServicio().getPrecio());
                }
            }

            for (String key : tiendaPorSem.keySet()) {
                evolucion.add(IngresoPeriodo.builder()
                        .periodo(key)
                        .ingresosTienda(redondear(tiendaPorSem.get(key)))
                        .ingresosServicios(redondear(servPorSem.get(key)))
                        .build());
            }
        } else {
            LocalDate inicio = hoy.minusMonths(5).withDayOfMonth(1);
            List<Pedido> pedidos = pedidoRepository.findPedidosActivosDesde(inicio.atStartOfDay());
            List<Cita> citas = citaRepository.findCitasNoCanceladasDesde(inicio);

            Map<YearMonth, Double> tiendaPorMes = new LinkedHashMap<>();
            Map<YearMonth, Double> servPorMes = new LinkedHashMap<>();
            for (int i = 0; i < 6; i++) {
                YearMonth ym = YearMonth.from(inicio.plusMonths(i));
                tiendaPorMes.put(ym, 0.0);
                servPorMes.put(ym, 0.0);
            }

            for (Pedido p : pedidos) {
                YearMonth ym = YearMonth.from(p.getFechaPedido());
                if (tiendaPorMes.containsKey(ym) && p.getTotal() != null) {
                    tiendaPorMes.put(ym, tiendaPorMes.get(ym) + p.getTotal().doubleValue());
                }
            }

            for (Cita c : citas) {
                YearMonth ym = YearMonth.from(c.getFecha());
                if (servPorMes.containsKey(ym) && c.getServicio() != null && c.getServicio().getPrecio() != null) {
                    servPorMes.put(ym, servPorMes.get(ym) + c.getServicio().getPrecio());
                }
            }

            DateTimeFormatter mesFmt = DateTimeFormatter.ofPattern("MMM yyyy", new Locale("es", "PE"));
            for (YearMonth ym : tiendaPorMes.keySet()) {
                String label = ym.atDay(1).format(mesFmt);
                evolucion.add(IngresoPeriodo.builder()
                        .periodo(capitalizar(label))
                        .ingresosTienda(redondear(tiendaPorMes.get(ym)))
                        .ingresosServicios(redondear(servPorMes.get(ym)))
                        .build());
            }
        }

        Map<String, CitasSede> mapaSedes = new LinkedHashMap<>();
        for (Object[] row : citaRepository.countCitasPorSedeYEstado()) {
            String sedeNombre = (String) row[0];
            Cita.EstadoCita estado = (Cita.EstadoCita) row[1];
            Long count = ((Number) row[2]).longValue();

            CitasSede cs = mapaSedes.computeIfAbsent(sedeNombre, k -> CitasSede.builder()
                    .sede(k).pendientes(0L).confirmadas(0L).completadas(0L).canceladas(0L).build());
            switch (estado) {
                case pendiente -> cs.setPendientes(cs.getPendientes() + count);
                case confirmada -> cs.setConfirmadas(cs.getConfirmadas() + count);
                case completada -> cs.setCompletadas(cs.getCompletadas() + count);
                case cancelada -> cs.setCanceladas(cs.getCanceladas() + count);
            }
        }

        return EjecutivoData.builder()
                .ingresosEvolucion(evolucion)
                .citasPorSede(new ArrayList<>(mapaSedes.values()))
                .build();
    }

    private ClinicoData construirClinicoData() {
        List<LabelValor> topServicios = citaRepository.findTopServiciosDemandados().stream()
                .limit(7)
                .map(r -> LabelValor.builder()
                        .label((String) r[0])
                        .valor(((Number) r[1]).doubleValue())
                        .build())
                .collect(Collectors.toList());

        Map<String, CargaVeterinario> mapaVets = new LinkedHashMap<>();
        for (Object[] row : citaRepository.countCitasPorVeterinarioYEstado()) {
            String vet = (String) row[0];
            Cita.EstadoCita estado = (Cita.EstadoCita) row[1];
            Long count = ((Number) row[2]).longValue();

            CargaVeterinario cv = mapaVets.computeIfAbsent(vet, k -> CargaVeterinario.builder()
                    .veterinario(k).asignadas(0L).completadas(0L).build());
            if (estado != Cita.EstadoCita.cancelada) {
                cv.setAsignadas(cv.getAsignadas() + count);
            }
            if (estado == Cita.EstadoCita.completada) {
                cv.setCompletadas(cv.getCompletadas() + count);
            }
        }

        long pend = 0, conf = 0, comp = 0, canc = 0;
        for (Object[] row : citaRepository.countCitasPorEstado()) {
            Cita.EstadoCita estado = (Cita.EstadoCita) row[0];
            Long count = ((Number) row[1]).longValue();
            switch (estado) {
                case pendiente -> pend += count;
                case confirmada -> conf += count;
                case completada -> comp += count;
                case cancelada -> canc += count;
            }
        }

        List<LabelValor> especies = citaRepository.countPacientesAtendidosPorEspecie().stream()
                .map(r -> LabelValor.builder()
                        .label(capitalizar(r[0].toString()))
                        .valor(((Number) r[1]).doubleValue())
                        .build())
                .collect(Collectors.toList());

        return ClinicoData.builder()
                .topServicios(topServicios)
                .cargaVeterinarios(new ArrayList<>(mapaVets.values()))
                .cumplimientoCitas(CumplimientoCitas.builder()
                        .pendientes(pend).confirmadas(conf).completadas(comp).canceladas(canc).build())
                .pacientesPorEspecie(especies)
                .build();
    }

    private TiendaInventarioData construirTiendaInventarioData() {
        Double valorInv = safeDouble(productoRepository.sumValorInventarioActivo());
        Long critico = safeCount(productoRepository::countStockCritico);
        Long agotado = safeCount(productoRepository::countStockAgotado);

        List<LabelValor> topProd = pedidoRepository.findTopProductosVendidos().stream()
                .limit(5)
                .map(r -> LabelValor.builder()
                        .label((String) r[0])
                        .valor(((Number) r[1]).doubleValue())
                        .build())
                .collect(Collectors.toList());

        List<LabelValor> ventasCat = pedidoRepository.findVentasPorCategoria().stream()
                .map(r -> LabelValor.builder()
                        .label((String) r[0])
                        .valor(redondear(((Number) r[1]).doubleValue()))
                        .build())
                .collect(Collectors.toList());

        List<LabelValor> metodos = pedidoRepository.countPedidosPorMetodoPago().stream()
                .map(r -> LabelValor.builder()
                        .label(r[0] != null ? capitalizar(r[0].toString()) : "No especificado")
                        .valor(((Number) r[1]).doubleValue())
                        .build())
                .collect(Collectors.toList());

        return TiendaInventarioData.builder()
                .valorInventarioActivo(redondear(valorInv))
                .stockCritico(critico)
                .stockAgotado(agotado)
                .topProductos(topProd)
                .ventasPorCategoria(ventasCat)
                .preferenciaPago(metodos)
                .build();
    }

    private AdopcionesBienestarData construirAdopcionesBienestarData() {
        Long ingresadas = safeCount(mascotaRepository::countTotalMascotasAdopcionHistorico);
        Long solicitudes = safeCount(adopcionRepository::count);
        Long aprobadas = safeCount(() -> adopcionRepository.countByEstado(Adopcion.EstadoAdopcion.aprobada));
        Long completadas = safeCount(() -> adopcionRepository.countByEstado(Adopcion.EstadoAdopcion.completada));
        Long mascotasAdoptadas = safeCount(() -> mascotaRepository.countByEstadoAdopcion(Mascota.EstadoAdopcion.adoptado));
        long completadasFinal = Math.max(completadas, mascotasAdoptadas);

        List<Mascota> adoptadasConFechas = mascotaRepository.findMascotasAdoptadasConFechas();
        double promedioDias = adoptadasConFechas.stream()
                .mapToLong(m -> Math.max(0, ChronoUnit.DAYS.between(m.getFechaIngreso(), m.getFechaAdopcion())))
                .average()
                .orElse(0.0);

        List<LabelValor> viviendas = adopcionRepository.countByTipoVivienda().stream()
                .map(r -> LabelValor.builder()
                        .label(capitalizar(r[0].toString()))
                        .valor(((Number) r[1]).doubleValue())
                        .build())
                .collect(Collectors.toList());

        List<LabelValor> experiencias = adopcionRepository.countByExperienciaMascotas().stream()
                .map(r -> LabelValor.builder()
                        .label(capitalizar(r[0].toString()))
                        .valor(((Number) r[1]).doubleValue())
                        .build())
                .collect(Collectors.toList());

        return AdopcionesBienestarData.builder()
                .embudo(EmbudoAdopciones.builder()
                        .ingresadas(ingresadas)
                        .solicitudesRecibidas(solicitudes)
                        .aprobadas(aprobadas + completadas)
                        .completadas(completadasFinal)
                        .build())
                .tiempoPromedioAdopcionDias(redondear(promedioDias))
                .perfilVivienda(viviendas)
                .perfilExperiencia(experiencias)
                .build();
    }

    private Double safeDouble(Double val) {
        return val != null ? val : 0.0;
    }

    private Double redondear(Double val) {
        if (val == null) return 0.0;
        return Math.round(val * 100.0) / 100.0;
    }

    private String capitalizar(String texto) {
        if (texto == null || texto.isEmpty()) return "";
        return texto.substring(0, 1).toUpperCase() + texto.substring(1);
    }
}