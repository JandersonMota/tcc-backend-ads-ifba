package br.com.juridora.financeiro.dominio.repositorio;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.FiltroHonorarios;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência dos honorários. Tudo roda no escritório da execução (tenant do token,
 * {@code @TenantId} e RLS): honorário de outro escritório não é encontrado.
 */
public interface HonorarioRepositorio {

	/** Grava um honorário novo ou as alterações de um existente. */
	Honorario gravar(Honorario honorario);

	Optional<Honorario> buscar(UUID id);

	Page<Honorario> listar(FiltroHonorarios filtro, Pageable pagina);

	/** Apaga o honorário imediatamente. */
	void excluir(Honorario honorario);

}
