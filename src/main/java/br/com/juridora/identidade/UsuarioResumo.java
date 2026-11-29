package br.com.juridora.identidade;

import java.util.UUID;

/** Usuário como os outros módulos o veem (HU15): sem senha, grupo ou dados de sessão. */
public record UsuarioResumo(UUID id, String nome, String email, boolean ativo) {
}
