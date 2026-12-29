package com.example.demo.usuario_reserva_lab;

import com.example.demo.laboratorio.LaboratorioRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;

@Service
public class ReservaService {

    final LaboratorioRepository laboratorioRepository;

    final ReservaRepository reservaRepository;

    @Autowired
    public ReservaService(LaboratorioRepository laboratorioRepository, ReservaRepository reservaRepository) {
        this.laboratorioRepository = laboratorioRepository;
        this.reservaRepository = reservaRepository;
    }

    public void atualizarInformacoes(Usuario_reserva_lab reservaLab, @Valid DTOReservaLab dtoReservaLab) {
        //reservaLab.setData_reserva(LocalDate.now()); QUANDO ATUALIZAR AS INFORMAÇÕES A DATA DA RESERVA DEVE MUDAR?
        validarPeriodo(reservaLab, dtoReservaLab);
        // Antes de alterar a entidade, para a consulta enxergar só o que já está salvo
        validarConflito(reservaLab, dtoReservaLab);

        if(dtoReservaLab.data_inicio() != null){
            reservaLab.setData_inicio(dtoReservaLab.data_inicio());
        }
        if(dtoReservaLab.data_fim() != null){
            reservaLab.setData_fim(dtoReservaLab.data_fim());
        }
        if(dtoReservaLab.hora_inicio() != null){
            reservaLab.setHora_inicio(dtoReservaLab.hora_inicio());
        }
        if(dtoReservaLab.hora_fim() != null){
            reservaLab.setHora_fim(dtoReservaLab.hora_fim());
        }
        if(dtoReservaLab.lab_frequencia() != null){
            reservaLab.setLab_frequencia(dtoReservaLab.lab_frequencia());
        }
        if(dtoReservaLab.motivo_reserva() != null){
            reservaLab.setMotivo_reserva(dtoReservaLab.motivo_reserva());
        }
        if(dtoReservaLab.id_lab_reservado() != null){
            var labNovo = laboratorioRepository.findById(dtoReservaLab.id_lab_reservado()).orElseThrow(() -> new EntityNotFoundException("Laboratório não encontrado para atualizar"));
            reservaLab.setId_lab_reservado(labNovo);
        }

    }

    // Recusa a atualização se o laboratório já tiver outra reserva no período resultante
    private void validarConflito(Usuario_reserva_lab atual, DTOReservaLab novo) {
        boolean mudouAgenda = novo.data_inicio() != null || novo.data_fim() != null
                || novo.hora_inicio() != null || novo.hora_fim() != null
                || novo.id_lab_reservado() != null;
        if (!mudouAgenda) {
            return;
        }

        var conflitantes = reservaRepository.findReservasConflitantes(
                novo.id_lab_reservado() != null ? novo.id_lab_reservado() : atual.getId_lab_reservado().getId_lab(),
                novo.data_inicio() != null ? novo.data_inicio() : atual.getData_inicio(),
                novo.data_fim() != null ? novo.data_fim() : atual.getData_fim(),
                novo.hora_inicio() != null ? novo.hora_inicio() : atual.getHora_inicio(),
                novo.hora_fim() != null ? novo.hora_fim() : atual.getHora_fim());

        // A própria reserva sempre se sobrepõe a si mesma, então não conta
        if (conflitantes.stream().anyMatch(outra -> !outra.getId_reserva().equals(atual.getId_reserva()))) {
            throw new IllegalStateException("O laboratório já está reservado nesse período.");
        }
    }

    // Aplica as regras de data e hora ao período que a reserva terá depois da atualização
    private void validarPeriodo(Usuario_reserva_lab atual, DTOReservaLab novo) {
        var dataInicio = novo.data_inicio() != null ? novo.data_inicio() : atual.getData_inicio();
        var dataFim = novo.data_fim() != null ? novo.data_fim() : atual.getData_fim();
        var horaInicio = novo.hora_inicio() != null ? novo.hora_inicio() : atual.getHora_inicio();
        var horaFim = novo.hora_fim() != null ? novo.hora_fim() : atual.getHora_fim();

        if (dataFim.isBefore(dataInicio)) {
            throw new IllegalStateException("A data de término deve ser maior ou igual à data de início");
        }
        if (horaFim.isBefore(horaInicio)) {
            throw new IllegalStateException("A hora de término deve ser depois da hora de início");
        }

        boolean mudouInicio = novo.data_inicio() != null || novo.hora_inicio() != null;
        if (mudouInicio && dataInicio.isEqual(LocalDate.now()) && horaInicio.isBefore(LocalTime.now().plusHours(1))) {
            throw new IllegalStateException("A hora de início deve ser pelo menos 1 hora depois da hora atual");
        }
    }
}
