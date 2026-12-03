package br.com.juridora.financeiro.dominio.repositorio;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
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

	/**
	 * Busca travando o honorário ({@code FOR UPDATE}) até o fim da transação: a edição, a exclusão
	 * e as contas a receber dele (HU23) passam uma de cada vez, e a soma das contas não estoura o
	 * valor total.
	 */
	Optional<Honorario> buscarParaAlterar(UUID id);

	Page<Honorario> listar(FiltroHonorarios filtro, Pageable pagina);

	/** Apaga o honorário imediatamente. */
	void excluir(Honorario honorario);

	/**
	 * Soma dos honorários do contrato (HU31), sem o honorário {@code exceto} (o que está sendo
	 * editado; {@code null} para todos).
	 */
	Dinheiro somarDoContrato(UUID contratoId, UUID exceto);

	/** A soma dos honorários de cada contrato informado; contrato sem honorário fica de fora. */
	Map<UUID, Dinheiro> somarPorContrato(Collection<UUID> contratoIds);

	/** {@code true} se o contrato tem algum honorário (HU31). */
	boolean existeDoContrato(UUID contratoId);

}
