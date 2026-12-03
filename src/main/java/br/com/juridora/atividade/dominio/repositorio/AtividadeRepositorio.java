package br.com.juridora.atividade.dominio.repositorio;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.ContagemDePendentes;
import br.com.juridora.atividade.dominio.modelo.FiltroAtividades;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência das atividades. Tudo roda no escritório da execução (tenant do token,
 * {@code @TenantId} e RLS): atividade de outro escritório não é encontrada.
 */
public interface AtividadeRepositorio {

	/** Grava uma atividade nova ou as alterações de uma existente. */
	Atividade gravar(Atividade atividade);

	Optional<Atividade> buscar(UUID id);

	/** Busca travando a atividade ({@code FOR UPDATE}): dois membros não assumem a mesma (HU28). */
	Optional<Atividade> buscarParaAlterar(UUID id);

	/** Busca travando a atividade para leitura ({@code FOR SHARE}): impede a exclusão até o fim da transação. */
	Optional<Atividade> buscarParaVincular(UUID id);

	/** Há atividade na fila da equipe, sem responsável (HU28)? */
	boolean possuiNaFilaDaEquipe(UUID equipeId);

	/** Tira a equipe (que vai ser excluída) das atividades que já têm responsável. @return quantas mudaram */
	int desvincularEquipe(UUID equipeId);

	Page<Atividade> listar(FiltroAtividades filtro, Pageable pagina);

	/** Apaga a atividade imediatamente. */
	void excluir(Atividade atividade);

	/** Tira o cliente (excluído) de todas as atividades do escritório. @return quantas mudaram */
	int desvincularCliente(UUID clienteId);

	/** Tira o processo (excluído) de todas as atividades do escritório. @return quantas mudaram */
	int desvincularProcesso(UUID processoId);

	/**
	 * Conta as atividades pendentes do escritório (dashboard, HU26).
	 *
	 * @param hoje     prazo antes dele está vencido
	 * @param prazoAte último dia dos prazos próximos (de hoje até ele, inclusive)
	 */
	ContagemDePendentes contarPendentes(UUID responsavelId, LocalDate hoje, LocalDate prazoAte);

}
