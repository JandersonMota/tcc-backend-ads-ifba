package br.com.juridora.processo.dominio.repositorio;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Audiencia;
import br.com.juridora.processo.dominio.modelo.ContagemDePrazos;
import br.com.juridora.processo.dominio.modelo.FiltroProcessos;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência dos processos. Tudo roda no escritório da execução (tenant do token,
 * {@code @TenantId} e RLS): processo de outro escritório não é encontrado.
 */
public interface ProcessoRepositorio {

	/**
	 * Grava um processo novo.
	 *
	 * @throws br.com.juridora.processo.dominio.modelo.NumeroCnjJaCadastradoException se o número já existir no escritório
	 */
	Processo adicionar(Processo processo);

	/**
	 * Grava as alterações de um processo existente.
	 *
	 * @throws br.com.juridora.processo.dominio.modelo.NumeroCnjJaCadastradoException se o número novo já existir no escritório
	 */
	Processo atualizar(Processo processo);

	Optional<Processo> buscar(UUID id);

	/**
	 * Como {@link #buscar}, travando o processo ({@code FOR UPDATE}) até o fim da transação: as
	 * mudanças nos envolvidos do mesmo processo (HU15) acontecem uma de cada vez.
	 */
	Optional<Processo> buscarParaAlterar(UUID id);

	/**
	 * Como {@link #buscar}, travando o processo para leitura ({@code FOR SHARE}) até o fim da
	 * transação: enquanto outro módulo grava um vínculo com ele (atividade, HU18), o processo não é
	 * excluído.
	 */
	Optional<Processo> buscarParaVincular(UUID id);

	Page<Processo> listar(FiltroProcessos filtro, Pageable pagina);

	/** Apaga o processo imediatamente. */
	void excluir(Processo processo);

	/**
	 * Quantidade de processos do escritório da execução, qualquer que seja o status, travando
	 * até o fim da transação quem fizer a mesma contagem no mesmo escritório. Assim dois
	 * cadastros simultâneos não passam juntos do limite do plano (RN09).
	 */
	long contarComTrava();

	/** Quantidade de processos do escritório da execução por status, sem trava; status sem processo fica de fora. */
	Map<StatusProcesso, Long> contarPorStatus();

	/**
	 * Prazos pendentes dos processos ativos (HU27): com a data final antes de {@code hoje} e de
	 * {@code hoje} até {@code ate}.
	 */
	ContagemDePrazos contarPrazosPendentes(LocalDate hoje, LocalDate ate);

	/** Quantidade de audiências agendadas dos processos ativos com data e hora em {@code [de, ate)} (HU27). */
	long contarAudienciasAgendadas(Instant de, Instant ate);

	/**
	 * As primeiras audiências agendadas dos processos ativos com data e hora em {@code [de, ate)},
	 * da mais próxima para a mais distante, com o processo carregado (HU27).
	 */
	List<Audiencia> audienciasAgendadas(Instant de, Instant ate, int limite);

}
