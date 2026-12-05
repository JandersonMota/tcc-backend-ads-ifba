package br.com.juridora.portabilidade.adaptador.entrada.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.portabilidade.aplicacao.DadosDaSolicitacao;
import br.com.juridora.portabilidade.dominio.FormatoDosDados;
import br.com.juridora.portabilidade.dominio.StatusSolicitacao;
import br.com.juridora.portabilidade.dominio.TipoSolicitacao;
import org.jspecify.annotations.Nullable;

/**
 * Uma solicitação de backup ou exportação (HU35). {@code tamanho}, {@code sha256} e
 * {@code expiraEm} vêm quando concluída; {@code erro}, quando falhou.
 */
record SolicitacaoResponse(UUID id, TipoSolicitacao tipo, FormatoDosDados formato, List<ConjuntoDeDados> conjuntos,
		StatusSolicitacao status, @Nullable Long tamanho, @Nullable String sha256, @Nullable String erro,
		@Nullable UUID solicitadaPor, Instant solicitadaEm, @Nullable Instant iniciadaEm,
		@Nullable Instant concluidaEm, @Nullable Instant expiraEm) {

	static SolicitacaoResponse de(DadosDaSolicitacao dados) {
		return new SolicitacaoResponse(dados.id(), dados.tipo(), dados.formato(), dados.conjuntos(), dados.status(),
				dados.tamanho(), dados.sha256(), dados.erro(), dados.solicitadaPor(), dados.solicitadaEm(),
				dados.iniciadaEm(), dados.concluidaEm(), dados.expiraEm());
	}

}
