package br.com.juridora.portabilidade.dominio;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência das solicitações (HU35). Tudo roda no escritório da execução (tenant do
 * token e RLS), exceto {@link #encerrarVencidasEParadas()}, que cuida de todos os escritórios.
 */
public interface SolicitacaoRepositorio {

	/**
	 * Grava a solicitação nova.
	 *
	 * @throws PortabilidadeEmAndamentoException se o escritório já tiver uma em andamento
	 */
	SolicitacaoDePortabilidade adicionar(SolicitacaoDePortabilidade solicitacao);

	boolean existeEmAndamento();

	Optional<SolicitacaoDePortabilidade> buscar(UUID id);

	/** Busca travando a solicitação ({@code FOR UPDATE}) até o fim da transação. */
	Optional<SolicitacaoDePortabilidade> buscarParaAlterar(UUID id);

	/** Da mais recente para a mais antiga (a ordem pedida é ignorada). */
	Page<SolicitacaoDePortabilidade> listar(Pageable pagina);

	/**
	 * Em todos os escritórios: marca como expiradas as concluídas vencidas e como falhas as paradas
	 * há mais de 2 horas.
	 *
	 * @return as chaves dos arquivos expirados, para apagar do armazenamento
	 */
	List<String> encerrarVencidasEParadas();

}
