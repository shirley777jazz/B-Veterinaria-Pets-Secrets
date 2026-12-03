package com.PetsSecrets.Veterinaria_Backend.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardAnaliticoResponse {

    private EjecutivoData ejecutivo;
    private ClinicoData clinico;
    private TiendaInventarioData tiendaInventario;
    private AdopcionesBienestarData adopcionesBienestar;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LabelValor {
        private String label;
        private Double valor;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IngresoPeriodo {
        private String periodo;
        private Double ingresosTienda;
        private Double ingresosServicios;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CitasSede {
        private String sede;
        private Long pendientes;
        private Long confirmadas;
        private Long completadas;
        private Long canceladas;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CargaVeterinario {
        private String veterinario;
        private Long asignadas;
        private Long completadas;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CumplimientoCitas {
        private Long pendientes;
        private Long confirmadas;
        private Long completadas;
        private Long canceladas;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmbudoAdopciones {
        private Long ingresadas;
        private Long solicitudesRecibidas;
        private Long aprobadas;
        private Long completadas;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EjecutivoData {
        private List<IngresoPeriodo> ingresosEvolucion;
        private List<CitasSede> citasPorSede;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ClinicoData {
        private List<LabelValor> topServicios;
        private List<CargaVeterinario> cargaVeterinarios;
        private CumplimientoCitas cumplimientoCitas;
        private List<LabelValor> pacientesPorEspecie;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TiendaInventarioData {
        private Double valorInventarioActivo;
        private Long stockCritico;
        private Long stockAgotado;
        private List<LabelValor> topProductos;
        private List<LabelValor> ventasPorCategoria;
        private List<LabelValor> preferenciaPago;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdopcionesBienestarData {
        private EmbudoAdopciones embudo;
        private Double tiempoPromedioAdopcionDias;
        private List<LabelValor> perfilVivienda;
        private List<LabelValor> perfilExperiencia;
    }
}
