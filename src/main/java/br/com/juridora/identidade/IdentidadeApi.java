package br.com.juridora.identidade;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * API pública do módulo identidade (HU15): os usuários do escritório como os outros módulos os
 * veem, por exemplo os advogados responsáveis de um processo. Tudo roda no escritório da
 * execução (tenant do token e RLS): usuário de outro escritório não é encontrado. Participa da
 * transação de quem chama.
 */
public interface IdentidadeApi {

	/** Resumo dos usuários informados que existem no escritório, ativos e desativados, em ordem de nome. */
	List<UsuarioResumo> usuarios(Collection<UUID> usuarioIds);

}
