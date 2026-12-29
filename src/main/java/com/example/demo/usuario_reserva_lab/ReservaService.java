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

    @Autowired
    public ReservaService(LaboratorioRepository laboratorioRepository) {
        this.laboratorioRepository = laboratorioRepository;
    }

    public void atualizarInformacoes(Usuario_reserva_lab reservaLab, @Valid DTOReservaLab dtoReservaLab) {
        //reservaLab.setData_reserva(LocalDate.now()); QUANDO ATUALIZAR AS INFORMAÇÕES A DATA DA RESERVA DEVE MUDAR?
        validarPeriodo(reservaLab, dtoReservaLab);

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
