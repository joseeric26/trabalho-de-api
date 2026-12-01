package com.trabalho.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.ToString;

// Representa os dados do usuário recebidos ou enviados pela API.
@Data
public class UsuarioDto {

    // O banco gera o ID. Ele aparece na resposta quando estiver preenchido.
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Long id;

    private String nome;
    private String email;

    // A API pode receber a senha no registro, mas nunca a devolve no JSON.
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude
    private String senha;
}