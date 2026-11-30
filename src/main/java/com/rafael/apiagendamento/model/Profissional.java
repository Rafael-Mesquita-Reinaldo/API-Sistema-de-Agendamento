package com.rafael.apiagendamento.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "profissionais",schema = "agendamento")
@Getter
@Setter
@NoArgsConstructor
public class Profissional {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String especialidade;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "usuario_id",unique = true,nullable = false)
    private UserModel usuario;

    public Profissional(String nome, String especialidade, UserModel usuario) {
        this.nome = nome;
        this.especialidade = especialidade;
        this.usuario = usuario;
    }
}
