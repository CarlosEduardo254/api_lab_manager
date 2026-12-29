package com.example.demo.usuario;


import com.example.demo.frequencia.Frequencia;
import com.example.demo.producao.Producao;
import com.example.demo.publicacao.Publicacao;
import com.example.demo.usuario_reserva_lab.Usuario_reserva_lab;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Table(name = "Usuario")
@Entity(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "idUsuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idUsuario;

    @Column(name = "nome", nullable = false)
    private String nomeUsuario;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TipoUsuario tipo_usuario;

    @Column(nullable = false)
    private String email;


    @JsonIgnore
    @OneToMany(mappedBy = "idUsuarioCriador", cascade = CascadeType.REMOVE) // Produções associadas
    private List<Producao> producoes;

    @JsonIgnore
    @OneToMany(mappedBy = "idUsuarioCriador", cascade = CascadeType.REMOVE) // Publicações associadas
    private List<Publicacao> publicacao;

    @JsonIgnore
    @OneToMany(mappedBy = "idUsuarioProf", cascade = CascadeType.REMOVE) // Frequências associadas
    private List<Frequencia> frequencia;

    @JsonIgnore
    @OneToMany(mappedBy = "idSolicitante", cascade = CascadeType.REMOVE) // Reservas associadas
    private List<Usuario_reserva_lab> reservas;

    public Usuario(DTODadosUsuario usuarioDTO) {
        this.idUsuario = usuarioDTO.id();
        this.nomeUsuario = usuarioDTO.nome();
        this.tipo_usuario = usuarioDTO.tipo_usuario();
        this.email = usuarioDTO.email();
    }

    public void setPublicacao(Publicacao publi){
        this.publicacao.add(publi);
    }
    public void setProducao(Producao prod){
        this.producoes.add(prod);
    }
    public void setFrequencia(Frequencia freq){
        this.frequencia.add(freq);
    }
}
