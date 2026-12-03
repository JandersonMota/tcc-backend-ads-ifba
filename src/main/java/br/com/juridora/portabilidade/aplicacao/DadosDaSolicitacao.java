package br.com.juridora.portabilidade.aplicacao;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.portabilidade.dominio.FormatoDosDados;
import br.com.juridora.portabilidade.dominio.SolicitacaoDePortabilidade;
import br.com.juridora.portabilidade.dominio.StatusSolicitacao;
import br.com.juridora.portabilidade.dominio.TipoSolicitacao;

/** Uma solicitação de backup ou exportação, como sai da aplicação (HU35). */
public record DadosDaSolicitacao(UUID id, TipoSolicitacao tipo, FormatoDosDados formato,
		List<ConjuntoDeDados> conjuntos, StatusSolicitacao status, Long tamanho, String sha256, String erro,
		UUID solicitadaPor, Instant solicitadaEm, Instant iniciadaEm, Instant concluidaEm, Instant expiraEm) {

	static DadosDaSolicitacao de(SolicitacaoDePortabilidade solicitacao) {
		return new DadosDaSolicitacao(solicitacao.getId(), solicitacao.getTipo(), solicitacao.getFormato(),
				solicitacao.getConjuntos(), solicitacao.getStatus(), solicitacao.getTamanho(), solicitacao.getSha256(),
				solicitacao.getErro(), solicitacao.getCreatedBy(), solicitacao.getCreatedAt(),
				solicitacao.getIniciadaEm(), solicitacao.getConcluidaEm(), solicitacao.getExpiraEm());
	}

}
