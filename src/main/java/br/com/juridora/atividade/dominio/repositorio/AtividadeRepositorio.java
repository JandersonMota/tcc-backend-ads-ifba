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
